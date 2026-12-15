package com.driveverse.app.core.domain.vehicle

import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Currency
import java.util.Locale

enum class DocumentCategory(val title: String) {
    REGISTRATION("Registration Certificate"), INSURANCE("Insurance Policy"), PUC("PUC Certificate"),
    SERVICE_INVOICE("Service Invoice"), PURCHASE_INVOICE("Purchase Invoice"),
    WARRANTY("Warranty Document"), OTHER("Other Vehicle Document"),
}

data class VehicleDocument(val id: String, val category: DocumentCategory, val name: String, val mime: String, val size: Long, val deleting: Boolean)
enum class FuelUnit(val title: String) { LITRE("L"), KILOGRAM("kg") }
data class OdometerReading(val id: String, val km: BigDecimal, val time: Long, val source: String, val linked: Boolean)
data class FuelLog(
    val id: String, val time: Long, val type: FuelType, val unit: FuelUnit,
    val quantity: BigDecimal, val costMinor: Long, val currency: String,
    val full: Boolean, val odometer: BigDecimal?, val station: String?, val notes: String?,
)
data class FuelDraft(
    val time: Long, val type: FuelType, val unit: FuelUnit, val quantity: BigDecimal,
    val cost: BigDecimal, val currency: String, val full: Boolean, val odometer: BigDecimal?,
    val station: String?, val notes: String?,
)
data class Economy(val type: FuelType, val unit: FuelUnit, val distanceKm: BigDecimal, val quantity: BigDecimal) {
    val value: BigDecimal get() = distanceKm.divide(quantity, 1, RoundingMode.HALF_UP)
}

data class MileageInterval(val economy: Economy, val endTime: Long, val purchases: List<FuelLog>)

object VehicleM2Rules {
    const val MAX_READING_TENTHS = 99_999_999L
    private val currencyCodes by lazy { Currency.getAvailableCurrencies().map { it.currencyCode }.toSet() - setOf("XXX", "XTS") }
    fun scaled(value: BigDecimal, scale: Int): Long? = try {
        if (value.precision() > 32 || value.scale() !in -20..32) null
        else value.movePointRight(scale).setScale(0, RoundingMode.UNNECESSARY).longValueExact()
    } catch (_: ArithmeticException) { null }

    fun reading(value: BigDecimal): Long? = scaled(value, 1)?.takeIf { it in 0..MAX_READING_TENTHS }
    fun currency(code: String): Currency? = try {
        Currency.getInstance(code.uppercase(Locale.ROOT)).takeIf {
            code in currencyCodes &&
            code == it.currencyCode && it.defaultFractionDigits in 0..3 && it.currencyCode != "XXX"
        }
    } catch (_: IllegalArgumentException) { null }

    fun units(type: FuelType): Set<FuelUnit> = when (type) {
        FuelType.CNG -> setOf(FuelUnit.KILOGRAM)
        FuelType.OTHER -> FuelUnit.entries.toSet()
        FuelType.ELECTRIC -> emptySet()
        else -> setOf(FuelUnit.LITRE)
    }

    fun compatible(vehicle: VehicleType, configured: FuelType?, type: FuelType): Boolean =
        type != FuelType.ELECTRIC && type in VehicleInputValidator.supportedFuelTypes(vehicle) &&
            configured != FuelType.ELECTRIC && (configured == null || configured == type)

    fun validFuel(draft: FuelDraft, vehicle: VehicleType, configured: FuelType?, now: Long): Boolean {
        val currency = currency(draft.currency) ?: return false
        return draft.time in 1..now && compatible(vehicle, configured, draft.type) &&
            draft.unit in units(draft.type) && (scaled(draft.quantity, 3) ?: 0) > 0 &&
            (scaled(draft.cost, currency.defaultFractionDigits) ?: -1) >= 0 &&
            (draft.odometer == null || reading(draft.odometer) != null) &&
            validText(draft.station, 100) && validText(draft.notes, 500)
    }

    private fun validText(value: String?, max: Int) =
        value == null || (value.length <= max && value.none { it.isISOControl() })

    fun fitsHistory(time: Long, value: Long, others: List<Pair<Long, Long>>): Boolean =
        value in 0..MAX_READING_TENTHS && others.none { it.first == time } &&
            others.filter { it.first < time }.all { it.second <= value } &&
            others.filter { it.first > time }.all { it.second >= value }
}

/** Derived from chronological source logs. A broken interval starts a new baseline. */
object MileageCalculator {
    fun intervals(logs: List<FuelLog>): List<Economy> = detailedIntervals(logs).map { it.economy }

    /** Purchases after the starting fill through the ending fill belong to the interval. */
    fun detailedIntervals(logs: List<FuelLog>): List<MileageInterval> {
        val result = mutableListOf<MileageInterval>()
        var start: FuelLog? = null
        var quantity = BigDecimal.ZERO
        val purchases = mutableListOf<FuelLog>()
        var lastReading: BigDecimal? = null
        var previousTime: Long? = null
        val duplicateTimes = logs.groupingBy { it.time }.eachCount().filterValues { it > 1 }.keys
        for (log in logs.sortedWith(compareBy<FuelLog> { it.time }.thenBy { it.id })) {
            if (log.time in duplicateTimes) {
                start = null
                quantity = BigDecimal.ZERO
                purchases.clear()
                lastReading = null
                previousTime = log.time
                continue
            }
            val baseline = start
            val reading = log.odometer
            val broken = previousTime == log.time || log.quantity.signum() <= 0 ||
                log.unit !in VehicleM2Rules.units(log.type) ||
                (baseline != null && (baseline.type != log.type || baseline.unit != log.unit)) ||
                (reading != null && lastReading != null && reading < lastReading)
            if (broken) {
                start = null
                quantity = BigDecimal.ZERO
                purchases.clear()
                lastReading = null
            }
            val active = start
            if (active != null) {
                quantity = quantity.add(log.quantity)
                purchases += log
                if (log.full) {
                    val from = active.odometer
                    if (from != null && reading != null && reading > from && quantity.signum() > 0 &&
                        log.type != FuelType.OTHER && log.type != FuelType.ELECTRIC) {
                        result += MileageInterval(Economy(log.type, log.unit, reading.subtract(from), quantity), log.time, purchases.toList())
                    }
                    start = null
                    quantity = BigDecimal.ZERO
                    purchases.clear()
                    lastReading = null
                } else if (reading != null) lastReading = reading
            }
            if (start == null && log.full && reading != null && log.quantity.signum() > 0 &&
                log.unit in VehicleM2Rules.units(log.type)) {
                start = log
                lastReading = reading
            }
            previousTime = log.time
        }
        return result
    }

    fun averages(intervals: List<Economy>): List<Economy> =
        intervals.groupBy { it.type to it.unit }.map { (key, values) ->
            Economy(key.first, key.second, values.fold(BigDecimal.ZERO) { a, v -> a + v.distanceKm },
                values.fold(BigDecimal.ZERO) { a, v -> a + v.quantity })
        }

    fun best(intervals: List<Economy>): List<Economy> =
        intervals.groupBy { it.type to it.unit }.values.map { group ->
            group.maxWith { a, b -> (a.distanceKm * b.quantity).compareTo(b.distanceKm * a.quantity) }
        }
}
