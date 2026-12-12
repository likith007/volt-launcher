package com.volt.launcher.media

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MediaSelectionPolicyTest {

    @Test
    fun `no candidates returns null`() {
        assertNull(MediaSelectionPolicy.choose(emptyList()))
    }

    @Test
    fun `preferred player wins when it has meaningful state`() {
        val candidates = listOf(
            MediaCandidate("com.other", playing = true, hasMetadata = true),
            MediaCandidate("com.preferred", playing = false, hasMetadata = true)
        )
        assertEquals(
            "com.preferred",
            MediaSelectionPolicy.choose(candidates, "com.preferred", null)
        )
    }

    @Test
    fun `previous player is kept while it is active`() {
        val candidates = listOf(
            MediaCandidate("com.new", playing = true, hasMetadata = true),
            MediaCandidate("com.previous", playing = true, hasMetadata = true)
        )
        assertEquals(
            "com.previous",
            MediaSelectionPolicy.choose(candidates, null, "com.previous")
        )
    }

    @Test
    fun `a genuinely playing session is preferred over idle sessions`() {
        val candidates = listOf(
            MediaCandidate("com.idle", playing = false, hasMetadata = false),
            MediaCandidate("com.playing", playing = true, hasMetadata = true)
        )
        assertEquals("com.playing", MediaSelectionPolicy.choose(candidates))
    }

    @Test
    fun `preferred falls back to a paused session over an unrelated playing one`() {
        val candidates = listOf(
            MediaCandidate("com.playing", playing = true, hasMetadata = true),
            MediaCandidate("com.preferred", playing = false, hasMetadata = false)
        )
        assertEquals(
            "com.playing",
            MediaSelectionPolicy.choose(candidates, "com.preferred", null)
        )
    }
}
