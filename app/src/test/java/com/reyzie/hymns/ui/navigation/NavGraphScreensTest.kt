package com.reyzie.hymns.ui.navigation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NavGraphScreensTest {

    @Test
    fun theNavGraphHasEveryTabOfEverySection() {
        listOf(mainScreens, christmasMainScreens, mtMainScreens).forEach { section ->
            assertTrue(navGraphScreens.containsAll(section))
        }
    }

    @Test
    fun noRouteIsRegisteredTwice() {
        val routes = navGraphScreens.map { it.route }
        assertEquals(routes.distinct(), routes)
    }
}
