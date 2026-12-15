package com.driveverse.app.core.domain.vehicle

import java.math.BigDecimal
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.*
import org.junit.Test

class VehicleHistoryTest {
    private val zone = ZoneId.of("Asia/Kolkata")
    private val today = LocalDate.parse("2026-12-15")
    private fun d(value: String) = BigDecimal(value)
    private fun time(day: String, hour: Int = 12) = LocalDate.parse(day).atTime(hour, 0).atZone(zone).toInstant().toEpochMilli()
    private fun log(day: String, km: String?, quantity: String, full: Boolean = true,
        type: FuelType = FuelType.PETROL, unit: FuelUnit = FuelUnit.LITRE, currency: String = "INR", cost: Long = 10000) =
        FuelLog(day, time(day), type, unit, d(quantity), cost, currency, full, km?.let(::d), null, null)
    private fun reading(day: String, km: String, hour: Int = 12) = OdometerReading(day, d(km), time(day, hour), "STANDALONE", false)
    private fun source() = VehicleHistorySource(
        VehicleProfile("v", VehicleType.CAR, "Car", null, null, null, null, null, FuelType.PETROL,
            null, null, null, null, null, null, null, null, null, null, null, null),
        time("2025-01-01"), time("2025-01-02"), emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList(),
    )
    private fun stats(source: VehicleHistorySource, period: HistoryPeriod = HistoryPeriod.AllTime) =
        VehicleHistoryCalculator.calculate(source, period, zone, today)
    private fun range(start: String, end: String) = HistoryPeriod.Range(LocalDate.parse(start), LocalDate.parse(end))
    private fun expense(id: String, date: String, minor: Long, currency: String, service: String? = null): MaintenanceExpense {
        val digits = requireNotNull(VehicleM2Rules.currency(currency)).defaultFractionDigits
        return MaintenanceExpense(id, ExpenseDraft(LocalDate.parse(date), MaintenanceCategory.GENERAL, "Synthetic",
            MoneyInput(BigDecimal.valueOf(minor, digits), currency), service, null), minor)
    }

    @Test fun distanceUsesRecordedBoundsAndOverallLatest() {
        val s = source().copy(readings = listOf(reading("2025-01-01", "10000"), reading("2025-06-01", "12000"),
            reading("2026-01-01", "14000"), reading("2026-12-01", "18450")))
        assertEquals(d("8450"), stats(s).distance)
        val period = stats(s, range("2026-01-01", "2026-06-30"))
        assertEquals(d("2000"), period.distance)
        assertEquals(d("18450"), period.latestOdometer)
    }

    @Test fun missingBaselineEndpointAndSingleReadingAreInsufficient() {
        val s = source().copy(readings = listOf(reading("2026-01-02", "100"), reading("2026-02-01", "200")))
        assertNull(stats(s, range("2026-01-01", "2026-01-31")).distance)
        assertNull(stats(s, range("2026-03-01", "2026-03-31")).distance)
        assertNull(stats(s.copy(readings = s.readings.take(1))).distance)
        assertNull(stats(source()).latestOdometer)
    }

    @Test fun zeroDistanceIsValidAndDecreasingHistoryIsInvalid() {
        val s = source().copy(readings = listOf(reading("2026-01-01", "100"), reading("2026-01-02", "100")))
        assertEquals(d("0"), stats(s).distance)
        assertNull(stats(s.copy(readings = s.readings + reading("2026-01-03", "99"))).distance)
    }

    @Test fun inclusiveLocalDatesRespectZoneAndMidnight() {
        val logs = listOf(log("2026-01-01", "100", "1").copy(time = time("2026-01-01", 0)),
            log("2026-01-02", "200", "2").copy(time = time("2026-01-02", 0) - 1),
            log("2026-01-03", "300", "3").copy(time = time("2026-01-02", 0)))
        val result = stats(source().copy(fuel = logs), range("2026-01-01", "2026-01-01"))
        assertEquals(d("3"), result.purchased.single().quantity)
        assertEquals(2, result.history.count { it.kind == HistoryKind.FUEL })
        assertTrue(runCatching { range("2026-02-02", "2026-02-01") }.isFailure)
    }

    @Test fun weightedEconomyBestAndConsumptionUseEndingIntervalDate() {
        val logs = listOf(log("2025-12-01", "10000", "40"), log("2026-01-01", "10300", "20"),
            log("2026-02-01", "10800", "25"))
        val s = source().copy(fuel = logs)
        val result = stats(s, range("2026-01-01", "2026-12-31"))
        assertEquals(d("17.8"), result.averages.single().value)
        assertEquals(d("20.0"), result.best.single().value)
        assertEquals(d("45"), result.purchased.single().quantity)
        assertEquals(d("45"), result.consumed.single().quantity)
        assertEquals(d("800"), result.costPerKm.single().distance)
        assertEquals(d("0.2500"), result.costPerKm.single().perKm)
    }

