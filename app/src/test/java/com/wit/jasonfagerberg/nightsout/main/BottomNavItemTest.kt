package com.wit.jasonfagerberg.nightsout.main

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class BottomNavItemTest {

    @Test
    fun destinationsHaveDistinctRoutesAndLabels() {
        val items = listOf(BottomNavItem.Home, BottomNavItem.Log, BottomNavItem.Profile)
        assertEquals(3, items.map { it.route }.toSet().size)
        assertEquals(3, items.map { it.label }.toSet().size)
        assertEquals("home", BottomNavItem.Home.route)
        assertEquals("log", BottomNavItem.Log.route)
        assertEquals("profile", BottomNavItem.Profile.route)
    }

    @Test
    fun logUsesDistinctIconsFromHomeAndProfile() {
        // Regression guard for #130: Log and Profile must not share the Person icon.
        assertNotEquals(BottomNavItem.Profile.selectedIcon, BottomNavItem.Log.selectedIcon)
        assertNotEquals(BottomNavItem.Profile.unselectedIcon, BottomNavItem.Log.unselectedIcon)
        assertNotEquals(BottomNavItem.Home.selectedIcon, BottomNavItem.Log.selectedIcon)
        assertNotEquals(BottomNavItem.Home.unselectedIcon, BottomNavItem.Log.unselectedIcon)
    }

    @Test
    fun selectedAndUnselectedIconsDifferPerDestination() {
        listOf(BottomNavItem.Home, BottomNavItem.Log, BottomNavItem.Profile).forEach { item ->
            assertNotEquals(item.selectedIcon, item.unselectedIcon)
        }
    }
}
