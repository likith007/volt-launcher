package com.volt.launcher.applications

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.LauncherActivityInfo
import android.content.pm.LauncherApps
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Process
import android.util.LruCache
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class InstalledApp(
    val packageName: String,
    val label: String,
    val component: ComponentName,
    val isSystem: Boolean,
    val category: String
)

/**
 * Discovers launchable applications through LauncherApps (the launcher API) and
 * falls back to PackageManager only if that returns nothing. Icons are decoded
 * off the main thread and cached at 96x96 to stay friendly to a 32-bit heap.
 */
class ApplicationsRepository(private val context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val iconCache = LruCache<String, Bitmap>(6 * 1024) // KB
    private val _apps = MutableStateFlow<List<InstalledApp>>(emptyList())
    private val _loading = MutableStateFlow(false)
    private val _error = MutableStateFlow<String?>(null)

    val apps: StateFlow<List<InstalledApp>> = _apps.asStateFlow()
    val loading: StateFlow<Boolean> = _loading.asStateFlow()
    val error: StateFlow<String?> = _error.asStateFlow()

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            scope.launch { load(force = true) }
        }
    }

    init {
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }
        runCatching {
            ContextCompat.registerReceiver(
                context.applicationContext,
                packageReceiver,
                filter,
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
        }
        scope.launch { load() }
    }

    suspend fun load(force: Boolean = false) {
        if (_loading.value && !force) return
        _loading.value = true
        _error.value = null
        // Discovery and icon decoding both happen off the main thread. The app list is
        // published only when icons are ready, so the drawer never flashes placeholders.
        val result = withContext(Dispatchers.IO) {
            discover().onSuccess { list ->
                list.forEach { app ->
                    if (iconCache.get(app.packageName) == null) {
                        decodeIcon(app)?.let { iconCache.put(app.packageName, it) }
                    }
                }
            }
        }
        result.onSuccess { list ->
            _apps.value = list
        }.onFailure { error ->
            _error.value = error.message ?: "Could not read installed applications"
        }
        _loading.value = false
    }

    fun icon(packageName: String): Bitmap? = iconCache.get(packageName)

    fun launch(app: InstalledApp): Result<Unit> {
        val launcherApps = context.getSystemService(LauncherApps::class.java)
        if (launcherApps != null) {
            runCatching {
                launcherApps.startMainActivity(app.component, Process.myUserHandle(), null, null)
                return Result.success(Unit)
            }.onFailure { /* fall through to explicit intent */ }
        }
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
            component = app.component
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
        }
        return runCatching { context.startActivity(intent) }
    }

    fun appInfoIntent(packageName: String): Intent = Intent(
        android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS
    ).apply {
        data = android.net.Uri.parse("package:$packageName")
        flags = Intent.FLAG_ACTIVITY_NEW_TASK
    }

    private fun discover(): Result<List<InstalledApp>> = runCatching {
        val launcherApps = context.getSystemService(LauncherApps::class.java)
        val launcherEntries: List<LauncherActivityInfo> =
            launcherApps?.getActivityList(null, Process.myUserHandle()) ?: emptyList()
        val fromLauncher = launcherEntries.map { info ->
            val appInfo = info.applicationInfo
            InstalledApp(
                packageName = info.componentName.packageName,
                label = info.label?.toString()?.ifBlank { info.componentName.packageName }
                    ?: info.componentName.packageName,
                component = info.componentName,
                isSystem = (appInfo.flags and android.content.pm.ApplicationInfo.FLAG_SYSTEM) != 0,
                category = categoryFor(info.componentName.packageName)
            )
        }
        val entries = if (fromLauncher.isNotEmpty()) fromLauncher else fallbackPackageManager()
        entries
            .filter { it.label.isNotBlank() }
            .distinctBy { it.component.flattenToString() }
            .sortedBy { it.label.lowercase() }
    }

    @Suppress("DEPRECATION")
    private fun fallbackPackageManager(): List<InstalledApp> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return pm.queryIntentActivities(intent, 0).mapNotNull { resolve ->
            val activity = resolve.activityInfo ?: return@mapNotNull null
            InstalledApp(
                packageName = activity.packageName,
                label = activity.loadLabel(pm).toString().ifBlank { activity.packageName },
                component = ComponentName(activity.packageName, activity.name),
                isSystem = (activity.applicationInfo.flags and
                    android.content.pm.ApplicationInfo.FLAG_SYSTEM) != 0,
                category = categoryFor(activity.packageName)
            )
        }
    }

    private fun decodeIcon(app: InstalledApp): Bitmap? = runCatching {
        val launcherApps = context.getSystemService(LauncherApps::class.java)
        val drawable: Drawable? = launcherApps?.getActivityList(null, Process.myUserHandle())
            ?.firstOrNull { it.componentName == app.component }
            ?.getBadgedIcon(context.resources.displayMetrics.densityDpi)
            ?: runCatching {
                context.packageManager.getActivityIcon(app.component)
            }.getOrNull()
        drawable?.let { toBitmap(it, 96) }
    }.getOrNull()

    private fun toBitmap(drawable: Drawable, sizePx: Int): Bitmap {
        if (drawable is BitmapDrawable) {
            val source = drawable.bitmap
            if (source.width in 1..sizePx && source.height in 1..sizePx) return source
        }
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, sizePx, sizePx)
        drawable.draw(canvas)
        return bitmap
    }

    private fun categoryFor(packageName: String): String = when {
        packageName in NAVIGATION_PACKAGES -> "Navigation"
        packageName in MEDIA_PACKAGES -> "Media"
        packageName.startsWith("com.android.settings") -> "System"
        packageName.startsWith("com.android.") -> "System"
        else -> "Apps"
    }

    companion object {
        val NAVIGATION_PACKAGES = setOf(
            "com.google.android.apps.maps",
            "com.waze",
            "com.mmi.maps",
            "net.osmand",
            "net.osmand.plus",
            "com.here.app.maps",
            "com.tomtom.gplay.navapp"
        )
        val MEDIA_PACKAGES = setOf(
            "com.spotify.music",
            "com.google.android.apps.youtube.music",
            "com.amazon.mp3",
            "com.zhiliaoapp.musically",
            "org.videolan.vlc"
        )
    }
}
