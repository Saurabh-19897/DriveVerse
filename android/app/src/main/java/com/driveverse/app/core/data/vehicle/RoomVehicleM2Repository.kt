package com.driveverse.app.core.data.vehicle

import android.graphics.Bitmap
import android.net.Uri
import androidx.room.withTransaction
import com.driveverse.app.core.database.*
import com.driveverse.app.core.domain.auth.AuthRepository
import com.driveverse.app.core.domain.vehicle.*
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.withContext

interface VehicleDocumentViewer {
    suspend fun render(vehicleId: String, documentId: String, page: Int): M2Result<Pair<Bitmap, Int>>
}

@Singleton
class RoomVehicleM2Repository @Inject constructor(
    private val auth: AuthRepository,
    private val database: DriveVerseDatabase,
    private val vehicles: VehicleRepository,
    private val files: VehicleDocumentFiles,
) : VehicleM2Repository, VehicleDocumentViewer {
    private val dao get() = database.vehicleM2Dao()
    private val vehicleDao get() = database.vehicleDao()

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observe(vehicleId: String): Flow<VehicleM2Data?> = auth.authState.flatMapLatest { user ->
        if (user == null || vehicleId.isBlank()) flowOf(null)
        else flow {
            emit(null)
            withContext(Dispatchers.IO) {
                files.locked {
                    if (owns(user.uid)) reconcile(user.uid)
                }
            }
            emitAll(combine(
                vehicles.observeVehicle(vehicleId), dao.observeDocuments(user.uid, vehicleId),
                dao.observeFuel(user.uid, vehicleId), vehicleDao.observeReadings(user.uid, vehicleId),
            ) { vehicle, docs, fuel, readings ->
                if (vehicle == null || !owns(user.uid)) null else {
                    val linked = fuel.mapNotNull { it.readingId }.toSet()
                    val byId = readings.associateBy { it.readingId }
                    VehicleM2Data(vehicle, docs.map {
                        VehicleDocument(it.documentId, DocumentCategory.valueOf(it.category), it.displayName, it.mimeType, it.sizeBytes, it.state == "DELETING")
                    }, fuel.map { it.toDomain(byId[it.readingId]) }, readings.map {
                        OdometerReading(it.readingId, BigDecimal.valueOf(it.readingTenthsKm, 1), it.recordedAtMs, it.source, it.readingId in linked)
                    })
                }
            })
        }.catch { error -> if (error is CancellationException) throw error else emit(null) }
    }

    override suspend fun importDocument(vehicleId: String, source: String, category: DocumentCategory): M2Result<Unit> =
        guarded(vehicleId) { uid ->
            files.locked {
                requireOwnerVehicle(uid, vehicleId)
                reconcile(uid)
                val id = UUID.randomUUID().toString()
                val imported = files.import(uid, vehicleId, id, Uri.parse(source))
                try {
                    requireOwnerVehicle(uid, vehicleId)
                    dao.insertDocument(VehicleDocumentEntity(id, uid, vehicleId, category.name, imported.name, imported.mime, imported.size, "READY", System.currentTimeMillis()))
                } catch (error: Exception) {
                    files.delete(uid, vehicleId, id)
                    throw error
                }
            }
        }

    override suspend fun deleteDocument(vehicleId: String, documentId: String): M2Result<Unit> =
        guarded(vehicleId) { uid ->
            files.locked {
                requireOwnerVehicle(uid, vehicleId)
                dao.document(uid, vehicleId, documentId) ?: fail(M2Error.UNAVAILABLE)
                dao.documentState(uid, vehicleId, documentId, "DELETING")
                files.delete(uid, vehicleId, documentId)
                dao.deleteDocument(uid, vehicleId, documentId)
                Unit
            }
        }

    override suspend fun render(vehicleId: String, documentId: String, page: Int): M2Result<Pair<Bitmap, Int>> =
        guarded(vehicleId) { uid ->
            files.locked {
                requireOwnerVehicle(uid, vehicleId)
                val doc = dao.document(uid, vehicleId, documentId)?.takeIf { it.state == "READY" } ?: fail(M2Error.UNAVAILABLE)
                val rendered = files.render(uid, vehicleId, documentId, doc.mimeType, page) ?: fail(M2Error.MISSING_FILE)
                if (!owns(uid)) { rendered.first.recycle(); fail(M2Error.SIGN_IN) }
                rendered
            }
        }

    override suspend fun saveFuel(vehicleId: String, id: String?, draft: FuelDraft): M2Result<Unit> =
        guarded(vehicleId) { uid ->
            database.withTransaction {
                val vehicle = requireOwnerVehicle(uid, vehicleId)
                val type = VehicleType.valueOf(vehicle.vehicleType)
                val configured = vehicle.fuelType?.let(FuelType::valueOf)
                val old = id?.let { dao.fuelLog(uid, vehicleId, it) ?: fail(M2Error.UNAVAILABLE) }
                val historicalType = old?.fuelType?.let(FuelType::valueOf)?.takeIf { it == draft.type }
                if (!VehicleM2Rules.validFuel(draft, type, historicalType ?: configured, System.currentTimeMillis()) ||
                    configured == FuelType.ELECTRIC) fail(M2Error.INVALID)
                if (dao.fuel(uid, vehicleId).any { it.logId != id && it.refuelledAtMs == draft.time }) fail(M2Error.DUPLICATE)
                val oldReading = old?.readingId?.let { rid ->
                    vehicleDao.odometerReadings(uid, vehicleId).firstOrNull { it.readingId == rid }
                }
                val reuse = oldReading?.takeIf {
                    it.recordedAtMs == draft.time && draft.odometer?.let(VehicleM2Rules::reading) == it.readingTenthsKm
                }?.readingId
                old?.readingId?.takeIf { it != reuse }?.let { rid ->
                    val reading = vehicleDao.odometerReadings(uid, vehicleId).firstOrNull { it.readingId == rid }
                    if (reading?.source == "FUEL") {
                        if (dao.unlinkFuelReading(uid, vehicleId, requireNotNull(id)) != 1) fail(M2Error.UNAVAILABLE)
                        CanonicalReadingStore(database).release(uid, vehicleId, rid)
                    }
                }
                val readingId = reuse ?: draft.odometer?.let { resolveReading(uid, vehicleId, draft.time, requireNotNull(VehicleM2Rules.reading(it)), "FUEL") }
                val currency = requireNotNull(VehicleM2Rules.currency(draft.currency))
                val quantity = requireNotNull(VehicleM2Rules.scaled(draft.quantity, 3))
                val cost = requireNotNull(VehicleM2Rules.scaled(draft.cost, currency.defaultFractionDigits))
                val station = draft.station?.trim()?.takeIf(String::isNotEmpty)
                val notes = draft.notes?.trim()?.takeIf(String::isNotEmpty)
                if (id == null) {
                    dao.insertFuel(FuelLogEntity(UUID.randomUUID().toString(), uid, vehicleId, draft.time, draft.type.name,
                        draft.unit.name, quantity, cost, draft.currency, draft.full, readingId, station, notes))
                } else if (dao.updateFuel(uid, vehicleId, id, draft.time, draft.type.name, draft.unit.name, quantity,
                        cost, draft.currency, draft.full, readingId, station, notes) != 1) fail(M2Error.UNAVAILABLE)
                Unit
            }
        }

    override suspend fun deleteFuel(vehicleId: String, id: String): M2Result<Unit> = guarded(vehicleId) { uid ->
        database.withTransaction {
            requireOwnerVehicle(uid, vehicleId)
            val old = dao.fuelLog(uid, vehicleId, id) ?: fail(M2Error.UNAVAILABLE)
            dao.deleteFuel(uid, vehicleId, id)
            CanonicalReadingStore(database).release(uid, vehicleId, old.readingId)
            Unit
        }
    }

    override suspend fun saveReading(vehicleId: String, id: String?, time: Long, km: BigDecimal): M2Result<Unit> =
        guarded(vehicleId) { uid ->
            database.withTransaction {
                requireOwnerVehicle(uid, vehicleId)
                val value = VehicleM2Rules.reading(km) ?: fail(M2Error.INVALID)
                if (time !in 1..System.currentTimeMillis()) fail(M2Error.INVALID)
                val all = vehicleDao.odometerReadings(uid, vehicleId)
                val existing = id?.let { key -> all.firstOrNull { it.readingId == key } ?: fail(M2Error.UNAVAILABLE) }
                if (existing != null && (existing.source == "FUEL" || existing.source == "SERVICE" ||
                        dao.fuel(uid, vehicleId).any { it.readingId == id } ||
                        database.vehicleMaintenanceDao().services(uid, vehicleId).any { it.readingId == id }))
                    fail(M2Error.LINKED)
                if (id == null) {
                    resolveReading(uid, vehicleId, time, value, "STANDALONE")
                } else {
                    if (!VehicleM2Rules.fitsHistory(time, value, all.filter { it.readingId != id }.map { it.recordedAtMs to it.readingTenthsKm }))
                        fail(M2Error.INVALID)
                    vehicleDao.updateReading(uid, vehicleId, id, value, time)
                }
                Unit
            }
        }

    override suspend fun deleteReading(vehicleId: String, id: String): M2Result<Unit> = guarded(vehicleId) { uid ->
        database.withTransaction {
            requireOwnerVehicle(uid, vehicleId)
            val reading = vehicleDao.odometerReadings(uid, vehicleId).firstOrNull { it.readingId == id } ?: fail(M2Error.UNAVAILABLE)
            if (reading.source != "STANDALONE" || dao.fuel(uid, vehicleId).any { it.readingId == id } ||
                database.vehicleMaintenanceDao().services(uid, vehicleId).any { it.readingId == id }) fail(M2Error.LINKED)
            vehicleDao.deleteReading(uid, vehicleId, id)
            Unit
        }
    }

    private suspend fun resolveReading(uid: String, vehicleId: String, time: Long, value: Long, source: String): String {
        val all = vehicleDao.odometerReadings(uid, vehicleId)
        val same = all.firstOrNull { it.recordedAtMs == time }
        if (same != null) {
            if (same.readingTenthsKm != value) fail(M2Error.DUPLICATE)
            if (source == "STANDALONE" && same.source == "FUEL") vehicleDao.setReadingSource(uid, vehicleId, same.readingId, source)
            return same.readingId
        }
        if (!VehicleM2Rules.fitsHistory(time, value, all.map { it.recordedAtMs to it.readingTenthsKm })) fail(M2Error.INVALID)
        val id = UUID.randomUUID().toString()
        vehicleDao.insertOdometerReading(OdometerReadingEntity(id, uid, vehicleId, value, time, source))
        return id
    }

    private suspend fun reconcile(uid: String) {
        for (doc in dao.ownerDocuments(uid).filter { it.state == "DELETING" }) {
            files.delete(uid, doc.vehicleId, doc.documentId)
            dao.deleteDocument(uid, doc.vehicleId, doc.documentId)
        }
        files.reconcile(uid, dao.ownerDocuments(uid).map { it.vehicleId to it.documentId }.toSet())
    }

    private fun FuelLogEntity.toDomain(reading: OdometerReadingEntity?): FuelLog = FuelLog(
        logId, refuelledAtMs, FuelType.valueOf(fuelType), FuelUnit.valueOf(unit),
        BigDecimal.valueOf(quantityMilli, 3), costMinor, currency, fullTank,
        reading?.let { BigDecimal.valueOf(it.readingTenthsKm, 1) }, station, notes,
    )

    private fun owns(uid: String) = auth.currentUser()?.uid == uid
    private suspend fun requireOwnerVehicle(uid: String, id: String): VehicleEntity {
        if (!owns(uid)) fail(M2Error.SIGN_IN)
        return vehicleDao.getVehicle(uid, id) ?: fail(M2Error.UNAVAILABLE)
    }
    private class Rejected(val code: M2Error) : RuntimeException()
    private fun fail(code: M2Error): Nothing = throw Rejected(code)
    private suspend fun <T> guarded(vehicleId: String, block: suspend (String) -> T): M2Result<T> =
        withContext(Dispatchers.IO) {
            val uid = auth.currentUser()?.uid?.takeIf { it.isNotBlank() } ?: return@withContext M2Result.Failed(M2Error.SIGN_IN)
            try {
                requireOwnerVehicle(uid, vehicleId)
                M2Result.Ok(block(uid))
            } catch (error: CancellationException) { throw error }
            catch (error: Rejected) { M2Result.Failed(error.code) }
            catch (_: VehicleDocumentFiles.InvalidDocument) { M2Result.Failed(M2Error.INVALID_DOCUMENT) }
            catch (_: Exception) { M2Result.Failed(M2Error.STORAGE) }
        }
}
