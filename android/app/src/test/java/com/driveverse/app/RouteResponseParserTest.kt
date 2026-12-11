package com.driveverse.app

import com.driveverse.app.core.data.routing.toNearbyPlaces
import com.driveverse.app.core.data.routing.toRouteSummary
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertNotNull
import org.junit.Test

class RouteResponseParserTest {
    @Test
    fun parsesRoadRouteSummaryAndCoordinates() {
        val response = JSONObject(
            """{"features":[{"properties":{"summary":{"distance":1250.5,"duration":180.0}},"geometry":{"coordinates":[[77.5,12.9],[78.0,13.0]]}}]}""",
        )

        val route = response.toRouteSummary()

        assertNotNull(route)
        assertEquals(1250.5, route!!.distanceMeters, 0.0)
        assertEquals(180.0, route.durationSeconds, 0.0)
        assertEquals(2, route.coordinates.size)
        assertEquals(12.9, route.coordinates.first().latitude, 0.0)
    }

    @Test
    fun rejectsProviderCoordinatesOutsideLatitudeAndLongitudeRanges() {
        val response = JSONObject(
            """{"features":[{"properties":{"summary":{"distance":100,"duration":30}},"geometry":{"coordinates":[[200,12],[78,13]]}}]}""",
        )

        assertNull(response.toRouteSummary())
    }

    @Test
    fun parsesOpenPoiServiceNameAndCategoryFields() {
        val response = JSONObject(
            """{"features":[{"geometry":{"coordinates":[77.5,12.9]},"properties":{"osm_tags":{"name":"Sample fuel stop"},"category_ids":{"596":{"category_name":"fuel"}}}}]}""",
        )

        val places = response.toNearbyPlaces()

        assertNotNull(places)
        assertEquals("Sample fuel stop", places!!.single().name)
        assertEquals("fuel", places.single().category)
        assertEquals(12.9, places.single().point.latitude, 0.0)
    }
}
