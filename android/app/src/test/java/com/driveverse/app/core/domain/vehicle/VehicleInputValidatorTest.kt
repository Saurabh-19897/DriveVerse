package com.driveverse.app.core.domain.vehicle

import java.math.BigDecimal
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VehicleInputValidatorTest {
    private val today = LocalDate.of(2026, 12, 14)

    @Test
    fun acceptsMinimalRequiredCarAndMotorcycleAndAllowsDuplicateNicknames() {
        val car = VehicleInputValidator.validate(VehicleDraft(VehicleType.CAR, "  Roadster "), today)
        val motorcycle = VehicleInputValidator.validate(VehicleDraft(VehicleType.MOTORCYCLE, "Roadster"), today)
        assertTrue(car is VehicleValidationResult.Valid)
        assertTrue(motorcycle is VehicleValidationResult.Valid)
        assertEquals("Roadster", (car as VehicleValidationResult.Valid).draft.nickname)
        assertEquals("Roadster", (motorcycle as VehicleValidationResult.Valid).draft.nickname)
    }

    @Test
    fun rejectsMissingTypeBlankNicknameAndRequiredTextBounds() {
        assertTrue(VehicleInputValidator.validate(VehicleDraft(null, "Valid"), today) is VehicleValidationResult.Invalid)
        assertTrue(VehicleInputValidator.validate(VehicleDraft(VehicleType.CAR, "  "), today) is VehicleValidationResult.Invalid)
        assertTrue(VehicleInputValidator.validate(VehicleDraft(VehicleType.CAR, "n".repeat(61)), today) is VehicleValidationResult.Invalid)
        assertTrue(VehicleInputValidator.validate(VehicleDraft(VehicleType.CAR, "bad\u0000name"), today) is VehicleValidationResult.Invalid)
        assertTrue(VehicleInputValidator.validate(VehicleDraft(VehicleType.CAR, "n".repeat(60)), today) is VehicleValidationResult.Valid)
    }

    @Test
    fun acceptsOptionalFieldBoundariesAndRejectsOutOfRangeValues() {
        val valid = VehicleDraft(
            vehicleType = VehicleType.CAR,
            nickname = "Daily",
            manufacturer = "M".repeat(80),
            model = "X".repeat(80),
            variant = "V".repeat(80),
            manufacturingYear = 1885,
            engineCapacityCc = 20_000,
            fuelCapacity = BigDecimal("500.000"),
            initialOdometerKm = BigDecimal("9999999.9"),
            purchaseDate = today,
            colour = "C".repeat(40),
        )
        assertTrue(VehicleInputValidator.validate(valid, today) is VehicleValidationResult.Valid)
        assertTrue(VehicleInputValidator.validate(valid.copy(manufacturingYear = 1884), today) is VehicleValidationResult.Invalid)
        assertTrue(VehicleInputValidator.validate(valid.copy(manufacturingYear = 2027), today) is VehicleValidationResult.Invalid)
        assertTrue(VehicleInputValidator.validate(valid.copy(engineCapacityCc = 0), today) is VehicleValidationResult.Invalid)
        assertTrue(VehicleInputValidator.validate(valid.copy(engineCapacityCc = 20_001), today) is VehicleValidationResult.Invalid)
        assertTrue(VehicleInputValidator.validate(valid.copy(fuelCapacity = BigDecimal("0")), today) is VehicleValidationResult.Invalid)
        assertTrue(VehicleInputValidator.validate(valid.copy(fuelCapacity = BigDecimal("500.001")), today) is VehicleValidationResult.Invalid)
        assertTrue(VehicleInputValidator.validate(valid.copy(fuelCapacity = BigDecimal("1.0001")), today) is VehicleValidationResult.Invalid)
        assertTrue(VehicleInputValidator.validate(valid.copy(initialOdometerKm = BigDecimal("-0.1")), today) is VehicleValidationResult.Invalid)
        assertTrue(VehicleInputValidator.validate(valid.copy(initialOdometerKm = BigDecimal("9999999.91")), today) is VehicleValidationResult.Invalid)
        assertTrue(VehicleInputValidator.validate(valid.copy(initialOdometerKm = BigDecimal("2.01")), today) is VehicleValidationResult.Invalid)
        assertTrue(VehicleInputValidator.validate(valid.copy(purchaseDate = today.plusDays(1)), today) is VehicleValidationResult.Invalid)
    }

    @Test
    fun normalizesOptionalTextAndChecksFieldLengthsAndPrintability() {
        val source = VehicleDraft(
            vehicleType = VehicleType.CAR,
            nickname = "Car",
            manufacturer = "  Maker  ",
            registrationNumber = "  MH 01 AB 1234  ",
            insuranceProvider = "I".repeat(101),
            insurancePolicyNumber = "P".repeat(65),
            colour = " ",
        )
        val result = VehicleInputValidator.validate(source, today)
        assertTrue(result is VehicleValidationResult.Invalid)
        assertFalse((result as VehicleValidationResult.Invalid).fieldErrors.containsKey("registrationNumber"))
        val normalized = VehicleInputValidator.validate(source.copy(insuranceProvider = null, insurancePolicyNumber = null), today)
        assertEquals("Maker", (normalized as VehicleValidationResult.Valid).draft.manufacturer)
        assertEquals("MH 01 AB 1234", normalized.draft.registrationNumber)
        assertEquals(null, normalized.draft.colour)
    }

    @Test
    fun enforcesCarAndMotorcycleFuelApplicabilityAndElectricFields() {
        val base = VehicleDraft(VehicleType.CAR, "Vehicle")
        assertEquals(setOf(FuelType.PETROL, FuelType.DIESEL, FuelType.LPG, FuelType.CNG, FuelType.HYBRID, FuelType.ELECTRIC, FuelType.OTHER), VehicleInputValidator.supportedFuelTypes(VehicleType.CAR))
        assertEquals(setOf(FuelType.PETROL, FuelType.ELECTRIC, FuelType.OTHER), VehicleInputValidator.supportedFuelTypes(VehicleType.MOTORCYCLE))
        assertTrue(VehicleInputValidator.validate(base.copy(fuelType = FuelType.CNG), today) is VehicleValidationResult.Valid)
        assertTrue(VehicleInputValidator.validate(base.copy(vehicleType = VehicleType.MOTORCYCLE, fuelType = FuelType.DIESEL), today) is VehicleValidationResult.Invalid)
        assertTrue(VehicleInputValidator.validate(base.copy(vehicleType = VehicleType.MOTORCYCLE, fuelType = FuelType.HYBRID), today) is VehicleValidationResult.Invalid)
        assertTrue(VehicleInputValidator.validate(base.copy(vehicleType = VehicleType.MOTORCYCLE, transmissionType = TransmissionType.MANUAL), today) is VehicleValidationResult.Invalid)
        assertTrue(VehicleInputValidator.validate(base.copy(fuelType = FuelType.ELECTRIC, engineCapacityCc = 1), today) is VehicleValidationResult.Invalid)
        assertTrue(VehicleInputValidator.validate(base.copy(fuelType = FuelType.ELECTRIC, fuelCapacity = BigDecimal("1")), today) is VehicleValidationResult.Invalid)
        assertTrue(VehicleInputValidator.validate(base.copy(fuelType = FuelType.ELECTRIC), today) is VehicleValidationResult.Valid)
    }

    @Test
    fun validatesRegistrationAndInsuranceDatePairsButAllowsPartialOrExpiredData() {
        val base = VehicleDraft(VehicleType.CAR, "Vehicle")
        assertTrue(VehicleInputValidator.validate(base.copy(registrationDate = LocalDate.of(2020, 1, 1), registrationExpiryDate = LocalDate.of(2019, 1, 1)), today) is VehicleValidationResult.Invalid)
        assertTrue(VehicleInputValidator.validate(base.copy(insuranceStartDate = LocalDate.of(2025, 2, 1), insuranceExpiryDate = LocalDate.of(2025, 1, 1)), today) is VehicleValidationResult.Invalid)
        assertTrue(VehicleInputValidator.validate(base.copy(registrationExpiryDate = LocalDate.of(2020, 1, 1)), today) is VehicleValidationResult.Valid)
        assertTrue(VehicleInputValidator.validate(base.copy(insuranceExpiryDate = LocalDate.of(2020, 1, 1)), today) is VehicleValidationResult.Valid)
        assertTrue(VehicleInputValidator.validate(base.copy(registrationDate = today, registrationExpiryDate = today), today) is VehicleValidationResult.Valid)
    }

    @Test
    fun rejectsSensitiveIdentifierBoundsAndAcceptsSupportedCombinations() {
        val base = VehicleDraft(VehicleType.CAR, "Vehicle")
        assertTrue(VehicleInputValidator.validate(base.copy(
            registrationNumber = "R".repeat(32), insuranceProvider = "I".repeat(100), insurancePolicyNumber = "P".repeat(64),
        ), today) is VehicleValidationResult.Valid)
        val invalid = VehicleInputValidator.validate(base.copy(
            registrationNumber = "R".repeat(33), insuranceProvider = "I".repeat(101), insurancePolicyNumber = "P".repeat(65),
        ), today) as VehicleValidationResult.Invalid
        assertEquals(setOf("registrationNumber", "insuranceProvider", "insurancePolicyNumber"), invalid.fieldErrors.keys)
        assertTrue(VehicleInputValidator.validate(base.copy(registrationNumber = "bad\u0000id"), today) is VehicleValidationResult.Invalid)
        for (type in VehicleType.entries) for (fuel in FuelType.entries) {
            val result = VehicleInputValidator.validate(base.copy(vehicleType = type, fuelType = fuel), today)
            assertEquals(fuel in VehicleInputValidator.supportedFuelTypes(type), result is VehicleValidationResult.Valid)
        }
        for (transmission in TransmissionType.entries) {
            assertTrue(VehicleInputValidator.validate(base.copy(transmissionType = transmission), today) is VehicleValidationResult.Valid)
        }
    }
}
