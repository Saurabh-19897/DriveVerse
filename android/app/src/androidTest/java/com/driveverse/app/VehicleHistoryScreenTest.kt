package com.driveverse.app

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.driveverse.app.core.domain.vehicle.*
import com.driveverse.app.ui.screens.VehicleHistoryScreen
import java.math.BigDecimal
import java.time.Instant
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class VehicleHistoryScreenTest {
    @get:Rule val compose = createComposeRule()
    private val vehicle = VehicleProfile(
        "v", VehicleType.CAR, "Synthetic car", null, null, null, null, null, FuelType.PETROL,
        null, null, null, null, null, null, null, null, null, null, null, null,
    )
    private val now = Instant.now().toEpochMilli()
    private val source = VehicleHistorySource(vehicle, 0, 0, emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList())
    private val access = MutableStateFlow<VehicleHistoryAccess>(VehicleHistoryAccess.Available(source))
    private val vm = VehicleHistoryViewModel(object : VehicleHistoryRepository {
        override fun observe(vehicleId: String) = access
    })
    private var opened: Pair<HistoryKind, String>? = null
    private fun show() {
        compose.setContent { MaterialTheme { VehicleHistoryScreen("v", vm) { kind, id -> opened = kind to id } } }
        compose.waitUntil(5_000) { vm.state.value?.access is VehicleHistoryAccess.Available }
        compose.onNodeWithText("Synthetic car").assertExists()
    }

    @Test fun filtersValidateAndIdentifyPeriod() {
        show()
        compose.onNodeWithText("Custom").performClick()
        compose.onNodeWithText("Start (YYYY-MM-DD)").performTextInput("2026-02-02")
        compose.onNodeWithText("End (YYYY-MM-DD)").performTextInput("2026-02-01")
        compose.onNodeWithText("Apply").performClick()
        compose.onNodeWithText("Enter valid dates in order.").assertExists()
        compose.onNodeWithText("End (YYYY-MM-DD)").performTextClearance()
        compose.onNodeWithText("End (YYYY-MM-DD)").performTextInput("2026-02-03")
        compose.onNodeWithText("Apply").performClick()
        compose.onNodeWithText("Selected period: 2026-02-02 through 2026-02-03").assertExists()
        compose.onNodeWithText("All time").performClick()
        compose.onNodeWithText("Selected period: All time").assertExists()
    }

    @Test fun emptySinglePointAndRecordNavigation() {
        show()
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("No readings in this period."))
        compose.onNodeWithText("No readings in this period.").assertExists()
        access.value = VehicleHistoryAccess.Available(source.copy(
            readings = listOf(OdometerReading("reading", BigDecimal("123.4"), now, "STANDALONE", false)),
        ))
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("One recorded reading"))
        compose.onNodeWithText("One recorded reading").assertExists()
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("View record"))
        compose.onNodeWithText("View record").performClick()
        assertEquals(HistoryKind.ODOMETER to "reading", opened)
        access.value = VehicleHistoryAccess.Unavailable
        compose.onNodeWithText("Vehicle unavailable").assertExists()
    }
}
