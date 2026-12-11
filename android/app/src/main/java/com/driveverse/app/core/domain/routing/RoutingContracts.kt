package com.driveverse.app.core.domain.routing

data class GeoPoint(val latitude: Double, val longitude: Double)

data class RouteSummary(
    val distanceMeters: Double,
    val durationSeconds: Double,
    val coordinates: List<GeoPoint>,
)

data class GeocodedPlace(val label: String, val point: GeoPoint)

data class NearbyPlace(val name: String, val category: String?, val point: GeoPoint)

enum class CloudFailureReason {
    AUTHENTICATION_REQUIRED,
    CONFIGURATION_MISSING,
    RATE_LIMITED,
    INVALID_REQUEST,
    NETWORK_UNAVAILABLE,
    PROVIDER_UNAVAILABLE,
    INVALID_PROVIDER_RESPONSE,
}

sealed interface CloudResult<out T> {
    data class Success<T>(val value: T) : CloudResult<T>
    data class Failure(val reason: CloudFailureReason) : CloudResult<Nothing>
}

interface RouteRepository {
    suspend fun directions(waypoints: List<GeoPoint>): CloudResult<RouteSummary>
    suspend fun geocode(text: String): CloudResult<List<GeocodedPlace>>
    suspend fun reverseGeocode(point: GeoPoint): CloudResult<List<GeocodedPlace>>
}

interface PlaceRepository {
    suspend fun searchNearby(point: GeoPoint, categories: List<String>, radiusMeters: Int = 2_000): CloudResult<List<NearbyPlace>>
}

interface MapConfigurationProvider {
    fun styleUrl(): String
}
