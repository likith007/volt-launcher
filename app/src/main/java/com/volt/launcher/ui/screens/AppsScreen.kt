package com.volt.launcher.ui.screens

import android.graphics.Bitmap
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.EditText
import android.widget.GridView
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import com.volt.launcher.R
import com.volt.launcher.applications.AppSortEngine
import com.volt.launcher.applications.InstalledApp
import com.volt.launcher.core.common.dpInt
import com.volt.launcher.core.common.setPressableBackground
import com.volt.launcher.core.config.AppSettings
import com.volt.launcher.core.config.AppSort
import com.volt.launcher.data.AppContainer
import com.volt.launcher.design.theme.VoltPalette
import com.volt.launcher.ui.Screen
import kotlinx.coroutines.launch

class AppsScreen(
    host: com.volt.launcher.MainActivity,
    container: AppContainer
) : Screen(host, container, R.layout.screen_apps) {

    private val appCount: TextView = root.findViewById(R.id.appCount)
    private val sortButton: TextView = root.findViewById(R.id.sortButton)
    private val search: EditText = root.findViewById(R.id.search)
    private val clearSearch: ImageButton = root.findViewById(R.id.clearSearch)
    private val grid: GridView = root.findViewById(R.id.grid)
    private val emptyState: View = root.findViewById(R.id.emptyState)
    private val emptyText: TextView = root.findViewById(R.id.emptyText)
    private val loading: View = root.findViewById(R.id.loading)

    private var allApps: List<InstalledApp> = emptyList()
    private var settings: AppSettings = AppSettings()
    private var query: String = ""
    private val shown = mutableListOf<InstalledApp>()
    private val adapter = AppGridAdapter()

    init {
        grid.adapter = adapter
        grid.setOnItemClickListener { _, _, position, _ ->
            shown.getOrNull(position)?.let { host.launchApp(it) }
        }
        grid.setOnItemLongClickListener { _, _, position, _ ->
            shown.getOrNull(position)?.let {
                host.showAppActions(it)
                true
            } ?: false
        }
        sortButton.setOnClickListener { cycleSort() }
        clearSearch.setOnClickListener {
            search.setText("")
            query = ""
            refresh()
        }
        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) {
                query = s?.toString().orEmpty()
                clearSearch.visibility =
                    if (query.isBlank()) View.GONE else View.VISIBLE
                refresh()
            }
        })

        host.appScope.launch {
            container.applicationsRepository.loading.collect { value ->
                loading.visibility =
                    if (value && allApps.isEmpty()) View.VISIBLE else View.GONE
            }
        }
        host.appScope.launch {
            container.applicationsRepository.error.collect { message ->
                if (!message.isNullOrBlank() && allApps.isEmpty()) {
                    emptyText.text = message
                    emptyState.visibility = View.VISIBLE
                }
            }
        }
    }

    fun search(query: String) {
        search.setText(query)
        search.setSelection(search.text.length)
    }

    override fun applyPalette(palette: VoltPalette) {
        root.setBackgroundColor(palette.background)
        appCount.setTextColor(palette.textSecondary)
        sortButton.setTextColor(palette.text)
        sortButton.setPressableBackground(
            fill = palette.accentSoft, radiusDp = 12f,
            ripple = accentAlpha(palette, 50)
        )
        search.setTextColor(palette.text)
        search.setHintTextColor(palette.textSecondary)
        clearSearch.setColorFilter(palette.textSecondary)
        emptyText.setTextColor(palette.textSecondary)
        (emptyState as? ViewGroup)?.getChildAt(0)?.let { icon ->
            (icon as? ImageView)?.setColorFilter(palette.textSecondary)
        }
        (loading as? android.widget.ProgressBar)?.indeterminateTintList =
            android.content.res.ColorStateList.valueOf(palette.accent)
        grid.setBackgroundColor(palette.background)
        adapter.notifyDataSetChanged()
        super.applyPalette(palette)
    }

    override fun onSettings(value: AppSettings) {
        settings = value
        sortButton.text = value.appSort.label
        refresh()
    }

    override fun onApps(apps: List<InstalledApp>) {
        allApps = apps
        refresh()
    }

    override fun onResume() {
        refresh()
    }

    private fun refresh() {
        val visible = allApps.filter { it.packageName !in settings.hiddenApps }
        val filtered = if (query.isBlank()) {
            visible
        } else {
            val needle = query.trim()
            visible.filter {
                it.label.contains(needle, ignoreCase = true) ||
                    it.packageName.contains(needle, ignoreCase = true)
            }
        }
        val sorted = AppSortEngine.sort(
            items = filtered,
            sort = settings.appSort,
            label = { it.label },
            packageName = { it.packageName },
            launchCounts = settings.launchCounts,
            recents = settings.recents
        )
        shown.clear()
        shown.addAll(sorted)
        adapter.notifyDataSetChanged()
        appCount.text = if (query.isBlank()) {
            "${visible.size} installed"
        } else {
            "${shown.size} of ${visible.size}"
        }
        emptyState.visibility = if (shown.isEmpty()) View.VISIBLE else View.GONE
        emptyText.text = when {
            allApps.isEmpty() -> "No launchable applications were found"
            query.isNotBlank() -> "No applications match \"$query\""
            else -> "All applications are hidden. Restore them in Settings → Apps"
        }
        loading.visibility =
            if (container.applicationsRepository.loading.value && allApps.isEmpty()) {
                View.VISIBLE
            } else {
                View.GONE
            }
    }

    private fun cycleSort() {
        val next = when (settings.appSort) {
            AppSort.ALPHABETICAL -> AppSort.USAGE
            AppSort.USAGE -> AppSort.RECENT
            AppSort.RECENT -> AppSort.ALPHABETICAL
        }
        host.updateSettings { it.copy(appSort = next) }
        host.toast("Sorting: ${next.label}")
    }

    private fun accentAlpha(palette: VoltPalette, alpha: Int): Int =
        (palette.accent and 0x00FFFFFF) or (alpha shl 24)

    private inner class AppGridAdapter : BaseAdapter() {
        override fun getCount(): Int = shown.size

        override fun getItem(position: Int): InstalledApp = shown[position]

        override fun getItemId(position: Int): Long =
            shown[position].component.flattenToString().hashCode().toLong()

        override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
            val view = convertView
                ?: host.layoutInflater.inflate(R.layout.item_app, parent, false)
            val app = shown[position]
            val palette = host.currentPalette()
            val icon = view.findViewById<ImageView>(R.id.icon)
            val label = view.findViewById<TextView>(R.id.label)
            val badge = view.findViewById<ImageView>(R.id.pinBadge)

            val bitmap: Bitmap? = container.applicationsRepository.icon(app.packageName)
            if (bitmap != null) {
                icon.setImageBitmap(bitmap)
                icon.clearColorFilter()
            } else {
                icon.setImageResource(R.drawable.ic_apps)
                icon.setColorFilter(palette.textSecondary)
            }
            label.text = app.label
            label.setTextColor(palette.text)
            badge.visibility =
                if (app.packageName in settings.favorites) View.VISIBLE else View.GONE
            badge.setColorFilter(palette.accent)
            view.setPressableBackground(
                fill = 0x00000000, radiusDp = 14f, ripple = accentAlpha(palette, 44)
            )
            return view
        }
    }
}
