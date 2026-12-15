package com.driveverse.app.core.data.vehicle

import androidx.room.withTransaction
import com.driveverse.app.core.database.DriveVerseDatabase
import com.driveverse.app.core.domain.auth.AuthRepository
import com.driveverse.app.core.domain.vehicle.*
import java.math.BigDecimal
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart

/** Reads one consistent owner-scoped snapshot after any relevant Room invalidation. */
@Singleton
class RoomVehicleHistoryRepository @Inject constructor(
    private val auth: AuthRepository,
    private val db: DriveVerseDatabase,
) : VehicleHistoryRepository {
    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observe(vehicleId: String) = auth.authState.flatMapLatest { user ->
        if (user == null || vehicleId.isBlank()) flowOf(VehicleHistoryAccess.Unavailable)
        else db.invalidationTracker.createFlow(
            "vehicles", "vehicle_deletion_jobs", "odometer_readings", "vehicle_documents",
            "fuel_logs", "service_records", "maintenance_expenses", "vehicle_reminders",
        ).map {
            val uid = user.uid
            val source = db.withTransaction {
                val vehicle = db.vehicleDao().getVehicle(uid, vehicleId) ?: return@withTransaction null
                val readings = db.vehicleDao().odometerReadings(uid, vehicleId)
                val byId = readings.associateBy { it.readingId }
                val fuel = db.vehicleM2Dao().fuel(uid, vehicleId)
                val linked = fuel.mapNotNull { it.readingId }.toSet()
                val maintenance = db.vehicleMaintenanceDao()
                VehicleHistorySource(
                    vehicle.toDomain(readings.lastOrNull()?.let { BigDecimal.valueOf(it.readingTenthsKm, 1) }),
                    vehicle.createdAtMs, vehicle.updatedAtMs,
                    db.vehicleM2Dao().documents(uid, vehicleId).map {
                        HistoryDocument(VehicleDocument(it.documentId, DocumentCategory.valueOf(it.category),
                            it.displayName, it.mimeType, it.sizeBytes, it.state != "READY"), it.createdAtMs)
                    },
                    fuel.map {
                        FuelLog(it.logId, it.refuelledAtMs, FuelType.valueOf(it.fuelType), FuelUnit.valueOf(it.unit),
                            BigDecimal.valueOf(it.quantityMilli, 3), it.costMinor, it.currency, it.fullTank,
                            byId[it.readingId]?.let { r -> BigDecimal.valueOf(r.readingTenthsKm, 1) }, it.station, it.notes)
                    },
                    readings.map {
                        OdometerReading(it.readingId, BigDecimal.valueOf(it.readingTenthsKm, 1), it.recordedAtMs, it.source, it.readingId in linked)
                    },
                    maintenance.services(uid, vehicleId).map {
                        ServiceRecord(it.id, ServiceDraft(LocalDate.parse(it.date), ServiceCategory.valueOf(it.category),
                            it.description, it.centre, byId[it.readingId]?.let { r -> BigDecimal.valueOf(r.readingTenthsKm, 1) },
                            null, it.nextDate?.let(LocalDate::parse), it.nextTenthsKm?.let { km -> BigDecimal.valueOf(km, 1) }, it.notes))
                    },
                    maintenance.expenses(uid, vehicleId).map {
                        val digits = requireNotNull(VehicleM2Rules.currency(it.currency)).defaultFractionDigits
                        MaintenanceExpense(it.id, ExpenseDraft(LocalDate.parse(it.date), MaintenanceCategory.valueOf(it.category),
                            it.description, MoneyInput(BigDecimal.valueOf(it.minor, digits), it.currency), it.serviceId, it.notes), it.minor)
                    },
                    maintenance.reminders(uid, vehicleId).map {
                        MaintenanceReminder(it.id, ReminderKind.valueOf(it.kind),
                            if (it.kind == "SERVICE") ServiceCategory.valueOf(it.key) else null,
                            it.date?.let(LocalDate::parse), it.tenthsKm?.let { km -> BigDecimal.valueOf(km, 1) },
                            ReminderStatus.valueOf(it.status), it.revision)
                    },
                )
            }
            if (source == null || auth.currentUser()?.uid != uid) VehicleHistoryAccess.Unavailable
            else VehicleHistoryAccess.Available(source)
        }.onStart { emit(VehicleHistoryAccess.Loading) }
            .catch { if (it is CancellationException) throw it else emit(VehicleHistoryAccess.Error) }
    }
}
