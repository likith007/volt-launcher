package com.volt.launcher.applications

import com.volt.launcher.core.config.AppSort
import java.util.Locale

/**
 * Pure ordering logic for the app drawer. Kept independent of Android views so the
 * three sort modes can be unit tested on the JVM.
 */
object AppSortEngine {
    fun <T> sort(
        items: List<T>,
        sort: AppSort,
        label: (T) -> String,
        packageName: (T) -> String,
        launchCounts: Map<String, Int>,
        recents: List<String>
    ): List<T> {
        fun labelOf(item: T): String = label(item).lowercase(Locale.US)
        return when (sort) {
            AppSort.ALPHABETICAL -> items.sortedBy(::labelOf)
            AppSort.USAGE -> items.sortedWith(
                compareByDescending<T> { launchCounts[packageName(it)] ?: 0 }
                    .thenBy(::labelOf)
            )
            AppSort.RECENT -> {
                val order = recents.withIndex().associate { (index, pkg) -> pkg to index }
                items.sortedWith(
                    compareBy<T> { order[packageName(it)] ?: Int.MAX_VALUE }
                        .thenBy(::labelOf)
                )
            }
        }
    }
}
