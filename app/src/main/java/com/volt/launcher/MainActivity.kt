package com.volt.launcher

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.speech.RecognizerIntent
import android.view.KeyEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.Toast
import androidx.core.content.FileProvider
import com.volt.launcher.applications.InstalledApp
import com.volt.launcher.connectivity.ConnectivityState
import com.volt.launcher.core.common.dpInt
import com.volt.launcher.core.config.AppSettings
import com.volt.launcher.core.config.AppearanceMode
import com.volt.launcher.core.config.BackupCodec
import com.volt.launcher.core.config.DrivingMode
import com.volt.launcher.core.config.WidgetId
import com.volt.launcher.core.diagnostics.CrashLogger
import com.volt.launcher.core.diagnostics.Diagnostics
import com.volt.launcher.core.navigation.Destination
import com.volt.launcher.dashboard.WeatherUiState
import com.volt.launcher.data.AppContainer
import com.volt.launcher.design.theme.ThemeApplier
import com.volt.launcher.design.theme.ThemeResolver
import com.volt.launcher.design.theme.VoltPalette
import com.volt.launcher.integration.obd.ObdState
import com.volt.launcher.integration.obd.ObdStatus
import com.volt.launcher.media.MediaUiState
import com.volt.launcher.settings.VoiceCommand
import com.volt.launcher.settings.VoiceCommandParser
import com.volt.launcher.ui.Screen
import com.volt.launcher.ui.screens.AppsScreen
import com.volt.launcher.ui.screens.DashboardScreen
import com.volt.launcher.ui.screens.MediaScreen
import com.volt.launcher.ui.screens.NavigationScreen
import com.volt.launcher.ui.screens.SettingsScreen
import com.volt.launcher.ui.screens.VehicleScreen
import com.volt.launcher.vehicle.GpsState
import com.volt.launcher.widgets.InfoPanelView
import com.volt.launcher.widgets.MediaCardView
import com.volt.launcher.widgets.MiniBarView
import com.volt.launcher.widgets.MinimalScreenView
import com.volt.launcher.widgets.NavRailView
import com.volt.launcher.widgets.QuickStripView
import com.volt.launcher.widgets.ScreensaverView
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : Activity() {

    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    lateinit var container: AppContainer
        private set
    lateinit var contentFrame: FrameLayout
        private set

    private lateinit var body: LinearLayout
    private lateinit var navRail: NavRailView
    private lateinit var infoPanel: InfoPanelView
    private lateinit var quickStrip: QuickStripView
    private lateinit var miniBar: MiniBarView
    private lateinit var minimalView: MinimalScreenView
    private lateinit var screensaverView: ScreensaverView
    private lateinit var shellRoot: View
    private lateinit var root: View

    private val screens = mutableMapOf<Destination, Screen>()
    private var currentScreen: Screen? = null
    private var destination: Destination = Destination.HOME

    private var palette: VoltPalette = ThemeResolver.resolve(AppSettings())
    private var themedOnce = false

    private var lastSettings: AppSettings = AppSettings()
    private var lastMedia: MediaUiState = MediaUiState()
    private var lastGps: GpsState = GpsState()
    private var lastConnectivity: ConnectivityState = ConnectivityState()
    private var lastWeather: WeatherUiState = WeatherUiState()
    private var lastObd: ObdState = ObdState()
    private var lastApps: List<InstalledApp> = emptyList()

    private var screensaverVisible = false
    private var lastRhd = false
    private val handler = Handler(Looper.getMainLooper())

    private val screensaverRunnable = Runnable { startScreensaver() }
    private val themeCheckRunnable = object : Runnable {
        override fun run() {
            if (lastSettings.appearanceMode == AppearanceMode.AUTO ||
                lastSettings.drivingMode == DrivingMode.NIGHT
            ) {
                val resolved = ThemeResolver.resolve(lastSettings)
                if (resolved != palette) applyTheme()
            }
            handler.postDelayed(this, 15 * 60 * 1000L)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        container = (application as VoltApp).container
        lastSettings = container.settingsRepository.settings.value
        setContentView(R.layout.activity_main)
        bindViews()
        configureWidgets()
        applyImmersiveMode()

        lastMedia = container.mediaRepository.state.value
        lastGps = container.locationRepository.state.value
        lastConnectivity = container.connectivityMonitor.state.value
        lastWeather = container.weatherRepository.state.value
        lastObd = container.obdRepository.state.value
        lastApps = container.applicationsRepository.apps.value
        lastRhd = lastSettings.rhd

        applyRhdLayout()
        applyTheme()
        renderDock()
        renderMiniBar()
        applyShellMode()
        refreshInfoPanel()
        renderQuickStrip()

        open(Destination.fromName(lastSettings.lastScreen), persist = false)
        observeFlows()
    }

    // ------------------------------------------------------------------ views

    private fun bindViews() {
        root = findViewById(R.id.root)
        shellRoot = findViewById(R.id.shellRoot)
        body = findViewById(R.id.body)
        navRail = findViewById(R.id.navRail)
        infoPanel = findViewById(R.id.infoPanel)
        quickStrip = findViewById(R.id.quickStrip)
        miniBar = findViewById(R.id.miniBar)
        minimalView = findViewById(R.id.minimalView)
        screensaverView = findViewById(R.id.screensaver)
        contentFrame = findViewById(R.id.contentFrame)
    }

    private fun configureWidgets() {
        navRail.onSelect = { open(it) }
        quickStrip.onOpenSettings = { open(Destination.SETTINGS) }
        quickStrip.onStartScreensaver = { startScreensaver() }
        quickStrip.onOpenBrightness = {
            startActivitySafely(Intent(Settings.ACTION_DISPLAY_SETTINGS))
        }
        quickStrip.onToggleFocus = { toggleFocus() }
        quickStrip.onOpenMode = { open(Destination.VEHICLE) }
        quickStrip.onNotificationAccess = { requestNotificationAccess() }

        infoPanel.onRefreshWeather = {
            if (lastSettings.weatherLat == null) {
                toast("Set a weather location in Settings first")
                open(Destination.SETTINGS)
            } else {
                container.weatherRepository.refresh()
            }
        }
        infoPanel.onOpenWifi = { container.connectivityMonitor.openWifiSettings() }
        infoPanel.onOpenBluetooth = { container.connectivityMonitor.openBluetoothSettings() }
        infoPanel.onOpenLocation = { container.connectivityMonitor.openLocationSettings() }
        infoPanel.onOpenNetwork = {
            startActivitySafely(Intent(Settings.ACTION_WIRELESS_SETTINGS))
        }
        infoPanel.onOpenVehicle = { open(Destination.VEHICLE) }
        infoPanel.setDockCallbacks(
            onLaunch = { launchApp(it) },
            onLongPress = { showAppActions(it) },
            onOpenApps = { open(Destination.APPS) }
        )

        miniBar.onHome = { open(Destination.HOME) }
        miniBar.onPrevious = { mediaPrevious() }
        miniBar.onPlayPause = { mediaPlayPause() }
        miniBar.onNext = { mediaNext() }
        miniBar.onFocus = { toggleFocus() }
        miniBar.onScreensaver = { startScreensaver() }
        miniBar.onSettings = { open(Destination.SETTINGS) }

        minimalView.onExit = {
            setDrivingMode(DrivingMode.PARK)
        }
        minimalView.onPrevious = { mediaPrevious() }
        minimalView.onPlayPause = { mediaPlayPause() }
        minimalView.onNext = { mediaNext() }

        screensaverView.onDismiss = { stopScreensaver() }
    }

    @Suppress("DEPRECATION")
    private fun applyImmersiveMode() {
        window.decorView.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
                View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or
                View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                View.SYSTEM_UI_FLAG_FULLSCREEN or
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
            )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
    }

    // ------------------------------------------------------------- observers

    private fun observeFlows() {
        appScope.launch {
            container.settingsRepository.settings.collect { applySettings(it) }
        }
        appScope.launch {
            container.applicationsRepository.apps.collect { apps ->
                lastApps = apps
                renderDock()
                currentScreen?.onApps(apps)
            }
        }
        appScope.launch {
            container.mediaRepository.state.collect { state ->
                lastMedia = state
                renderMiniBar()
                minimalView.bind(state)
                screensaverView.bind(state)
                currentScreen?.onMedia(state)
            }
        }
        appScope.launch {
            container.connectivityMonitor.state.collect { state ->
                lastConnectivity = state
                refreshConnectivity()
                renderQuickStrip()
                currentScreen?.onConnectivity(state)
            }
        }
        appScope.launch {
            container.locationRepository.state.collect { state ->
                lastGps = state
                refreshVehicle()
                renderQuickStrip()
                currentScreen?.onGps(state)
            }
        }
        appScope.launch {
            container.weatherRepository.state.collect { state ->
                lastWeather = state
                refreshWeather()
                currentScreen?.onWeather(state)
            }
        }
        appScope.launch {
            container.obdRepository.state.collect { state ->
                lastObd = state
                currentScreen?.onObd(state)
            }
        }
    }

    // --------------------------------------------------------------- applying

    private fun applySettings(settings: AppSettings) {
        val paletteChanged = settings.themeId != lastSettings.themeId ||
            settings.appearanceMode != lastSettings.appearanceMode ||
            settings.drivingMode != lastSettings.drivingMode ||
            settings.customAccent != lastSettings.customAccent
        val rhdChanged = settings.rhd != lastSettings.rhd
        lastSettings = settings
        if (rhdChanged) {
            lastRhd = settings.rhd
            applyRhdLayout()
        }
        if (!themedOnce || paletteChanged) applyTheme()
        applyShellMode()
        renderQuickStrip()
        refreshInfoPanel()
        renderMiniBar()
        renderDock()
        currentScreen?.onSettings(settings)
        resetScreensaverTimer()
    }

    private fun applyTheme() {
        palette = ThemeResolver.resolve(lastSettings)
        themedOnce = true
        root.setBackgroundColor(palette.background)
        window.setBackgroundDrawable(ColorDrawable(palette.background))
        quickStrip.applyPalette(palette)
        navRail.applyPalette(palette)
        infoPanel.applyPalette(palette)
        miniBar.applyPalette(palette)
        minimalView.applyPalette(palette)
        screensaverView.applyPalette(palette)
        currentScreen?.let { screen ->
            screen.applyPalette(palette)
            ThemeApplier.recolorText(screen.root, palette)
        }
        refreshInfoPanel()
        renderMiniBar()
    }

    private fun applyRhdLayout() {
        body.removeAllViews()
        val railParams = LinearLayout.LayoutParams(
            dpInt(76f), LinearLayout.LayoutParams.MATCH_PARENT
        )
        val panelParams = LinearLayout.LayoutParams(
            dpInt(268f), LinearLayout.LayoutParams.MATCH_PARENT
        )
        val contentParams = LinearLayout.LayoutParams(
            0, LinearLayout.LayoutParams.MATCH_PARENT, 1f
        ).apply {
            marginStart = dpInt(10f)
            marginEnd = dpInt(10f)
        }
        if (lastSettings.rhd) {
            body.addView(infoPanel, panelParams)
            body.addView(contentFrame, contentParams)
            body.addView(navRail, railParams)
        } else {
            body.addView(navRail, railParams)
            body.addView(contentFrame, contentParams)
            body.addView(infoPanel, panelParams)
        }
    }

    private fun applyShellMode() {
        val minimal = lastSettings.drivingMode == DrivingMode.MINIMAL
        shellRoot.visibility = if (minimal) View.GONE else View.VISIBLE
        minimalView.visibility = if (minimal) View.VISIBLE else View.GONE
        val showPanel = !lastSettings.focusEnabled &&
            lastSettings.drivingMode != DrivingMode.DRIVE &&
            lastSettings.drivingMode != DrivingMode.MINIMAL
        val panelWidgets = listOf(
            WidgetId.CLOCK,
            WidgetId.VEHICLE,
            WidgetId.WEATHER,
            WidgetId.CONNECTIVITY,
            WidgetId.DOCK
        )
        val hasPanelWidgets = panelWidgets.any { lastSettings.isWidgetVisible(it) }
        infoPanel.visibility = if (showPanel && hasPanelWidgets) View.VISIBLE else View.GONE
    }

    private fun renderQuickStrip() {
        quickStrip.bind(
            lastSettings,
            lastConnectivity,
            lastGps,
            container.mediaRepository.hasNotificationAccess()
        )
    }

    private fun refreshInfoPanel() {
        infoPanel.applyWidgetVisibility(lastSettings)
        infoPanel.bindConnectivity(lastConnectivity)
        infoPanel.bindVehicle(lastGps, lastSettings.metricUnits)
        infoPanel.bindWeather(lastWeather, lastSettings.metricUnits)
    }

    private fun refreshConnectivity() {
        infoPanel.bindConnectivity(lastConnectivity)
    }

    private fun refreshVehicle() {
        infoPanel.bindVehicle(lastGps, lastSettings.metricUnits)
    }

    private fun refreshWeather() {
        infoPanel.bindWeather(lastWeather, lastSettings.metricUnits)
    }

    private fun renderDock() {
        val byPackage = lastApps.associateBy { it.packageName }
        val configured = lastSettings.dock.mapNotNull { byPackage[it] }
        val favorites = lastSettings.favorites.mapNotNull { byPackage[it] }
        val recents = lastSettings.recents.mapNotNull { byPackage[it] }
        val resolved = when {
            configured.isNotEmpty() -> configured
            favorites.isNotEmpty() -> favorites
            recents.isNotEmpty() -> recents
            else -> lastApps.take(5)
        }
        infoPanel.bindDock(resolved.take(5), container.applicationsRepository::icon)
    }

    private fun renderMiniBar() {
        miniBar.bind(
            lastMedia,
            "${destination.label}  ·  ${lastSettings.drivingMode.label}"
        )
    }

    // --------------------------------------------------------------- screens

    fun currentPalette(): VoltPalette = palette

    fun open(target: Destination, persist: Boolean = true) {
        if (target == destination && currentScreen != null) {
            if (target == Destination.HOME) currentScreen?.onResume()
            return
        }
        currentScreen?.onPause()
        val screen = screens.getOrPut(target) { createScreen(target) }
        destination = target
        currentScreen = screen
        contentFrame.removeAllViews()
        contentFrame.addView(
            screen.root,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )
        screen.applyPalette(palette)
        screen.onSettings(lastSettings)
        screen.onMedia(lastMedia)
        screen.onApps(lastApps)
        screen.onGps(lastGps)
        screen.onConnectivity(lastConnectivity)
        screen.onWeather(lastWeather)
        screen.onObd(lastObd)
        navRail.setSelected(target)
        ThemeApplier.recolorText(screen.root, palette)
        renderMiniBar()
        resetScreensaverTimer()
        if (persist) {
            container.settingsRepository.update {
                it.copy(lastScreen = target.name.lowercase(Locale.US))
            }
        }
    }

    private fun createScreen(target: Destination): Screen = when (target) {
        Destination.HOME -> DashboardScreen(this, container)
        Destination.MEDIA -> MediaScreen(this, container)
        Destination.NAVIGATE -> NavigationScreen(this, container)
        Destination.APPS -> AppsScreen(this, container)
        Destination.VEHICLE -> VehicleScreen(this, container)
        Destination.SETTINGS -> SettingsScreen(this, container)
    }

    fun currentScreenForTest(): Screen? = currentScreen

    // ------------------------------------------------------------- user actions

    fun launchApp(app: InstalledApp) {
        container.settingsRepository.recordLaunch(app.packageName)
        container.applicationsRepository.launch(app).onFailure {
            toast("Could not launch ${app.label}: ${it.message ?: "unknown error"}")
        }
    }

    fun showAppActions(app: InstalledApp) {
        val settings = lastSettings
        val inDock = app.packageName in settings.dock
        val isFavorite = app.packageName in settings.favorites
        val options = mutableListOf<String>()
        options.add("Open ${app.label}")
        options.add(if (inDock) "Remove from dock" else "Add to dock")
        options.add(if (isFavorite) "Remove favourite" else "Add favourite")
        options.add("Hide from app drawer")
        options.add("App info")
        AlertDialog.Builder(this, R.style.Theme_Volt_Dialog)
            .setTitle(app.label)
            .setItems(options.toTypedArray()) { _, index ->
                when (index) {
                    0 -> launchApp(app)
                    1 -> updateSettings {
                        if (inDock) it.copy(dock = it.dock - app.packageName)
                        else it.copy(dock = (it.dock + app.packageName).take(5))
                    }
                    2 -> updateSettings {
                        if (isFavorite) it.copy(favorites = it.favorites - app.packageName)
                        else it.copy(favorites = it.favorites + app.packageName)
                    }
                    3 -> {
                        updateSettings {
                            it.copy(
                                hiddenApps = it.hiddenApps + app.packageName,
                                dock = it.dock - app.packageName,
                                favorites = it.favorites - app.packageName
                            )
                        }
                        toast("${app.label} hidden. Restore it in Settings → Apps")
                    }
                    4 -> startActivitySafely(container.applicationsRepository.appInfoIntent(app.packageName))
                }
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        container.settingsRepository.update(transform)
    }

    fun setDrivingMode(mode: DrivingMode) {
        updateSettings { it.copy(drivingMode = mode) }
    }

    fun toggleFocus() {
        updateSettings { it.copy(focusEnabled = !it.focusEnabled) }
    }

    fun requestNotificationAccess() {
        startActivitySafely(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        toast("Enable VOLT media session access, then return")
    }

    fun requestLocationPermission() {
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            container.locationRepository.start()
            return
        }
        requestPermissions(
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ),
            REQUEST_LOCATION
        )
    }

    fun startVoiceCommand() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Say a command")
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 4)
        }
        try {
            startActivityForResult(intent, REQUEST_VOICE)
        } catch (_: Exception) {
            toast("No speech recognition service is installed")
        }
    }

    fun startScreensaver() {
        if (screensaverVisible || lastSettings.drivingMode == DrivingMode.MINIMAL) return
        if (currentScreen?.root?.findFocus() != null) {
            currentFocus?.clearFocus()
        }
        screensaverVisible = true
        screensaverView.bind(lastMedia)
        screensaverView.setReduceMotion(lastSettings.reduceMotion)
        screensaverView.visibility = View.VISIBLE
        screensaverView.bringToFront()
        screensaverView.start()
        handler.removeCallbacks(screensaverRunnable)
    }

    private fun stopScreensaver() {
        screensaverVisible = false
        screensaverView.stop()
        screensaverView.visibility = View.GONE
        resetScreensaverTimer()
    }

    private fun resetScreensaverTimer() {
        handler.removeCallbacks(screensaverRunnable)
        if (!lastSettings.screensaverEnabled || screensaverVisible) return
        if (lastSettings.drivingMode == DrivingMode.MINIMAL) return
        handler.postDelayed(
            screensaverRunnable,
            lastSettings.screensaverTimeoutSec * 1000L
        )
    }

    override fun onUserInteraction() {
        super.onUserInteraction()
        if (screensaverVisible) stopScreensaver() else resetScreensaverTimer()
    }

    fun mediaPlayPause() {
        container.mediaRepository.playPause().message?.let { toast(it) }
    }

    fun mediaNext() {
        container.mediaRepository.next().message?.let { toast(it) }
    }

    fun mediaPrevious() {
        container.mediaRepository.previous().message?.let { toast(it) }
    }

    fun mediaSeek(positionMs: Long) {
        container.mediaRepository.seekTo(positionMs).message?.let { toast(it) }
    }

    fun refreshMediaSessions() {
        container.mediaRepository.refresh()
    }

    fun voiceNavigate(destinationName: String) {
        open(Destination.NAVIGATE)
        (currentScreen as? NavigationScreen)?.navigateTo(destinationName, autoStart = true)
    }

    fun openAppByName(query: String) {
        val matches = lastApps.filter { it.label.contains(query, ignoreCase = true) }
        when {
            matches.size == 1 -> launchApp(matches.first())
            matches.isNotEmpty() -> {
                open(Destination.APPS)
                (currentScreen as? AppsScreen)?.search(query)
            }
            else -> {
                open(Destination.APPS)
                (currentScreen as? AppsScreen)?.search(query)
                toast("No installed app matched \"$query\"")
            }
        }
    }

    private fun handleVoiceResults(candidates: List<String>) {
        val command = candidates
            .map { VoiceCommandParser.parse(it) }
            .firstOrNull { it !is VoiceCommand.Unknown }
            ?: VoiceCommand.Unknown
        when (command) {
            is VoiceCommand.Home -> open(Destination.HOME)
            is VoiceCommand.PlayPause -> mediaPlayPause()
            is VoiceCommand.Next -> mediaNext()
            is VoiceCommand.Previous -> mediaPrevious()
            is VoiceCommand.Focus -> toggleFocus()
            is VoiceCommand.Screensaver -> startScreensaver()
            is VoiceCommand.ShowMedia -> open(Destination.MEDIA)
            is VoiceCommand.Mode -> setDrivingMode(command.mode)
            is VoiceCommand.Navigate -> voiceNavigate(command.destination)
            is VoiceCommand.OpenApp -> openAppByName(command.query)
            is VoiceCommand.Unknown -> toast("Command not recognised")
        }
    }

    // ---------------------------------------------------------------- dialogs

    fun showDiagnostics() {
        val entries = Diagnostics.collect(
            context = this,
            settings = lastSettings,
            appCount = lastApps.size,
            gps = lastGps,
            media = lastMedia,
            obd = lastObd,
            capabilities = container.vehicleProvider().capabilities(),
            notificationAccess = container.mediaRepository.hasNotificationAccess(),
            themeName = palette.name
        )
        val text = buildString {
            appendLine(Diagnostics.asText(entries))
            appendLine()
            appendLine("Crash logs stored locally: ${CrashLogger.list(this@MainActivity).size}")
            appendLine("No data has been uploaded anywhere.")
        }
        AlertDialog.Builder(this, R.style.Theme_Volt_Dialog)
            .setTitle("Diagnostics")
            .setMessage(text)
            .setPositiveButton("Copy") { _, _ ->
                val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                clipboard.setPrimaryClip(ClipData.newPlainText("VOLT diagnostics", text))
                toast("Diagnostics copied")
            }
            .setNeutralButton("Crash logs") { _, _ -> shareCrashLogs() }
            .setNegativeButton(R.string.close, null)
            .show()
    }

    fun shareCrashLogs() {
        val files = CrashLogger.list(this)
        if (files.isEmpty()) {
            toast("No local crash logs")
            return
        }
        val latest = files.first()
        val uri = FileProvider.getUriForFile(
            this, "$packageName.fileprovider", latest
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "VOLT crash log")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startActivitySafely(Intent.createChooser(intent, "Share crash log"))
    }

    fun clearCrashLogs() {
        CrashLogger.clear(this)
        toast("Crash logs cleared")
    }

    fun exportBackup() {
        try {
            val json = BackupCodec.export(
                lastSettings, BuildConfig.VERSION_NAME, System.currentTimeMillis()
            )
            val dir = File(cacheDir, "backup").apply { mkdirs() }
            val name = "volt-backup-" +
                SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(Date()) + ".json"
            val file = File(dir, name)
            file.writeText(json)
            val uri = FileProvider.getUriForFile(
                this, "$packageName.fileprovider", file
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/json"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivitySafely(Intent.createChooser(intent, "Export VOLT backup"))
        } catch (error: Exception) {
            toast("Export failed: ${error.message}")
        }
    }

    fun importBackup() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "application/json"
            putExtra(
                Intent.EXTRA_MIME_TYPES,
                arrayOf("application/json", "text/plain", "application/octet-stream")
            )
        }
        try {
            startActivityForResult(intent, REQUEST_IMPORT)
        } catch (_: Exception) {
            toast("No file picker is available")
        }
    }

    private fun handleImportedBackup(uri: Uri) {
        val raw = try {
            contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                it.readText()
            }
        } catch (error: Exception) {
            null
        }
        if (raw.isNullOrBlank()) {
            toast("Could not read the selected backup")
            return
        }
        BackupCodec.parse(raw).onSuccess { restored ->
            AlertDialog.Builder(this, R.style.Theme_Volt_Dialog)
                .setTitle("Restore backup?")
                .setMessage(
                    "This replaces the current theme, layout, preferences and shortcuts. " +
                        "Media data and crash logs are not part of backups."
                )
                .setPositiveButton("Restore") { _, _ ->
                    container.settingsRepository.replaceAll(restored)
                    open(Destination.HOME)
                    toast("Backup restored")
                }
                .setNegativeButton(R.string.cancel, null)
                .show()
        }.onFailure {
            toast("Invalid backup: ${it.message}")
        }
    }

    fun resetSettings() {
        AlertDialog.Builder(this, R.style.Theme_Volt_Dialog)
            .setTitle("Reset VOLT?")
            .setMessage("This clears themes, layout, shortcuts and preferences on this device.")
            .setPositiveButton("Reset") { _, _ ->
                container.settingsRepository.replaceAll(AppSettings())
                open(Destination.HOME)
                toast("Settings reset")
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    fun confirm(title: String, message: String, action: String, onConfirm: () -> Unit) {
        AlertDialog.Builder(this, R.style.Theme_Volt_Dialog)
            .setTitle(title)
            .setMessage(message)
            .setPositiveButton(action) { _, _ -> onConfirm() }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    fun startActivitySafely(intent: Intent) {
        try {
            startActivity(intent)
        } catch (error: Exception) {
            toast("No app can handle this action: ${error.message}")
        }
    }

    fun appVersion(): String = runCatching {
        val info = packageManager.getPackageInfo(packageName, 0)
        "${info.versionName} (${info.longVersionCode})"
    }.getOrDefault("unknown")

    // --------------------------------------------------------------- lifecycle

    override fun onStart() {
        super.onStart()
        if (lastSettings.screensaverEnabled) resetScreensaverTimer()
        handler.removeCallbacks(themeCheckRunnable)
        handler.postDelayed(themeCheckRunnable, 15 * 60 * 1000L)
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            container.locationRepository.start()
        }
        container.mediaRepository.start()
        container.weatherRepository.refreshIfStale()
        container.connectivityMonitor.refresh()
        renderQuickStrip()
        if (lastObd.status == ObdStatus.CONNECTED) {
            // Polling continues in the repository; nothing to restart.
        }
    }

    override fun onStop() {
        super.onStop()
        handler.removeCallbacks(themeCheckRunnable)
        container.locationRepository.stop()
        container.mediaRepository.stop()
        handler.removeCallbacks(screensaverRunnable)
    }

    override fun onResume() {
        super.onResume()
        applyImmersiveMode()
        renderQuickStrip()
        container.connectivityMonitor.refresh()
        val access = container.mediaRepository.hasNotificationAccess()
        if (access) container.mediaRepository.start()
    }

    override fun onDestroy() {
        super.onDestroy()
        appScope.cancel()
        handler.removeCallbacksAndMessages(null)
        container.locationRepository.stop()
        container.mediaRepository.stop()
        container.obdRepository.close()
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        setIntent(intent)
        open(Destination.HOME)
    }

    @Deprecated("Required for API 29 automotive back behaviour")
    override fun onBackPressed() {
        if (screensaverVisible) {
            stopScreensaver()
            return
        }
        if (destination != Destination.HOME) {
            open(Destination.HOME)
        } else {
            // Stay in the launcher: back on the home screen must not blank the display.
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        when (keyCode) {
            KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,
            KeyEvent.KEYCODE_HEADSETHOOK -> {
                mediaPlayPause()
                return true
            }

            KeyEvent.KEYCODE_MEDIA_NEXT -> {
                mediaNext()
                return true
            }

            KeyEvent.KEYCODE_MEDIA_PREVIOUS -> {
                mediaPrevious()
                return true
            }

            KeyEvent.KEYCODE_HOME -> {
                open(Destination.HOME)
                return true
            }
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_LOCATION) {
            val granted = grantResults.any { it == PackageManager.PERMISSION_GRANTED }
            if (granted) {
                container.locationRepository.start()
            } else {
                toast("GPS features need location permission")
            }
        }
    }

    @Deprecated("Activity result API is not required for these one-shot intents")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        when (requestCode) {
            REQUEST_VOICE -> {
                if (resultCode != RESULT_OK) return
                val candidates = data
                    ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                    .orEmpty()
                if (candidates.isEmpty()) {
                    toast("Nothing was recognised")
                } else {
                    handleVoiceResults(candidates)
                }
            }

            REQUEST_IMPORT -> {
                if (resultCode != RESULT_OK) return
                data?.data?.let { handleImportedBackup(it) }
            }
        }
    }

    companion object {
        private const val REQUEST_LOCATION = 1201
        private const val REQUEST_VOICE = 1202
        private const val REQUEST_IMPORT = 1203
    }
}
