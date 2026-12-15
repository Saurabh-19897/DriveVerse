package com.driveverse.app.core.domain.vehicle

import java.math.BigDecimal
import kotlinx.coroutines.flow.Flow

enum class M2Error { SIGN_IN, UNAVAILABLE, INVALID, DUPLICATE, LINKED, STORAGE, INVALID_DOCUMENT, MISSING_FILE }
sealed interface M2Result<out T> {
    data class Ok<T>(val value: T) : M2Result<T>
    data class Failed(val error: M2Error) : M2Result<Nothing>
}
data class VehicleM2Data(
    val vehicle: VehicleProfile,
    val documents: List<VehicleDocument>,
    val fuel: List<FuelLog>,
    val readings: List<OdometerReading>,
) {
    val intervals get() = MileageCalculator.intervals(fuel)
}

/** Owner identity is always obtained from the active session. */
interface VehicleM2Repository {
    fun observe(vehicleId: String): Flow<VehicleM2Data?>
    suspend fun importDocument(vehicleId: String, source: String, category: DocumentCategory): M2Result<Unit>
    suspend fun deleteDocument(vehicleId: String, documentId: String): M2Result<Unit>
    suspend fun saveFuel(vehicleId: String, id: String?, draft: FuelDraft): M2Result<Unit>
    suspend fun deleteFuel(vehicleId: String, id: String): M2Result<Unit>
    suspend fun saveReading(vehicleId: String, id: String?, time: Long, km: BigDecimal): M2Result<Unit>
    suspend fun deleteReading(vehicleId: String, id: String): M2Result<Unit>
}
