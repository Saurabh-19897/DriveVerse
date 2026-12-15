package com.driveverse.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.driveverse.app.core.domain.vehicle.*
import dagger.hilt.android.lifecycle.HiltViewModel
import java.math.BigDecimal
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.sync.Mutex

@HiltViewModel
class VehicleMaintenanceViewModel @Inject constructor(
    private val repository: VehicleMaintenanceRepository,
    private val reminders: com.driveverse.app.core.integration.notifications.VehicleReminderCoordinator,
    connectivity: com.driveverse.app.core.integration.connectivity.ConnectivityMonitor,
) : ViewModel() {
    fun refreshNotifications() = reminders.requestRefresh()
    private val vehicle = MutableStateFlow<String?>(null)
    private val lock = Mutex()
    private val mutableBusy = MutableStateFlow(false)
    val busy = mutableBusy
    private val mutableLoading = MutableStateFlow(true)
    val loading = mutableLoading
    val online = connectivity.online.stateIn(viewModelScope, SharingStarted.WhileSubscribed(0, 0), null)
    @OptIn(ExperimentalCoroutinesApi::class)
    val data = vehicle.flatMapLatest { if (it == null) flowOf(null) else repository.observe(it).onEach { mutableLoading.value = false } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(0, 0), null)
    fun open(id: String) { if (vehicle.value != id) { mutableLoading.value = true; vehicle.value = id } }
    fun close(id: String) { if (vehicle.value == id) { vehicle.value = null; mutableLoading.value = true } }
    private suspend fun run(block: suspend () -> M2Result<Unit>): M2Result<Unit> {
        if (!lock.tryLock()) return M2Result.Failed(M2Error.DUPLICATE)
        mutableBusy.value = true
        return try { block() } finally { mutableBusy.value = false; lock.unlock() }
    }
    suspend fun saveService(v: String, id: String?, request: String, draft: ServiceDraft) = run { repository.saveService(v, id, request, draft) }
    suspend fun deleteService(v: String, id: String) = run { repository.deleteService(v, id) }
    suspend fun saveExpense(v: String, id: String?, request: String, draft: ExpenseDraft) = run { repository.saveExpense(v, id, request, draft) }
    suspend fun deleteExpense(v: String, id: String) = run { repository.deleteExpense(v, id) }
    suspend fun modifyReminder(v: String, id: String, date: LocalDate?, km: BigDecimal?) = run { repository.modifyReminder(v, id, date, km) }
    suspend fun finishReminder(v: String, id: String, cancel: Boolean) = run { repository.finishReminder(v, id, cancel) }
}
