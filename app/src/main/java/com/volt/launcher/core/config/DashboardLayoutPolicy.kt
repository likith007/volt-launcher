package com.volt.launcher.core.config

/**
 * Pure helpers for the dashboard widget editor. The editor intentionally uses
 * explicit move-up/move-down actions instead of drag-and-drop: that is reliable
 * with a resistive or poorly calibrated head-unit touch panel.
 */
object DashboardLayoutPolicy {

    /** Moves [id] by [delta] positions, clamping at the ends. Unknown ids are ignored. */
    fun move(order: List<String>, id: String, delta: Int): List<String> {
        val current = order.distinct().toMutableList()
        val from = current.indexOf(id)
        if (from < 0 || delta == 0) return current
        val to = (from + delta).coerceIn(0, current.lastIndex)
        if (to == from) return current
        val value = current.removeAt(from)
        current.add(to, value)
        return current
    }

    /** Applies a visibility change while keeping at least one widget visible. */
    fun setVisible(
        visibility: Set<String>,
        order: List<String>,
        id: String,
        visible: Boolean
    ): Set<String> {
        val known = order.toSet()
        if (id !in known) return visibility.filter { it in known }.toSet()
        val next = if (visible) visibility + id else visibility - id
        val filtered = next.filter { it in known }.toSet()
        return if (filtered.isEmpty()) setOf(order.first()) else filtered
    }

    /** Drops unknown ids and restores any missing ids at the end of the order. */
    fun normalize(order: List<String>, visibility: Set<String>, known: List<String>): Pair<List<String>, Set<String>> {
        val knownSet = known.toSet()
        val normalizedOrder = (order.filter { it in knownSet }.distinct() +
            known.filter { it !in order }).distinct()
        val normalizedVisible = visibility.filter { it in knownSet }.toSet()
            .ifEmpty { knownSet }
        return normalizedOrder to normalizedVisible
    }
}
