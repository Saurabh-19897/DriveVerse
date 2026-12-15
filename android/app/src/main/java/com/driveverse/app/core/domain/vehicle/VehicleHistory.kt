package com.driveverse.app.core.domain.vehicle

import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.flow.Flow

sealed interface HistoryPeriod {
    data object AllTime : HistoryPeriod
    data class Range(val start: LocalDate, val end: LocalDate) : HistoryPeriod {
        init { require(start <= end && start.year in 1..9999 && end.year in 1..9999) }
    }
}

fun HistoryPeriod.contains(date: LocalDate): Boolean = when (this) {
    HistoryPeriod.AllTime -> true
    is HistoryPeriod.Range -> date in start..end
}

data class HistoryDocument(val document: VehicleDocument, val importedAt: Long)
data class VehicleHistorySource(
    val vehicle: VehicleProfile,
    val createdAt: Long,
    val updatedAt: Long,
    val documents: List<HistoryDocument>,
    val fuel: List<FuelLog>,
    val readings: List<OdometerReading>,
    val services: List<ServiceRecord>,
    val expenses: List<MaintenanceExpense>,
    val reminders: List<MaintenanceReminder>,
)

enum class HistoryKind(val section: String) {
    PROFILE("profile"), FUEL("fuel"), ODOMETER("odometer"), SERVICE("services"),
    EXPENSE("expenses"), DOCUMENT("documents"), REMINDER("reminders"),
}

/** A view of current records. Dates on reminders are their scheduled dates. */
data class VehicleHistoryEvent(
    val kind: HistoryKind, val id: String, val date: LocalDate?, val time: Long?,
    val title: String, val details: List<String>,
)

data class FuelAmount(val type: FuelType, val unit: FuelUnit, val quantity: BigDecimal)
data class FuelCostRate(val type: FuelType, val unit: FuelUnit, val currency: String, val cost: BigDecimal, val distance: BigDecimal) {
    val perKm: BigDecimal get() = cost.divide(distance, 4, RoundingMode.HALF_UP)
}

data class VehicleStatistics(
    val latestOdometer: BigDecimal?,
    val distance: BigDecimal?,
    val averages: List<Economy>,
    val best: List<Economy>,
    val purchased: List<FuelAmount>,
    val consumed: List<FuelAmount>,
    val fuelSpend: Map<String, BigDecimal>,
    val maintenanceSpend: Map<String, BigDecimal>,
    val costPerKm: List<FuelCostRate>,
    val reminders: List<Pair<MaintenanceReminder, ReminderState>>,
    val chartReadings: List<OdometerReading>,
    val history: List<VehicleHistoryEvent>,
)

interface VehicleHistoryRepository {
    fun observe(vehicleId: String): Flow<VehicleHistoryAccess>
}

sealed interface VehicleHistoryAccess {
    data object Loading : VehicleHistoryAccess
    data object Unavailable : VehicleHistoryAccess
    data object Error : VehicleHistoryAccess
    data class Available(val source: VehicleHistorySource) : VehicleHistoryAccess
}

object VehicleHistoryCalculator {
    fun calculate(source: VehicleHistorySource, period: HistoryPeriod, zone: ZoneId, today: LocalDate): VehicleStatistics {
        fun date(time: Long) = Instant.ofEpochMilli(time).atZone(zone).toLocalDate()
        val readings = source.readings.filter { it.km.signum() >= 0 }.sortedWith(compareBy<OdometerReading> { it.time }.thenBy { it.id })
        val inPeriod = readings.filter { period.contains(date(it.time)) }
        val baseline = when (period) {
            HistoryPeriod.AllTime -> readings.firstOrNull()
            is HistoryPeriod.Range -> readings.lastOrNull { it.time <= period.start.atStartOfDay(zone).toInstant().toEpochMilli() }
        }
        val endpoint = when (period) {
            HistoryPeriod.AllTime -> readings.lastOrNull()
            is HistoryPeriod.Range -> readings.lastOrNull { date(it.time) <= period.end && date(it.time) >= period.start }
        }
        val distance = if (baseline != null && endpoint != null && endpoint.time > baseline.time &&
            readings.filter { it.time in baseline.time..endpoint.time }.zipWithNext().all { (a, b) -> b.km >= a.km })
            endpoint.km - baseline.km else null
        val fuel = source.fuel.filter { period.contains(date(it.time)) }
        // Attribute a full-to-full interval to its ending date, retaining earlier context for validation.
        val intervals = if (source.vehicle.fuelType == FuelType.ELECTRIC) emptyList() else
            MileageCalculator.detailedIntervals(source.fuel).filter { period.contains(date(it.endTime)) }
        val economies = intervals.map { it.economy }
        fun quantities(rows: List<FuelAmount>) = rows.groupBy { it.type to it.unit }.map { (key, group) ->
            FuelAmount(key.first, key.second, group.fold(BigDecimal.ZERO) { sum, row -> sum + row.quantity })
        }.sortedWith(compareBy<FuelAmount> { it.type.name }.thenBy { it.unit.name })
        fun money(minor: Long, currency: String): BigDecimal? =
            VehicleM2Rules.currency(currency)?.let { BigDecimal.valueOf(minor, it.defaultFractionDigits) }
        fun totals(rows: List<Pair<String, BigDecimal>>) = rows.groupBy { it.first }.toSortedMap()
            .mapValues { (_, group) -> group.fold(BigDecimal.ZERO) { sum, row -> sum + row.second } }
        val rates = intervals.mapNotNull { interval ->
            val currencies = interval.purchases.map { it.currency }.distinct()
            val currency = currencies.singleOrNull() ?: return@mapNotNull null
            val costs = interval.purchases.map { money(it.costMinor, currency) ?: return@mapNotNull null }
            if (costs.any { it.signum() < 0 }) return@mapNotNull null
            FuelCostRate(interval.economy.type, interval.economy.unit, currency,
                costs.fold(BigDecimal.ZERO, BigDecimal::add), interval.economy.distanceKm)
        }.groupBy { Triple(it.type, it.unit, it.currency) }.map { (key, group) ->
            FuelCostRate(key.first, key.second, key.third, group.fold(BigDecimal.ZERO) { a, b -> a + b.cost },
                group.fold(BigDecimal.ZERO) { a, b -> a + b.distance })
        }.sortedWith(compareBy<FuelCostRate> { it.currency }.thenBy { it.type.name })
        val latest = readings.lastOrNull()?.km
        val reminders = source.reminders.filter { it.status == ReminderStatus.ACTIVE }.map {
            it to MaintenanceRules.state(it.date, it.odometer, latest, today)
        }
        return VehicleStatistics(latest, distance, MileageCalculator.averages(economies), MileageCalculator.best(economies),
            quantities(fuel.map { FuelAmount(it.type, it.unit, it.quantity) }),
            quantities(economies.map { FuelAmount(it.type, it.unit, it.quantity) }),
            totals(fuel.mapNotNull { row -> money(row.costMinor, row.currency)?.let { row.currency to it } }),
            totals(source.expenses.filter { period.contains(it.draft.date) }.mapNotNull { row ->
                money(row.minor, row.draft.money.currency)?.let { row.draft.money.currency to it }
            }), rates, reminders, inPeriod, history(source, period, zone, latest, today))
    }

