package com.driveverse.app.core.data.routing

import com.driveverse.app.core.domain.auth.AuthRepository
import com.driveverse.app.core.domain.auth.AuthResult
import com.driveverse.app.core.domain.routing.CloudFailureReason
import com.driveverse.app.core.domain.routing.CloudResult
import com.driveverse.app.core.domain.routing.GeoPoint
import com.driveverse.app.core.domain.routing.GeocodedPlace
import com.driveverse.app.core.domain.routing.RouteRepository
import com.driveverse.app.core.domain.routing.RouteSummary
import com.driveverse.app.core.integration.supabase.EdgeFunctionClient
import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import org.json.JSONObject
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class EdgeFunctionRouteRepository @Inject constructor(
    private val authRepository: AuthRepository,
    private val edgeFunctionClient: EdgeFunctionClient,
) : RouteRepository {
    override suspend fun directions(waypoints: List<GeoPoint>): CloudResult<RouteSummary> {
        if (waypoints.size !in 2..10 || waypoints.any { !it.isValid() }) {
            return CloudResult.Failure(CloudFailureReason.INVALID_REQUEST)
        }
        val coordinates = JSONArray().apply {
            waypoints.forEach { point -> put(JSONArray().put(point.longitude).put(point.latitude)) }
        }
        val response = call(JSONObject().put("operation", "directions").put("coordinates", coordinates))
        if (response !is CallResult.Success) return response.toFailure()
        return response.value.toRouteSummary()?.let { CloudResult.Success(it) }
            ?: CloudResult.Failure(CloudFailureReason.INVALID_PROVIDER_RESPONSE)
    }

    override suspend fun geocode(text: String): CloudResult<List<GeocodedPlace>> {
        val normalized = text.trim()
        if (normalized.isEmpty() || normalized.length > 200) return CloudResult.Failure(CloudFailureReason.INVALID_REQUEST)
        val response = call(JSONObject().put("operation", "geocoding").put("text", normalized))
        if (response !is CallResult.Success) return response.toFailure()
        return response.value.toGeocodedPlaces()?.let { CloudResult.Success(it) }
            ?: CloudResult.Failure(CloudFailureReason.INVALID_PROVIDER_RESPONSE)
    }

    override suspend fun reverseGeocode(point: GeoPoint): CloudResult<List<GeocodedPlace>> {
        if (!point.isValid()) return CloudResult.Failure(CloudFailureReason.INVALID_REQUEST)
        val response = call(
            JSONObject().put("operation", "reverse_geocoding")
                .put("coordinate", JSONArray().put(point.longitude).put(point.latitude)),
        )
        if (response !is CallResult.Success) return response.toFailure()
        return response.value.toGeocodedPlaces()?.let { CloudResult.Success(it) }
            ?: CloudResult.Failure(CloudFailureReason.INVALID_PROVIDER_RESPONSE)
    }

    private suspend fun call(payload: JSONObject): CallResult {
        val token = when (val result = authRepository.idToken()) {
            is AuthResult.Success -> result.value
            is AuthResult.Failure -> return CallResult.Failure(CloudFailureReason.AUTHENTICATION_REQUIRED)
        }
        return try {
            val response = edgeFunctionClient.postJson("route-provider", token, payload)
            if (response.isSuccessful) {
                response.jsonOrNull()?.let { CallResult.Success(it) }
                    ?: CallResult.Failure(CloudFailureReason.INVALID_PROVIDER_RESPONSE)
            } else {
                CallResult.Failure(mapHttpStatus(response.status))
            }
        } catch (error: CancellationException) {
            throw error
        } catch (_: SocketTimeoutException) {
            CallResult.Failure(CloudFailureReason.NETWORK_UNAVAILABLE)
        } catch (_: UnknownHostException) {
            CallResult.Failure(CloudFailureReason.NETWORK_UNAVAILABLE)
        } catch (_: Exception) {
            CallResult.Failure(CloudFailureReason.PROVIDER_UNAVAILABLE)
        }
    }
}

private sealed interface CallResult {
    data class Success(val value: JSONObject) : CallResult
    data class Failure(val reason: CloudFailureReason) : CallResult
}

private fun CallResult.toFailure(): CloudResult.Failure =
    CloudResult.Failure((this as CallResult.Failure).reason)

private fun mapHttpStatus(status: Int): CloudFailureReason = when (status) {
    400 -> CloudFailureReason.INVALID_REQUEST
    401 -> CloudFailureReason.AUTHENTICATION_REQUIRED
    429 -> CloudFailureReason.RATE_LIMITED
    503 -> CloudFailureReason.CONFIGURATION_MISSING
    else -> CloudFailureReason.PROVIDER_UNAVAILABLE
}

private fun GeoPoint.isValid(): Boolean =
    latitude.isFinite() && longitude.isFinite() && latitude in -90.0..90.0 && longitude in -180.0..180.0

internal fun JSONObject.toRouteSummary(): RouteSummary? {
    return try {
        val feature = getJSONArray("features").getJSONObject(0)
        val summary = feature.getJSONObject("properties").getJSONObject("summary")
        val line = feature.getJSONObject("geometry").getJSONArray("coordinates")
        val points = line.toCoordinatePoints() ?: return null
        val distance = summary.getDouble("distance")
        val duration = summary.getDouble("duration")
        if (!distance.isFinite() || !duration.isFinite() || distance < 0 || duration < 0 || points.size < 2) return null
        RouteSummary(distance, duration, points)
    } catch (_: Exception) {
        null
    }
}

private fun JSONObject.toGeocodedPlaces(): List<GeocodedPlace>? = try {
    val features = getJSONArray("features")
    val places = mutableListOf<GeocodedPlace>()
    for (index in 0 until features.length().coerceAtMost(10)) {
        val feature = features.getJSONObject(index)
        val coordinates = feature.getJSONObject("geometry").getJSONArray("coordinates")
        val point = coordinates.getCoordinatePoint() ?: continue
        val properties = feature.optJSONObject("properties") ?: JSONObject()
        val label = properties.optString("label").ifBlank { properties.optString("name") }.ifBlank { "Unnamed place" }
        places.add(GeocodedPlace(label.take(200), point))
    }
    places
} catch (_: Exception) {
    null
}

internal fun JSONArray.toCoordinatePoints(): List<GeoPoint>? {
    return try {
        if (length() !in 2..10_000) return null
        val points = mutableListOf<GeoPoint>()
        for (index in 0 until length()) {
            val point = getJSONArray(index).getCoordinatePoint() ?: return null
            points.add(point)
        }
        points
    } catch (_: Exception) {
        null
    }
}

internal fun JSONArray.getCoordinatePoint(): GeoPoint? {
    return try {
        if (length() < 2) return null
        val longitude = getDouble(0)
        val latitude = getDouble(1)
        if (!longitude.isFinite() || !latitude.isFinite() || longitude !in -180.0..180.0 || latitude !in -90.0..90.0) {
            return null
        }
        GeoPoint(latitude, longitude)
    } catch (_: Exception) {
        return null
    }
}
