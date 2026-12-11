package com.driveverse.app.core.data.routing

import com.driveverse.app.core.domain.auth.AuthRepository
import com.driveverse.app.core.domain.auth.AuthResult
import com.driveverse.app.core.domain.routing.CloudFailureReason
import com.driveverse.app.core.domain.routing.CloudResult
import com.driveverse.app.core.domain.routing.GeoPoint
import com.driveverse.app.core.domain.routing.NearbyPlace
import com.driveverse.app.core.domain.routing.PlaceRepository
import com.driveverse.app.core.integration.supabase.EdgeFunctionClient
import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class EdgeFunctionPlaceRepository @Inject constructor(
    private val authRepository: AuthRepository,
    private val edgeFunctionClient: EdgeFunctionClient,
) : PlaceRepository {
    override suspend fun searchNearby(
        point: GeoPoint,
        categories: List<String>,
        radiusMeters: Int,
    ): CloudResult<List<NearbyPlace>> {
        val allowedCategories = setOf("fuel", "ev_charging", "restaurant", "restroom", "hotel", "hospital", "mechanic")
        if (!point.isValid() || radiusMeters !in 100..2_000 || categories.isEmpty() ||
            categories.size > allowedCategories.size || categories.distinct().size != categories.size ||
            categories.any { it !in allowedCategories }
        ) return CloudResult.Failure(CloudFailureReason.INVALID_REQUEST)

        val token = when (val result = authRepository.idToken()) {
            is AuthResult.Success -> result.value
            is AuthResult.Failure -> return CloudResult.Failure(CloudFailureReason.AUTHENTICATION_REQUIRED)
        }
        val payload = JSONObject()
            .put("operation", "places")
            .put("coordinate", JSONArray().put(point.longitude).put(point.latitude))
            .put("categories", JSONArray(categories))
            .put("radiusMeters", radiusMeters)
        return try {
            val response = edgeFunctionClient.postJson("route-provider", token, payload)
            if (!response.isSuccessful) return CloudResult.Failure(mapHttpStatus(response.status))
            val result = response.jsonOrNull()?.toNearbyPlaces()
                ?: return CloudResult.Failure(CloudFailureReason.INVALID_PROVIDER_RESPONSE)
            CloudResult.Success(result)
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            CloudResult.Failure(CloudFailureReason.PROVIDER_UNAVAILABLE)
        }
    }
}

private fun GeoPoint.isValid(): Boolean =
    latitude.isFinite() && longitude.isFinite() && latitude in -90.0..90.0 && longitude in -180.0..180.0

private fun mapHttpStatus(status: Int): CloudFailureReason = when (status) {
    400 -> CloudFailureReason.INVALID_REQUEST
    401 -> CloudFailureReason.AUTHENTICATION_REQUIRED
    429 -> CloudFailureReason.RATE_LIMITED
    503 -> CloudFailureReason.CONFIGURATION_MISSING
    else -> CloudFailureReason.PROVIDER_UNAVAILABLE
}

internal fun JSONObject.toNearbyPlaces(): List<NearbyPlace>? {
    return try {
        val features = getJSONArray("features")
        val places = mutableListOf<NearbyPlace>()
        for (index in 0 until features.length().coerceAtMost(100)) {
            val feature = features.getJSONObject(index)
            val geometry = feature.optJSONObject("geometry") ?: continue
            val coordinates = geometry.optJSONArray("coordinates") ?: continue
            val point = coordinates.toGeoPoint() ?: continue
            val properties = feature.optJSONObject("properties") ?: JSONObject()
            val tags = properties.optJSONObject("osm_tags")
            val name = tags?.optString("name").orEmpty().ifBlank { "Unnamed place" }
            val categoryIds = properties.optJSONObject("category_ids")
            val category = categoryIds?.keys()?.asSequence()?.mapNotNull { key ->
                categoryIds.optJSONObject(key)?.optString("category_name")?.trim()?.takeIf(String::isNotEmpty)
            }?.firstOrNull()
            places.add(NearbyPlace(name.take(200), category?.take(80), point))
        }
        places
    } catch (_: Exception) {
        null
    }
}

private fun JSONArray.toGeoPoint(): GeoPoint? {
    return try {
        if (length() < 2) return null
        val longitude = getDouble(0)
        val latitude = getDouble(1)
        if (!longitude.isFinite() || !latitude.isFinite() || longitude !in -180.0..180.0 || latitude !in -90.0..90.0) {
            return null
        }
        GeoPoint(latitude, longitude)
    } catch (_: Exception) {
        null
    }
}
