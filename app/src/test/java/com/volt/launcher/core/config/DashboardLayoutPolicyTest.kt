package com.volt.launcher.core.config

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DashboardLayoutPolicyTest {

    @Test
    fun `move shifts a widget and clamps at the ends`() {
        val order = listOf("a", "b", "c")
        assertEquals(listOf("b", "a", "c"), DashboardLayoutPolicy.move(order, "a", 1))
        assertEquals(listOf("b", "a", "c"), DashboardLayoutPolicy.move(order, "b", -1))
        assertEquals(order, DashboardLayoutPolicy.move(order, "a", -1))
        assertEquals(order, DashboardLayoutPolicy.move(order, "c", 1))
    }

    @Test
    fun `unknown ids and zero deltas are ignored`() {
        val order = listOf("a", "b")
        assertEquals(order, DashboardLayoutPolicy.move(order, "missing", 1))
        assertEquals(order, DashboardLayoutPolicy.move(order, "a", 0))
    }

    @Test
    fun `the last visible widget cannot be hidden`() {
        val order = listOf("a", "b", "c")
        val visible = setOf("a")
        assertEquals(setOf("a"), DashboardLayoutPolicy.setVisible(visible, order, "a", false))
        assertEquals(setOf("a", "b"), DashboardLayoutPolicy.setVisible(visible, order, "b", true))
    }

    @Test
    fun `normalize drops unknown ids and restores missing widgets`() {
        val (order, visible) = DashboardLayoutPolicy.normalize(
            order = listOf("b", "unknown"),
            visibility = setOf("b", "unknown"),
            known = listOf("a", "b", "c")
        )
        assertEquals(listOf("b", "a", "c"), order)
        assertEquals(setOf("b"), visible)
        assertTrue(order.containsAll(listOf("a", "b", "c")))
    }
}
