package com.driveverse.app.core.data.vehicle

import androidx.room.withTransaction
import com.driveverse.app.core.database.*
import com.driveverse.app.core.domain.auth.AuthRepository
import com.driveverse.app.core.domain.vehicle.*
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.withContext

@Singleton
class RoomVehicleMaintenanceRepository @Inject constructor(
    private val auth: AuthRepository,
    private val db: DriveVerseDatabase,
    private val vehicles: VehicleRepository,
) : VehicleMaintenanceRepository {
    private val dao get() = db.vehicleMaintenanceDao()
    private val readings get() = db.vehicleDao()
    private val schedules get() = MaintenanceScheduleStore(dao)

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observe(vehicleId: String): Flow<MaintenanceData?> = auth.authState.flatMapLatest { user ->
        if (user == null || vehicleId.isBlank()) flowOf(null) else combine(
            vehicles.observeVehicle(vehicleId), dao.observeServices(user.uid, vehicleId), dao.observeExpenses(user.uid, vehicleId),
            dao.observeReminders(user.uid, vehicleId), readings.observeReadings(user.uid, vehicleId),
        ) { vehicle, services, expenses, reminders, history ->
            if (vehicle == null || auth.currentUser()?.uid != user.uid) null else {
                val byId = history.associateBy { it.readingId }
                MaintenanceData(vehicle, services.map { row ->
                    ServiceRecord(row.id, ServiceDraft(LocalDate.parse(row.date), ServiceCategory.valueOf(row.category), row.description,
                        row.centre, byId[row.readingId]?.let { BigDecimal.valueOf(it.readingTenthsKm, 1) },
                        expenses.firstOrNull { it.serviceId == row.id }?.money(), row.nextDate?.let(LocalDate::parse),
                        row.nextTenthsKm?.let { BigDecimal.valueOf(it, 1) }, row.notes))
                }, expenses.map { it.domain() }, reminders.map { it.domain() }, history.lastOrNull()?.let { BigDecimal.valueOf(it.readingTenthsKm, 1) })
            }
        }.catch { if (it is CancellationException) throw it else emit(null) }
    }

    override suspend fun saveService(vehicleId: String, id: String?, requestId: String, draft: ServiceDraft): M2Result<Unit> =
        change(vehicleId) { uid, vehicle ->
            val fuel = vehicle.fuelType?.let(FuelType::valueOf)
            if (!MaintenanceRules.validService(draft, fuel, LocalDate.now())) reject(M2Error.INVALID)
            val all = dao.services(uid, vehicleId)
            val old = id?.let { key -> all.firstOrNull { it.id == key } ?: reject(M2Error.UNAVAILABLE) }
            val key = id ?: validRequestId(requestId)
            if (id == null && all.any { it.id == key }) return@change
            val row = ServiceRecordEntity(key, uid, vehicleId, draft.date.toString(), draft.category.name,
                clean(draft.description), clean(draft.centre), null, draft.nextDate?.toString(),
                draft.nextOdometer?.let { VehicleM2Rules.reading(it) }, clean(draft.notes), old?.createdAtMs ?: System.currentTimeMillis())
            val oldReading = old?.readingId?.let { rid -> readings.odometerReadings(uid, vehicleId).firstOrNull { it.readingId == rid } }
            val same = oldReading?.takeIf { old.date == row.date && draft.odometer?.let(VehicleM2Rules::reading) == it.readingTenthsKm }
            if (oldReading != null && old?.date == row.date && draft.odometer != null && same == null &&
                (db.vehicleM2Dao().fuel(uid, vehicleId).any { it.readingId == oldReading.readingId } ||
                    all.any { it.id != key && it.readingId == oldReading.readingId })) reject(M2Error.LINKED)
            if (old != null) {
                dao.updateService(row.copy(readingId = same?.readingId))
                if (same == null) CanonicalReadingStore(db).release(uid, vehicleId, old.readingId)
            }
            val readingId = same?.readingId ?: draft.odometer?.let {
                resolveServiceReading(uid, vehicleId, draft.date, requireNotNull(VehicleM2Rules.reading(it)))
            }
            val history = readings.odometerReadings(uid, vehicleId)
            val baseline = draft.odometer?.let { VehicleM2Rules.reading(it) }
                ?: history.lastOrNull { reading -> localDate(reading.recordedAtMs) <= draft.date }?.readingTenthsKm
            if (row.nextTenthsKm != null && baseline != null && row.nextTenthsKm <= baseline) reject(M2Error.INVALID)
            if (old == null) dao.insertService(row.copy(readingId = readingId)) else dao.updateService(row.copy(readingId = readingId))
            val expense = dao.expenses(uid, vehicleId).firstOrNull { it.serviceId == key }
            val cost = draft.cost
            if (cost == null && expense != null) dao.deleteExpense(uid, vehicleId, expense.id)
            else if (cost != null) {
                val minor = requireNotNull(MaintenanceRules.minor(cost))
                if (expense != null) dao.updateExpense(expense.copy(minor = minor, currency = cost.currency))
                else dao.insertExpense(MaintenanceExpenseEntity("linked:$key", uid, vehicleId, row.date, expenseCategory(draft.category).name,
                    row.description ?: draft.category.title, minor, cost.currency, key, null))
            }
            val after = dao.services(uid, vehicleId)
            val categories = setOfNotNull(old?.category, row.category)
            for (category in categories) {
                val beforeLatest = all.firstOrNull { it.category == category }
                val afterLatest = after.firstOrNull { it.category == category }
                val changed = beforeLatest?.id != afterLatest?.id || (afterLatest?.id == key &&
                    (old?.nextDate != row.nextDate || old?.nextTenthsKm != row.nextTenthsKm || old?.date != row.date || old.category != row.category))
                schedules.service(uid, vehicleId, category, afterLatest, changed)
            }
        }

    override suspend fun deleteService(vehicleId: String, id: String): M2Result<Unit> = change(vehicleId) { uid, _ ->
        val all = dao.services(uid, vehicleId)
        val old = all.firstOrNull { it.id == id } ?: reject(M2Error.UNAVAILABLE)
        val schedule = dao.reminders(uid, vehicleId).firstOrNull { it.kind == "SERVICE" && it.key == old.category }
        dao.expenses(uid, vehicleId).filter { it.serviceId == id }.forEach { dao.updateExpense(it.copy(serviceId = null)) }
        dao.reminders(uid, vehicleId).filter { it.sourceServiceId == id }.forEach {
            schedules.change(it, it.date, it.tenthsKm, it.status, null)
        }
        dao.deleteService(uid, vehicleId, id)
        CanonicalReadingStore(db).release(uid, vehicleId, old.readingId)
        val latest = dao.services(uid, vehicleId).firstOrNull { it.category == old.category }
        schedules.service(uid, vehicleId, old.category, latest,
            all.firstOrNull { it.category == old.category }?.id == id && schedule?.sourceServiceId == id)
    }

    override suspend fun saveExpense(vehicleId: String, id: String?, requestId: String, draft: ExpenseDraft): M2Result<Unit> =
        change(vehicleId) { uid, _ ->
            if (!MaintenanceRules.validExpense(draft, LocalDate.now())) reject(M2Error.INVALID)
            val all = dao.expenses(uid, vehicleId)
            val old = id?.let { key -> all.firstOrNull { it.id == key } ?: reject(M2Error.UNAVAILABLE) }
            val key = id ?: validRequestId(requestId)
            if (id == null && all.any { it.id == key }) return@change
            if (draft.serviceId != null) {
                if (dao.services(uid, vehicleId).none { it.id == draft.serviceId }) reject(M2Error.UNAVAILABLE)
                if (all.any { it.serviceId == draft.serviceId && it.id != key }) reject(M2Error.DUPLICATE)
            }
            val row = MaintenanceExpenseEntity(key, uid, vehicleId, draft.date.toString(), draft.category.name, draft.description.trim(),
                requireNotNull(MaintenanceRules.minor(draft.money)), draft.money.currency, draft.serviceId, clean(draft.notes))
            if (old == null) dao.insertExpense(row) else dao.updateExpense(row)
        }

    override suspend fun deleteExpense(vehicleId: String, id: String): M2Result<Unit> = change(vehicleId) { uid, _ ->
        if (dao.deleteExpense(uid, vehicleId, id) != 1) reject(M2Error.UNAVAILABLE)
    }

    override suspend fun modifyReminder(vehicleId: String, id: String, date: LocalDate?, odometer: BigDecimal?): M2Result<Unit> =
        change(vehicleId) { uid, _ ->
            val old = dao.reminders(uid, vehicleId).firstOrNull { it.id == id && it.kind == "SERVICE" } ?: reject(M2Error.UNAVAILABLE)
            val km = odometer?.let { VehicleM2Rules.reading(it) ?: reject(M2Error.INVALID) }
            if (date == null && km == null || date != null && date.year !in 1..9999 || km != null && km <= 0) reject(M2Error.INVALID)
            if (old.date != date?.toString() || old.tenthsKm != km || old.status != "ACTIVE")
                schedules.change(old, date?.toString(), km, "ACTIVE", null)
        }

    override suspend fun finishReminder(vehicleId: String, id: String, cancel: Boolean): M2Result<Unit> = change(vehicleId) { uid, _ ->
        val old = dao.reminders(uid, vehicleId).firstOrNull { it.id == id && it.kind == "SERVICE" } ?: reject(M2Error.UNAVAILABLE)
        schedules.change(old, old.date, old.tenthsKm, if (cancel) "CANCELLED" else "COMPLETED", null)
    }

    private suspend fun resolveServiceReading(uid: String, vehicle: String, date: LocalDate, value: Long): String {
        val zone = ZoneId.systemDefault()
        val all = readings.odometerReadings(uid, vehicle)
        val matching = all.filter { localDate(it.recordedAtMs) == date && it.readingTenthsKm == value }.lastOrNull()
        if (matching != null) return matching.readingId
        val time = if (date == LocalDate.now(zone)) System.currentTimeMillis() else date.atTime(12, 0).atZone(zone).toInstant().toEpochMilli()
        if (time <= 0 || !VehicleM2Rules.fitsHistory(time, value, all.map { it.recordedAtMs to it.readingTenthsKm })) reject(M2Error.INVALID)
        val id = UUID.randomUUID().toString()
        readings.insertOdometerReading(OdometerReadingEntity(id, uid, vehicle, value, time, "SERVICE"))
        return id
    }

    private fun localDate(time: Long) = Instant.ofEpochMilli(time).atZone(ZoneId.systemDefault()).toLocalDate()
    private fun clean(value: String?) = value?.trim()?.takeIf { it.isNotEmpty() }
    private fun validRequestId(id: String): String = runCatching { UUID.fromString(id).toString() }.getOrNull()
        ?.takeIf { it == id } ?: reject(M2Error.INVALID)
    private fun expenseCategory(category: ServiceCategory) = when (category) {
        ServiceCategory.TYRES -> MaintenanceCategory.TYRES
        ServiceCategory.BATTERY -> MaintenanceCategory.BATTERY
        ServiceCategory.REPAIR -> MaintenanceCategory.REPAIRS
        ServiceCategory.GENERAL -> MaintenanceCategory.GENERAL
        else -> MaintenanceCategory.OTHER
    }
    private fun MaintenanceExpenseEntity.money(): MoneyInput {
        val digits = requireNotNull(VehicleM2Rules.currency(currency)).defaultFractionDigits
        return MoneyInput(BigDecimal.valueOf(minor, digits), currency)
    }
    private fun MaintenanceExpenseEntity.domain() = MaintenanceExpense(id, ExpenseDraft(LocalDate.parse(date),
        MaintenanceCategory.valueOf(category), description, money(), serviceId, notes), minor)
    private fun VehicleReminderEntity.domain() = MaintenanceReminder(id, ReminderKind.valueOf(kind),
        if (kind == "SERVICE") ServiceCategory.valueOf(key) else null, date?.let(LocalDate::parse),
        tenthsKm?.let { BigDecimal.valueOf(it, 1) }, ReminderStatus.valueOf(status), revision)

    private class Rejected(val error: M2Error) : RuntimeException()
    private fun reject(error: M2Error): Nothing = throw Rejected(error)
    private suspend fun change(vehicleId: String, block: suspend (String, VehicleEntity) -> Unit): M2Result<Unit> = withContext(Dispatchers.IO) {
        val uid = auth.currentUser()?.uid ?: return@withContext M2Result.Failed(M2Error.SIGN_IN)
        try {
            db.withTransaction {
                val vehicle = db.vehicleDao().getVehicle(uid, vehicleId) ?: reject(M2Error.UNAVAILABLE)
                if (auth.currentUser()?.uid != uid) reject(M2Error.SIGN_IN)
                block(uid, vehicle)
                if (auth.currentUser()?.uid != uid) reject(M2Error.SIGN_IN)
            }
            M2Result.Ok(Unit)
        } catch (e: CancellationException) { throw e }
        catch (e: Rejected) { M2Result.Failed(e.error) }
        catch (_: Exception) { M2Result.Failed(M2Error.STORAGE) }
    }
}
