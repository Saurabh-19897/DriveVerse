package com.driveverse.app.core.domain.vehicle

import java.math.BigDecimal
import org.junit.Assert.*
import org.junit.Test

class VehicleM2RulesTest {
    private fun decimal(s: String) = BigDecimal(s)
    private fun log(time: Long, km: String?, quantity: String, full: Boolean = true,
        type: FuelType = FuelType.PETROL, unit: FuelUnit = FuelUnit.LITRE) =
        FuelLog(time.toString(), time, type, unit, decimal(quantity), 100, "INR", full, km?.let(::decimal), null, null)

    @Test fun fullToFullIncludesPartialAndExcludesStartingFill() {
        val intervals = MileageCalculator.intervals(listOf(log(1, "10000", "40"), log(2, null, "10", false), log(3, "10600", "20")))
        assertEquals(1, intervals.size)
        assertEquals(decimal("20.0"), intervals.single().value)
        assertEquals(decimal("30"), intervals.single().quantity)
    }

    @Test fun cngAndWeightedAverageRemainSeparate() {
        val intervals = MileageCalculator.intervals(listOf(
            log(1, "100", "10", type = FuelType.CNG, unit = FuelUnit.KILOGRAM),
            log(2, "300", "10", type = FuelType.CNG, unit = FuelUnit.KILOGRAM),
            log(3, "600", "20", type = FuelType.CNG, unit = FuelUnit.KILOGRAM),
            log(4, "700", "10"), log(5, "900", "10"),
        ))
        assertEquals(3, intervals.size)
        val averages = MileageCalculator.averages(intervals)
        assertEquals(2, averages.size)
        assertEquals(decimal("16.7"), averages.first { it.type == FuelType.CNG }.value)
        assertEquals(decimal("20.0"), averages.first { it.type == FuelType.PETROL }.value)
        val best = MileageCalculator.best(intervals)
        assertEquals(decimal("20.0"), best.first { it.type == FuelType.CNG }.value)
        assertEquals(decimal("20.0"), best.first { it.type == FuelType.PETROL }.value)
    }

    @Test fun incompleteAndInconsistentIntervalsDoNotProduceValues() {
        val cases = listOf(
            listOf(log(1, null, "10"), log(2, "20", "10")),
            listOf(log(1, "10", "10", false), log(2, "20", "10", false)),
            listOf(log(1, "20", "10"), log(2, "20", "10")),
            listOf(log(1, "20", "10"), log(2, "19", "10")),
            listOf(log(1, "20", "10"), log(2, "19", "10", false), log(3, "30", "10")),
            listOf(log(1, "20", "10"), log(2, null, "10", false, FuelType.DIESEL), log(3, "30", "10")),
            listOf(log(1, "20", "10"), log(2, "30", "10", unit = FuelUnit.KILOGRAM)),
            listOf(log(1, "20", "10"), log(2, "30", "10"), log(2, "40", "10")),
        )
        cases.forEach { assertTrue(MileageCalculator.intervals(it).isEmpty()) }
    }

    @Test fun editsAndDeletesRecomputeFromSources() {
        val logs = listOf(log(1, "100", "10"), log(2, null, "10", false), log(3, "300", "10"))
        assertEquals(decimal("10.0"), MileageCalculator.intervals(logs).single().value)
        assertEquals(decimal("20.0"), MileageCalculator.intervals(logs.filter { it.time != 2L }).single().value)
        assertTrue(MileageCalculator.intervals(logs.dropLast(1)).isEmpty())
    }

    @Test fun exactValuesAndCurrencyPrecisionAreValidated() {
        assertEquals(99_999_999L, VehicleM2Rules.reading(decimal("9999999.9")))
        assertNull(VehicleM2Rules.reading(decimal("10000000")))
        assertNull(VehicleM2Rules.reading(decimal("-0.1")))
        assertNull(VehicleM2Rules.reading(decimal("1.01")))
        assertNull(VehicleM2Rules.scaled(decimal("1e999999"), 3))
        val draft = FuelDraft(10, FuelType.PETROL, FuelUnit.LITRE, decimal("1.001"), decimal("10.25"), "INR", true, null, null, null)
        assertTrue(VehicleM2Rules.validFuel(draft, VehicleType.CAR, FuelType.PETROL, 10))
        listOf(draft.copy(quantity = decimal("0")), draft.copy(quantity = decimal("1.0001")),
            draft.copy(cost = decimal("-1")), draft.copy(cost = decimal("10.251")),
            draft.copy(currency = "XYZ"), draft.copy(unit = FuelUnit.KILOGRAM),
            draft.copy(time = 11)).forEach {
            assertFalse(VehicleM2Rules.validFuel(it, VehicleType.CAR, FuelType.PETROL, 10))
        }
        assertFalse(VehicleM2Rules.validFuel(draft, VehicleType.CAR, FuelType.ELECTRIC, 10))
        assertFalse(VehicleM2Rules.validFuel(draft, VehicleType.MOTORCYCLE, FuelType.ELECTRIC, 10))
        assertTrue(VehicleM2Rules.validFuel(draft.copy(type = FuelType.CNG, unit = FuelUnit.KILOGRAM), VehicleType.CAR, FuelType.CNG, 10))
    }

    @Test fun historyChecksBothNeighborsAndTimestamp() {
        val history = listOf(10L to 100L, 30L to 300L)
        assertTrue(VehicleM2Rules.fitsHistory(20, 200, history))
        assertFalse(VehicleM2Rules.fitsHistory(20, 99, history))
        assertFalse(VehicleM2Rules.fitsHistory(20, 301, history))
        assertFalse(VehicleM2Rules.fitsHistory(10, 100, history))
    }
}
