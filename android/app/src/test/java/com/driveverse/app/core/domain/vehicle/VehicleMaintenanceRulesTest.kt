package com.driveverse.app.core.domain.vehicle

import java.math.BigDecimal
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.*
import org.junit.Test

class VehicleMaintenanceRulesTest {
    private val today = LocalDate.of(2026, 12, 15)
    private val zone = ZoneId.of("Asia/Kolkata")
    private fun time(day: LocalDate, hour: Int = 9) = day.atTime(hour, 0).atZone(zone).toInstant().toEpochMilli()
    private val service = ServiceDraft(today.minusDays(1), ServiceCategory.GENERAL, null, null,
        BigDecimal("100.0"), MoneyInput(BigDecimal("12.50"), "INR"), today.plusDays(10), BigDecimal("200"), null)

    @Test fun applicabilityAndServiceChronology() {
        assertTrue(MaintenanceRules.validService(service, FuelType.PETROL, today))
        assertFalse(MaintenanceRules.validService(service.copy(category = ServiceCategory.ENGINE_OIL), FuelType.ELECTRIC, today))
        assertFalse(MaintenanceRules.validService(service.copy(category = ServiceCategory.OIL_FILTER), FuelType.ELECTRIC, today))
        assertTrue(MaintenanceRules.validService(service.copy(category = ServiceCategory.BATTERY), FuelType.ELECTRIC, today))
        assertFalse(MaintenanceRules.validService(service.copy(date = today.plusDays(1)), null, today))
        assertFalse(MaintenanceRules.validService(service.copy(nextDate = service.date), null, today))
        assertFalse(MaintenanceRules.validService(service.copy(nextOdometer = BigDecimal("100")), null, today))
        assertFalse(MaintenanceRules.validService(service.copy(odometer = BigDecimal("100.01")), null, today))
        assertFalse(MaintenanceRules.validService(service.copy(notes = "x".repeat(501)), null, today))
    }

    @Test fun moneyUsesCurrencyPrecisionAndPositiveMinorUnits() {
        fun minor(amount: String, currency: String) = MaintenanceRules.minor(MoneyInput(BigDecimal(amount), currency))
        assertEquals(1250L, minor("12.50", "INR"))
        assertEquals(12L, minor("12", "JPY"))
        assertEquals(1234L, minor("1.234", "KWD"))
        assertNull(minor("1.1", "JPY"))
        assertNull(minor("1.001", "INR"))
        assertNull(minor("0", "INR"))
        assertNull(minor("-1", "INR"))
        assertNull(minor("1", "XXX"))
        assertNull(minor("1", "inr"))
        assertNull(minor("999999999999999999999999999999", "INR"))
    }

    @Test fun combinedThresholdUsesEitherAndOverdueWins() {
        fun state(date: LocalDate?, threshold: String?, current: String?) = MaintenanceRules.state(date,
            threshold?.let(::BigDecimal), current?.let(::BigDecimal), today)
        assertEquals(ReminderState.UPCOMING, state(today.plusDays(1), "200", "100"))
        assertEquals(ReminderState.DUE, state(today.plusDays(1), "200", "200"))
        assertEquals(ReminderState.DUE, state(today, "200", "100"))
        assertEquals(ReminderState.OVERDUE, state(today.minusDays(1), "200", "100"))
        assertEquals(ReminderState.OVERDUE, state(today, "200", "201"))
        assertEquals(ReminderState.UPCOMING, state(null, "200", null))
    }

    @Test fun offsetsTargetLocalNineAndDoNotReplayMissedDays() {
        val due = today.plusDays(30)
        val all = MaintenanceRules.pending(due, null, null, emptySet(), time(today, 8), zone)
        assertEquals(listOf("D30", "D7", "D1", "D0"), all.map { it.offset })
        assertEquals(time(today), all.first().at)
        val late = MaintenanceRules.pending(due, null, null, setOf("D30"), time(today.plusDays(24)), zone)
        assertEquals(listOf("D1", "D0"), late.map { it.offset })
        assertTrue(MaintenanceRules.pending(today.minusDays(1), null, null, emptySet(), time(today), zone).isEmpty())
        assertTrue(MaintenanceRules.pending(due, null, null, setOf("D0"), time(today), zone).isEmpty())
    }

    @Test fun odometerCrossingNotifiesOnceAndDoesNotRepeatDateOffsets() {
        val due = today.plusDays(10)
        assertEquals(listOf(PlannedReminder("ODO", 0)), MaintenanceRules.pending(due, 2000, 2000, emptySet(), time(today), zone))
        assertTrue(MaintenanceRules.pending(due, 2000, 2100, setOf("ODO"), time(today), zone).isEmpty())
        assertTrue(MaintenanceRules.pending(null, 2000, 2100, setOf("ODO"), time(today), zone).isEmpty())
        assertTrue(MaintenanceRules.pending(null, 2000, 1999, emptySet(), time(today), zone).isEmpty())
    }

    @Test fun timezoneAndDaylightSavingUseCalendarDays() {
        val ny = ZoneId.of("America/New_York")
        val due = LocalDate.of(2027, 3, 15)
        val before = MaintenanceRules.target(due, 1, ny)
        val on = MaintenanceRules.target(due, 0, ny)
        assertEquals(9, java.time.Instant.ofEpochMilli(before).atZone(ny).hour)
        assertEquals(9, java.time.Instant.ofEpochMilli(on).atZone(ny).hour)
        assertNotEquals(MaintenanceRules.target(due, 0, zone), on)
    }

    @Test fun optionalExpenseRequiresDescriptionAndValidAmount() {
        val expense = ExpenseDraft(today, MaintenanceCategory.PARTS, "Parts", MoneyInput(BigDecimal("1.25"), "INR"), null, null)
        assertTrue(MaintenanceRules.validExpense(expense, today))
        assertFalse(MaintenanceRules.validExpense(expense.copy(description = " "), today))
        assertFalse(MaintenanceRules.validExpense(expense.copy(date = today.plusDays(1)), today))
        assertFalse(MaintenanceRules.validExpense(expense.copy(money = MoneyInput(BigDecimal.ZERO, "INR")), today))
    }

    @Test fun deliveryRequiresCurrentOwnerRevisionPreferenceAndPermission() {
        fun allowed(owner: String? = "a", revision: Long? = 2, active: Boolean = true, pref: Boolean = true, permission: Boolean = true) =
            MaintenanceRules.authorized(owner, "a", 2, revision, active, pref, permission)
        assertTrue(allowed())
        assertFalse(allowed(owner = null))
        assertFalse(allowed(owner = "b"))
        assertFalse(allowed(revision = 3))
        assertFalse(allowed(revision = null))
        assertFalse(allowed(active = false))
        assertFalse(allowed(pref = false))
        assertFalse(allowed(permission = false))
    }

    @Test fun pucIsOptionalAndIssueCannotFollowExpiry() {
        val base = VehicleDraft(VehicleType.CAR, "Test")
        assertTrue(VehicleInputValidator.validate(base, today) is VehicleValidationResult.Valid)
        val valid = base.copy(pucNumber = "  certificate  ", pucIssueDate = today, pucExpiryDate = today.plusDays(1))
        val normalized = VehicleInputValidator.validate(valid, today) as VehicleValidationResult.Valid
        assertEquals("certificate", normalized.draft.pucNumber)
        val invalid = VehicleInputValidator.validate(valid.copy(pucExpiryDate = today.minusDays(1)), today)
        assertTrue(invalid is VehicleValidationResult.Invalid)
        assertTrue((invalid as VehicleValidationResult.Invalid).fieldErrors.containsKey("pucExpiryDate"))
    }
}
