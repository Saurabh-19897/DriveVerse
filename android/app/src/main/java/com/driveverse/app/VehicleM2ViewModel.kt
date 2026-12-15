package com.driveverse.app

import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.driveverse.app.core.data.vehicle.VehicleDocumentViewer
import com.driveverse.app.core.domain.vehicle.*
import dagger.hilt.android.lifecycle.HiltViewModel
import java.math.BigDecimal
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.sync.Mutex

@HiltViewModel
class VehicleM2ViewModel @Inject constructor(
    private val repository: VehicleM2Repository,
    private val viewer: VehicleDocumentViewer,
) : ViewModel() {
    private val vehicleId = MutableStateFlow<String?>(null)
    private val operation = Mutex()
    private val mutableBusy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = mutableBusy

    @OptIn(ExperimentalCoroutinesApi::class)
    val data = vehicleId.flatMapLatest { id -> if (id == null) flowOf(null) else repository.observe(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(0, 0), null)

    fun open(id: String) { vehicleId.value = id }
    fun close(id: String) { if (vehicleId.value == id) vehicleId.value = null }

    private suspend fun runOperation(block: suspend () -> M2Result<Unit>): M2Result<Unit> {
        if (!operation.tryLock()) return M2Result.Failed(M2Error.DUPLICATE)
        mutableBusy.value = true
        return try { block() } finally { mutableBusy.value = false; operation.unlock() }
    }

    suspend fun importDocument(id: String, uri: String, category: DocumentCategory) =
        runOperation { repository.importDocument(id, uri, category) }
    suspend fun deleteDocument(id: String, doc: String) = runOperation { repository.deleteDocument(id, doc) }
    suspend fun render(id: String, doc: String, page: Int): M2Result<Pair<Bitmap, Int>> = viewer.render(id, doc, page)
    suspend fun saveFuel(id: String, log: String?, draft: FuelDraft) = runOperation { repository.saveFuel(id, log, draft) }
    suspend fun deleteFuel(id: String, log: String) = runOperation { repository.deleteFuel(id, log) }
    suspend fun saveReading(id: String, reading: String?, time: Long, km: BigDecimal) =
        runOperation { repository.saveReading(id, reading, time, km) }
    suspend fun deleteReading(id: String, reading: String) = runOperation { repository.deleteReading(id, reading) }
}
