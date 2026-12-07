package com.driveverse.app

import com.driveverse.app.ui.navigation.DriveVerseDestination
import org.junit.Assert.assertEquals
import org.junit.Test

class DriveVerseDestinationTest {
    @Test
    fun moduleRouteEncodesAndDecodesArguments() {
        val route = DriveVerseDestination.Module.createRoute("trip memories")
        assertEquals("trip memories", DriveVerseDestination.Module.decode(route.substringAfter("module/")))
    }
}
