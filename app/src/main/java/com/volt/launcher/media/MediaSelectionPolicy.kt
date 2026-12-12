package com.volt.launcher.media

/** Minimal information needed to choose a media session without Android types. */
data class MediaCandidate(
    val packageName: String,
    val playing: Boolean,
    val hasMetadata: Boolean
)

/**
 * Deterministic active-session selection. A configured preferred player wins
 * when it is present; otherwise VOLT keeps the previous player if it still has
 * meaningful state, then prefers a genuinely playing session, then any session.
 */
object MediaSelectionPolicy {
    fun choose(
        candidates: List<MediaCandidate>,
        preferredPackage: String? = null,
        previousPackage: String? = null
    ): String? {
        if (candidates.isEmpty()) return null
        val preferred = preferredPackage?.let { pkg ->
            candidates.firstOrNull { it.packageName == pkg }
        }
        if (preferred != null && (preferred.playing || preferred.hasMetadata)) {
            return preferred.packageName
        }

        val previous = previousPackage?.let { pkg ->
            candidates.firstOrNull { it.packageName == pkg }
        }
        if (previous != null && (previous.playing || previous.hasMetadata)) {
            return previous.packageName
        }

        candidates.firstOrNull { it.playing }?.let { return it.packageName }

        if (preferred != null) return preferred.packageName
        if (previous != null) return previous.packageName
        return candidates.first().packageName
    }
}
