package com.driveverse.app.core.domain.vehicle

import java.math.BigDecimal
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

enum class ServiceCategory(val title: String) {
    GENERAL("General servicing"), ENGINE_OIL("Engine oil replacement"), OIL_FILTER("Oil filter replacement"),
    AIR_FILTER("Air filter replacement"), BRAKES("Brake maintenance"), TYRES("Tyre replacement"),
    ALIGNMENT("Wheel alignment and balancing"), BATTERY("Battery replacement"), COOLANT("Coolant replacement"),
    REPAIR("Repair"), INSPECTION("Inspection"), OTHER("Other maintenance");

    fun appliesTo(fuel: FuelType?) = fuel != FuelType.ELECTRIC || this !in setOf(ENGINE_OIL, OIL_FILTER)
}

enum class MaintenanceCategory(val title: String) {
    GENERAL("General servicing"), PARTS("Spare parts"), REPAIRS("Repairs"), TYRES("Tyres"),
    BATTERY("Battery"), LABOUR("Labour charges"), OTHER("Other maintenance"),
}

data class MoneyInput(val amount: BigDecimal, val currency: String)
data class ServiceDraft(
    val date: LocalDate, val category: ServiceCategory, val description: String?, val centre: String?,
    val odometer: BigDecimal?, val cost: MoneyInput?, val nextDate: LocalDate?, val nextOdometer: BigDecimal?, val notes: String?,
)
data class ExpenseDraft(
    val date: LocalDate, val category: MaintenanceCategory, val description: String, val money: MoneyInput,
    val serviceId: String?, val notes: String?,
)
data class ServiceRecord(val id: String, val draft: ServiceDraft)
data class MaintenanceExpense(val id: String, val draft: ExpenseDraft, val minor: Long)
enum class ReminderKind { SERVICE, INSURANCE, PUC }
enum class ReminderStatus { ACTIVE, COMPLETED, CANCELLED }
enum class ReminderState { UPCOMING, DUE, OVERDUE }
data class PlannedReminder(val offset: String, val at: Long)
data class MaintenanceReminder(
    val id: String, val kind: ReminderKind, val category: ServiceCategory?, val date: LocalDate?,
    val odometer: BigDecimal?, val status: ReminderStatus, val revision: Long,
)
data class MaintenanceData(
    val vehicle: VehicleProfile, val services: List<ServiceRecord>, val expenses: List<MaintenanceExpense>,
    val reminders: List<MaintenanceReminder>, val currentOdometer: BigDecimal?,
)

/** Calendar dates use the device zone. A reached threshold wins over an upcoming one. */
object MaintenanceRules {
    val offsets = listOf(30, 7, 1, 0)
    fun state(date: LocalDate?, threshold: BigDecimal?, reading: BigDecimal?, today: LocalDate): ReminderState {
        if ((date != null && date < today) || (threshold != null && reading != null && reading > threshold)) return ReminderState.OVERDUE
        if (date == today || (threshold != null && reading != null && reading >= threshold)) return ReminderState.DUE
        return ReminderState.UPCOMING
    }

    fun target(date: LocalDate, offset: Int, zone: ZoneId): Long =
        date.minusDays(offset.toLong()).atTime(LocalTime.of(9, 0)).atZone(zone).toInstant().toEpochMilli()

    fun authorized(session: String?, owner: String, expectedRevision: Long, currentRevision: Long?,
        active: Boolean, preference: Boolean, permission: Boolean): Boolean =
        session != null && session == owner && expectedRevision == currentRevision && active && preference && permission

    /** One occurrence per offset and revision. Missed calendar days are discarded. */
    fun pending(date: LocalDate?, threshold: Long?, latest: Long?, delivered: Set<String>, now: Long, zone: ZoneId): List<PlannedReminder> {
        val today = java.time.Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        if ("ODO" in delivered || "D0" in delivered || (date != null && date < today)) return emptyList()
        if (threshold != null && latest != null && latest >= threshold) return listOf(PlannedReminder("ODO", 0))
        return if (date == null) emptyList() else offsets.mapNotNull { offset ->
            val key = "D$offset"
            if (key in delivered || date.minusDays(offset.toLong()) < today) null
            else PlannedReminder(key, target(date, offset, zone))
        }
    }

    fun minor(money: MoneyInput): Long? {
        val currency = VehicleM2Rules.currency(money.currency) ?: return null
        return VehicleM2Rules.scaled(money.amount, currency.defaultFractionDigits)?.takeIf { it > 0 }
    }

    fun text(value: String?, max: Int): Boolean = value == null ||
        (value.trim().length <= max && value.none { it.isISOControl() })

    fun validService(d: ServiceDraft, fuel: FuelType?, today: LocalDate): Boolean =
        d.category.appliesTo(fuel) && d.date <= today && d.date.year in 1..9999 &&
            text(d.description, 500) && text(d.centre, 100) && text(d.notes, 500) &&
            (d.odometer == null || VehicleM2Rules.reading(d.odometer) != null) &&
            (d.cost == null || minor(d.cost) != null) && (d.nextDate == null || d.nextDate > d.date && d.nextDate.year in 1..9999) &&
            (d.nextOdometer == null || (VehicleM2Rules.reading(d.nextOdometer)?.let { it > 0 } == true &&
                (d.odometer == null || d.nextOdometer > d.odometer)))

    fun validExpense(d: ExpenseDraft, today: LocalDate): Boolean = d.date <= today && d.date.year in 1..9999 &&
        d.description.trim().isNotEmpty() && text(d.description, 500) && text(d.notes, 500) && minor(d.money) != null
}

interface VehicleMaintenanceRepository {
    fun observe(vehicleId: String): kotlinx.coroutines.flow.Flow<MaintenanceData?>
    suspend fun saveService(vehicleId: String, id: String?, requestId: String, draft: ServiceDraft): M2Result<Unit>
    suspend fun deleteService(vehicleId: String, id: String): M2Result<Unit>
    suspend fun saveExpense(vehicleId: String, id: String?, requestId: String, draft: ExpenseDraft): M2Result<Unit>
    suspend fun deleteExpense(vehicleId: String, id: String): M2Result<Unit>
    suspend fun modifyReminder(vehicleId: String, id: String, date: LocalDate?, odometer: BigDecimal?): M2Result<Unit>
    suspend fun finishReminder(vehicleId: String, id: String, cancel: Boolean): M2Result<Unit>
}