    @Test fun partialFillsAndBoundaryContextDoNotEqualPurchases() {
        val s = source().copy(fuel = listOf(log("2025-12-01", "100", "40"),
            log("2025-12-20", null, "10", false), log("2026-01-01", "700", "20")))
        val result = stats(s, range("2026-01-01", "2026-01-31"))
        assertEquals(d("20"), result.purchased.single().quantity)
        assertEquals(d("30"), result.consumed.single().quantity)
        assertEquals(d("20.0"), result.averages.single().value)
    }

    @Test fun incompatibleTypesUnitsAndMissingReadingsBreakIntervals() {
        val logs = listOf(log("2026-01-01", "100", "10"),
            log("2026-01-02", null, "10", false, FuelType.CNG, FuelUnit.KILOGRAM),
            log("2026-01-03", "300", "10"),
            log("2026-01-04", "300", "10"),
            log("2026-01-05", null, "10"))
        val result = stats(source().copy(fuel = logs))
        assertTrue(result.averages.isEmpty())
        assertTrue(result.consumed.isEmpty())
        assertEquals(2, result.purchased.size)
        val cng = listOf(log("2026-01-01", "100", "10", type = FuelType.CNG, unit = FuelUnit.KILOGRAM),
            log("2026-01-02", "300", "10", type = FuelType.CNG, unit = FuelUnit.KILOGRAM))
        assertEquals(FuelUnit.KILOGRAM, stats(source().copy(fuel = cng)).averages.single().unit)
    }

    @Test fun electricHasNoEconomyEvenWithHistoricalFuel() {
        val s = source().copy(vehicle = source().vehicle.copy(fuelType = FuelType.ELECTRIC),
            fuel = listOf(log("2026-01-01", "100", "10"), log("2026-01-02", "300", "10")))
        assertTrue(stats(s).averages.isEmpty())
        assertTrue(stats(s).costPerKm.isEmpty())
    }

    @Test fun currencyTotalsAreExactAndLinkedExpensesCountOnce() {
        val s = source().copy(fuel = listOf(log("2026-01-01", "100", "10", cost = 101),
            log("2026-01-02", "300", "10", currency = "USD", cost = 202)),
            expenses = listOf(expense("e1", "2026-01-01", 101, "INR", "s1"),
                expense("e2", "2026-01-02", 202, "INR"), expense("e3", "2026-01-02", 123, "USD")),
            services = listOf(ServiceRecord("s1", ServiceDraft(LocalDate.parse("2026-01-01"), ServiceCategory.GENERAL,
                null, null, null, MoneyInput(d("1.01"), "INR"), null, null, null))))
        val result = stats(s)
        assertEquals(d("1.01"), result.fuelSpend["INR"])
        assertEquals(d("2.02"), result.fuelSpend["USD"])
        assertEquals(d("3.03"), result.maintenanceSpend["INR"])
        assertEquals(d("1.23"), result.maintenanceSpend["USD"])
        assertEquals("USD", result.costPerKm.single().currency)
    }

    @Test fun editsAndDeletesRecomputeAndHistoryIsStable() {
        val logs = listOf(log("2026-01-01", "100", "10"), log("2026-01-02", "300", "10"))
        val s = source().copy(fuel = logs, readings = listOf(reading("2026-01-01", "100"), reading("2026-01-02", "300")))
        assertEquals(d("20.0"), stats(s).averages.single().value)
        assertEquals(d("30.0"), stats(s.copy(fuel = logs.dropLast(1) + logs.last().copy(odometer = d("400")))).averages.single().value)
        assertTrue(stats(s.copy(fuel = logs.dropLast(1))).averages.isEmpty())
        val history = stats(s).history
        assertEquals(history, history.reversed().sortedWith(compareByDescending<VehicleHistoryEvent> { it.date }
            .thenByDescending { it.time }.thenBy { it.kind.name }.thenBy { it.id }))
        assertEquals(HistoryKind.FUEL.section, "fuel")
    }

    @Test fun emptyAndReminderStatesRemainExplicit() {
        val s = source().copy(createdAt = 0, updatedAt = 0, reminders = listOf(
            MaintenanceReminder("r", ReminderKind.INSURANCE, null, today.minusDays(1), null, ReminderStatus.ACTIVE, 1),
            MaintenanceReminder("r2", ReminderKind.PUC, null, today, null, ReminderStatus.COMPLETED, 1)))
        val result = stats(s)
        assertEquals(ReminderState.OVERDUE, result.reminders.single().second)
        assertEquals(2, result.history.size)
        assertTrue(stats(source().copy(createdAt = 0, updatedAt = 0)).history.isEmpty())
        assertTrue(stats(s, range("2025-01-01", "2025-12-31")).history.isEmpty())
    }
}
