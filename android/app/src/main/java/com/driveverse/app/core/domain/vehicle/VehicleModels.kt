package com.driveverse.app.core.domain.vehicle

import java.math.BigDecimal
import java.time.LocalDate

enum class VehicleType { CAR, MOTORCYCLE }

enum class FuelType { PETROL, DIESEL, LPG, CNG, HYBRID, ELECTRIC, OTHER }

enum class TransmissionType { MANUAL, AUTOMATIC, CVT, DCT, OTHER }

data class VehicleDraft(
    val vehicleType: VehicleType?,
    val nickname: String,
    val manufacturer: String? = null,
    val model: String? = null,
    val variant: String? = null,
    val manufacturingYear: Int? = null,
    val registrationNumber: String? = null,
    val fuelType: FuelType? = null,
    val engineCapacityCc: Int? = null,
    val fuelCapacity: BigDecimal? = null,
    val initialOdometerKm: BigDecimal? = null,
    val purchaseDate: LocalDate? = null,
    val colour: String? = null,
    val transmissionType: TransmissionType? = null,
    val registrationDate: LocalDate? = null,
    val registrationExpiryDate: LocalDate? = null,
    val insuranceProvider: String? = null,
    val insurancePolicyNumber: String? = null,
    val insuranceStartDate: LocalDate? = null,
    val insuranceExpiryDate: LocalDate? = null,
    val pucNumber: String? = null,
    val pucIssueDate: LocalDate? = null,
    val pucExpiryDate: LocalDate? = null,
)

data class VehicleProfile(
    val vehicleId: String,
    val vehicleType: VehicleType,
    val nickname: String,
    val manufacturer: String?,
    val model: String?,
    val variant: String?,
    val manufacturingYear: Int?,
    val registrationNumber: String?,
    val fuelType: FuelType?,
    val engineCapacityCc: Int?,
    val fuelCapacity: BigDecimal?,
    val currentOdometerKm: BigDecimal?,
    val purchaseDate: LocalDate?,
    val colour: String?,
    val transmissionType: TransmissionType?,
    val registrationDate: LocalDate?,
    val registrationExpiryDate: LocalDate?,
    val insuranceProvider: String?,
    val insurancePolicyNumber: String?,
    val insuranceStartDate: LocalDate?,
    val insuranceExpiryDate: LocalDate?,
    val pucNumber: String? = null,
    val pucIssueDate: LocalDate? = null,
    val pucExpiryDate: LocalDate? = null,
)

sealed interface VehicleValidationResult {
    data class Valid(val draft: VehicleDraft) : VehicleValidationResult
    data class Invalid(val fieldErrors: Map<String, String>) : VehicleValidationResult
}

enum class VehicleFailureCode { NOT_AUTHENTICATED, INVALID_INPUT, NOT_FOUND, STORAGE_FAILURE }

sealed interface VehicleResult<out T> {
    data class Success<T>(val value: T) : VehicleResult<T>
    data class Failure(val code: VehicleFailureCode) : VehicleResult<Nothing>
}

sealed interface VehicleGarageState {
    data object Loading : VehicleGarageState
    data object SignedOut : VehicleGarageState
    data class SignedIn(val vehicles: List<VehicleProfile>) : VehicleGarageState
    data object StorageError : VehicleGarageState
}

interface VehicleRepository {
    /** Null identity is represented explicitly; a signed-out observer never sees cached vehicle rows. */
    val garage: kotlinx.coroutines.flow.Flow<VehicleGarageState>

    fun observeVehicle(vehicleId: String): kotlinx.coroutines.flow.Flow<VehicleProfile?>

    suspend fun createVehicle(draft: VehicleDraft): VehicleResult<VehicleProfile>
    suspend fun updateVehicle(vehicleId: String, draft: VehicleDraft): VehicleResult<Unit>
    suspend fun deleteVehicle(vehicleId: String): VehicleResult<Unit>
}