    private fun history(source: VehicleHistorySource, period: HistoryPeriod, zone: ZoneId, latest: BigDecimal?, today: LocalDate): List<VehicleHistoryEvent> {
        fun date(time: Long) = Instant.ofEpochMilli(time).atZone(zone).toLocalDate()
        val events = mutableListOf<VehicleHistoryEvent>()
        fun timed(kind: HistoryKind, id: String, time: Long, title: String, details: List<String>) {
            events += VehicleHistoryEvent(kind, id, date(time), time, title, details)
        }
        if (source.createdAt > 0) timed(HistoryKind.PROFILE, source.vehicle.vehicleId, source.createdAt, "Vehicle created", listOf(source.vehicle.nickname))
        if (source.updatedAt > source.createdAt) timed(HistoryKind.PROFILE, source.vehicle.vehicleId, source.updatedAt, "Profile last updated", listOf(source.vehicle.nickname))
        source.fuel.forEach { row ->
            val digits = VehicleM2Rules.currency(row.currency)?.defaultFractionDigits
            timed(HistoryKind.FUEL, row.id, row.time, "Fuel log", listOfNotNull(
                "${row.type.name} · ${row.quantity.toPlainString()} ${row.unit.title}",
                digits?.let { "${row.currency} ${BigDecimal.valueOf(row.costMinor, it).toPlainString()}" },
                row.odometer?.let { "$it km" }))
        }
        source.readings.forEach { timed(HistoryKind.ODOMETER, it.id, it.time, "Odometer reading", listOf("${it.km} km · ${it.source.lowercase()}")) }
        source.documents.filterNot { it.document.deleting }.forEach {
            timed(HistoryKind.DOCUMENT, it.document.id, it.importedAt, "Document imported", listOf(it.document.category.title, it.document.name))
        }
        source.services.forEach {
            events += VehicleHistoryEvent(HistoryKind.SERVICE, it.id, it.draft.date, null, it.draft.category.title,
                listOfNotNull(it.draft.description, it.draft.odometer?.let { km -> "$km km" }))
        }
        source.expenses.forEach {
            events += VehicleHistoryEvent(HistoryKind.EXPENSE, it.id, it.draft.date, null, "Maintenance expense",
                listOf(it.draft.category.title, "${it.draft.money.currency} ${it.draft.money.amount.toPlainString()}"))
        }
        source.reminders.forEach {
            val state = if (it.status == ReminderStatus.ACTIVE) MaintenanceRules.state(it.date, it.odometer, latest, today).name else it.status.name
            events += VehicleHistoryEvent(HistoryKind.REMINDER, it.id, it.date, null, "${it.category?.title ?: it.kind.name} reminder",
                listOfNotNull(state, it.odometer?.let { km -> "$km km" }))
        }
        return events.filter { it.date?.let(period::contains) ?: (period == HistoryPeriod.AllTime) }
            .sortedWith(compareByDescending<VehicleHistoryEvent> { it.date }.thenByDescending { it.time }
                .thenBy { it.kind.name }.thenBy { it.id })
    }
}
