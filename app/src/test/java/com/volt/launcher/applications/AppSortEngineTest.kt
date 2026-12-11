package com.volt.launcher.applications

import com.volt.launcher.core.config.AppSort
import org.junit.Assert.assertEquals
import org.junit.Test

class AppSortEngineTest {

    private data class Entry(val label: String, val pkg: String)

    private val entries = listOf(
        Entry("Maps", "com.maps"),
        Entry("Spotify", "com.spotify"),
        Entry("Clock", "com.clock"),
        Entry("YouTube", "com.youtube")
    )
    private val counts = mapOf("com.youtube" to 9, "com.clock" to 3, "com.maps" to 1)
    private val recents = listOf("com.spotify", "com.maps")

    private fun sort(mode: AppSort) = AppSortEngine.sort(
        items = entries,
        sort = mode,
        label = { it.label },
        packageName = { it.pkg },
        launchCounts = counts,
        recents = recents
    ).map { it.label }

    @Test
    fun `alphabetical sort is case insensitive`() {
        assertEquals(listOf("Clock", "Maps", "Spotify", "YouTube"), sort(AppSort.ALPHABETICAL))
    }

    @Test
    fun `usage sort puts the most launched first and breaks ties by name`() {
        assertEquals(listOf("YouTube", "Clock", "Maps", "Spotify"), sort(AppSort.USAGE))
    }

    @Test
    fun `recent sort follows stored launch order then falls back to name`() {
        assertEquals(listOf("Spotify", "Maps", "Clock", "YouTube"), sort(AppSort.RECENT))
    }

    @Test
    fun `empty lists stay empty`() {
        assertEquals(
            emptyList<Entry>(),
            AppSortEngine.sort<Entry>(
                items = emptyList(),
                sort = AppSort.RECENT,
                label = { it.label },
                packageName = { it.pkg },
                launchCounts = emptyMap(),
                recents = emptyList()
            )
        )
    }
}
