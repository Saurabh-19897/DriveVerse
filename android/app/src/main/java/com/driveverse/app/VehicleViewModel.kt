package com.driveverse.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.driveverse.app.core.domain.vehicle.VehicleDraft
import com.driveverse.app.core.domain.vehicle.VehicleFailureCode
import com.driveverse.app.core.domain.vehicle.VehicleInputValidator
import com.driveverse.app.core.domain.vehicle.VehicleProfile
import com.driveverse.app.core.domain.vehicle.VehicleRepository
import com.driveverse.app.core.domain.vehicle.VehicleResult
import com.driveverse.app.core.domain.vehicle.VehicleValidationResult
import com.driveverse.app.core.domain.vehicle.VehicleGarageState
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class VehicleUiState(
    val loading: Boolean = true,
    val signedIn: Boolean = false,
    val vehicles: List<VehicleProfile> = emptyList(),
    val selectedVehicle: VehicleProfile? = null,
    val busy: Boolean = false,
    val errorMessage: String? = null,
    val fieldErrors: Map<String, String> = emptyMap(),
)

@HiltViewModel
class VehicleViewModel @Inject constructor(
    private val repository: VehicleRepository,
) : ViewModel() {
    private val mutableState = MutableStateFlow(VehicleUiState())
    val state: StateFlow<VehicleUiState> = mutableState.asStateFlow()
    private var selectedVehicleId: String? = null
    private var garageJob: Job? = null

    init {
        reload()
    }

    fun reload() {
        garageJob?.cancel()
        mutableState.update { it.copy(loading = true, errorMessage = null) }
        garageJob = viewModelScope.launch {
            repository.garage
                .catch { mutableState.value = VehicleUiState(loading = false, signedIn = false, errorMessage = "Vehicles could not be loaded. Try again.") }
                .collect { garage ->
                    if (garage == VehicleGarageState.SignedOut || garage == VehicleGarageState.Loading) selectedVehicleId = null
                    mutableState.update { previous ->
                        when (garage) {
                            VehicleGarageState.Loading -> VehicleUiState(loading = true)
                            VehicleGarageState.SignedOut -> VehicleUiState(loading = false, signedIn = false)
                            VehicleGarageState.StorageError -> VehicleUiState(loading = false, signedIn = previous.signedIn, errorMessage = "Vehicles could not be loaded. Try again.")
                            is VehicleGarageState.SignedIn -> previous.copy(
                                loading = false,
                                signedIn = true,
                                vehicles = garage.vehicles,
                                selectedVehicle = selectedVehicleId?.let { id -> garage.vehicles.firstOrNull { it.vehicleId == id } },
                                errorMessage = null,
                            )
                        }
                    }
                }
        }
    }

    fun selectVehicle(vehicleId: String?) {
        selectedVehicleId = vehicleId
        mutableState.update { state ->
            state.copy(selectedVehicle = vehicleId?.let { id -> state.vehicles.firstOrNull { it.vehicleId == id } })
        }
    }

    fun clearError() {
        mutableState.update { it.copy(errorMessage = null, fieldErrors = emptyMap()) }
    }

    suspend fun createVehicle(draft: VehicleDraft): VehicleResult<VehicleProfile> {
        val validation = VehicleInputValidator.validate(draft)
        if (validation is VehicleValidationResult.Invalid) {
            mutableState.update { it.copy(fieldErrors = validation.fieldErrors, errorMessage = null) }
            return VehicleResult.Failure(VehicleFailureCode.INVALID_INPUT)
        }
        val normalized = (validation as VehicleValidationResult.Valid).draft
        mutableState.update { it.copy(busy = true, fieldErrors = emptyMap(), errorMessage = null) }
        return complete(repository.createVehicle(normalized)) { it.copy(busy = false) }
    }

    suspend fun updateVehicle(vehicleId: String, draft: VehicleDraft): VehicleResult<Unit> {
        val withoutOdometer = draft.copy(initialOdometerKm = null)
        val validation = VehicleInputValidator.validate(withoutOdometer)
        if (validation is VehicleValidationResult.Invalid) {
            mutableState.update { it.copy(fieldErrors = validation.fieldErrors, errorMessage = null) }
            return VehicleResult.Failure(VehicleFailureCode.INVALID_INPUT)
        }
        val normalized = (validation as VehicleValidationResult.Valid).draft
        mutableState.update { it.copy(busy = true, fieldErrors = emptyMap(), errorMessage = null) }
        return complete(repository.updateVehicle(vehicleId, normalized)) { it.copy(busy = false) }
    }

    suspend fun deleteVehicle(vehicleId: String): VehicleResult<Unit> {
        mutableState.update { it.copy(busy = true, errorMessage = null) }
        val result = repository.deleteVehicle(vehicleId)
        if (result is VehicleResult.Success) selectVehicle(null)
        if (result is VehicleResult.Failure && result.code == VehicleFailureCode.STORAGE_FAILURE) reload()
        return complete(result) { it.copy(busy = false) }
    }

    private fun <T> complete(result: VehicleResult<T>, update: (VehicleUiState) -> VehicleUiState): VehicleResult<T> {
        when (result) {
            is VehicleResult.Success -> mutableState.update(update)
            is VehicleResult.Failure -> mutableState.update {
                update(it).copy(errorMessage = when (result.code) {
                    VehicleFailureCode.NOT_AUTHENTICATED -> "Sign in to access your vehicles."
                    VehicleFailureCode.INVALID_INPUT -> "Check the highlighted fields."
                    VehicleFailureCode.NOT_FOUND -> "This vehicle is no longer available."
                    VehicleFailureCode.STORAGE_FAILURE -> "Your change could not be saved. Try again."
                })
            }
        }
        return result
    }
}
