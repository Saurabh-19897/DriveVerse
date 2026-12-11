package com.driveverse.app

import com.driveverse.app.core.integration.notifications.NotificationCategory
import com.driveverse.app.core.integration.notifications.NotificationDestination
import com.driveverse.app.core.integration.notifications.NotificationPayloadParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NotificationPayloadParserTest {
    @Test
    fun parsesKnownCategoryAndRoutesToTrips() {
        val payload = NotificationPayloadParser.parse(mapOf("event_id" to "event_1", "category" to "PIT_STOP"))

        assertEquals("event_1", payload?.eventId)
        assertEquals(NotificationCategory.PIT_STOP, payload?.category)
        assertEquals(NotificationDestination.TRIPS, payload?.destination)
    }

    @Test
    fun routesVehicleMaintenanceToVehicles() {
        val payload = NotificationPayloadParser.parse(
            mapOf("event_id" to "maintenance-1", "category" to "vehicle_maintenance"),
        )

        assertEquals(NotificationDestination.VEHICLES, payload?.destination)
    }

    @Test
    fun rejectsUnknownCategory() {
        assertNull(NotificationPayloadParser.parse(mapOf("event_id" to "event_1", "category" to "ADMIN")))
    }

    @Test
    fun rejectsInvalidOrMissingEventId() {
        assertNull(NotificationPayloadParser.parse(mapOf("event_id" to "", "category" to "MILESTONE")))
        assertNull(NotificationPayloadParser.parse(mapOf("category" to "MILESTONE")))
    }
}
