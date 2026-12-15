package com.driveverse.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.driveverse.app.core.domain.vehicle.*
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*

data class VehicleHistoryState(
    val vehicleId: String,
    val access: VehicleHistoryAccess,
    val statistics: VehicleStatistics? = null,
    val period: HistoryPeriod = HistoryPeriod.AllTime,
)

@HiltViewModel
class VehicleHistoryViewModel @Inject constructor(private val repository: VehicleHistoryRepository) : ViewModel() {
    private val vehicle = MutableStateFlow<String?>(null)
    private val refresh = MutableStateFlow(0)
    private val selectedPeriod = MutableStateFlow<HistoryPeriod>(HistoryPeriod.AllTime)
    val period = selectedPeriod.asStateFlow()

    private val clock = flow {
        while (true) {
            val zone = ZoneId.systemDefault()
            emit(zone to LocalDate.now(zone))
            delay(60_000)
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val state = vehicle.flatMapLatest { id ->
        if (id == null) flowOf(null) else refresh.flatMapLatest {
            combine(repository.observe(id), selectedPeriod, clock) { access, period, (zone, today) ->
                val stats = (access as? VehicleHistoryAccess.Available)?.let {
                    VehicleHistoryCalculator.calculate(it.source, period, zone, today)
                }
                VehicleHistoryState(id, access, stats, period)
            }.onStart { emit(VehicleHistoryState(id, VehicleHistoryAccess.Loading)) }
        }
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(0, 0), null)

    fun open(id: String) {
        if (vehicle.value != id) {
            selectedPeriod.value = HistoryPeriod.AllTime
            vehicle.value = id
        }
    }
    fun close(id: String) { if (vehicle.value == id) vehicle.value = null }
    fun select(period: HistoryPeriod) { selectedPeriod.value = period }
    fun retry() { refresh.value += 1 }
}
