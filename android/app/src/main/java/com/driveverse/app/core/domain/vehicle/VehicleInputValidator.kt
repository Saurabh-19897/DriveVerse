package com.driveverse.app.core.domain.vehicle

import java.math.BigDecimal
import java.time.LocalDate

object VehicleInputValidator {
    fun validate(draft: VehicleDraft, today: LocalDate = LocalDate.now()): VehicleValidationResult {
        val errors = linkedMapOf<String, String>()
        val type = draft.vehicleType
        if (type == null) errors["vehicleType"] = "Choose a vehicle type."

        val nickname = requiredText(draft.nickname, 60)
        if (nickname == null) errors["nickname"] = "Enter a nickname (up to 60 characters)."

        val manufacturer = optionalText(draft.manufacturer, "manufacturer", 80, errors)
        val model = optionalText(draft.model, "model", 80, errors)
        val variant = optionalText(draft.variant, "variant", 80, errors)
        val registrationNumber = optionalText(draft.registrationNumber, "registrationNumber", 32, errors)
        val insuranceProvider = optionalText(draft.insuranceProvider, "insuranceProvider", 100, errors)
        val insurancePolicyNumber = optionalText(draft.insurancePolicyNumber, "insurancePolicyNumber", 64, errors)
        val pucNumber = optionalText(draft.pucNumber, "pucNumber", 64, errors)
        val colour = optionalText(draft.colour, "colour", 40, errors)

        draft.manufacturingYear?.let {
            if (it !in 1885..today.year) errors["manufacturingYear"] = "Enter a year from 1885 through ${today.year}."
        }
        draft.engineCapacityCc?.let {
            if (it !in 1..20_000) errors["engineCapacityCc"] = "Engine capacity must be between 1 and 20,000 cm³."
        }
        draft.fuelCapacity?.let {
            if (it <= BigDecimal.ZERO || it > BigDecimal("500") || it.scale().coerceAtLeast(0) > 3) {
                errors["fuelCapacity"] = "Fuel capacity must be greater than 0 and no more than 500 units, to 3 decimal places."
            }
        }
        draft.initialOdometerKm?.let {
            if (it < BigDecimal.ZERO || it > BigDecimal("9999999.9") || it.stripTrailingZeros().scale().coerceAtLeast(0) > 1) {
                errors["initialOdometerKm"] = "Odometer must be 0–9,999,999.9 km to 0.1 km precision."
            }
        }
        draft.purchaseDate?.let {
            if (it.isAfter(today)) errors["purchaseDate"] = "Purchase date cannot be in the future."
        }
        if (draft.registrationDate != null && draft.registrationExpiryDate != null && draft.registrationDate.isAfter(draft.registrationExpiryDate)) {
            errors["registrationExpiryDate"] = "Expiry cannot be before registration date."
        }
        if (draft.insuranceStartDate != null && draft.insuranceExpiryDate != null && draft.insuranceStartDate.isAfter(draft.insuranceExpiryDate)) {
            errors["insuranceExpiryDate"] = "Expiry cannot be before insurance start date."
        }
        if (draft.pucIssueDate != null && draft.pucExpiryDate != null && draft.pucIssueDate > draft.pucExpiryDate) {
            errors["pucExpiryDate"] = "Expiry cannot be before the PUC issue date."
        }

        if (type != null && draft.fuelType != null && draft.fuelType !in supportedFuelTypes(type)) {
            errors["fuelType"] = "This fuel type is not available for the selected vehicle."
        }
        if (draft.fuelType == FuelType.ELECTRIC) {
            if (draft.engineCapacityCc != null) errors["engineCapacityCc"] = "Engine capacity is not applicable to electric vehicles."
            if (draft.fuelCapacity != null) errors["fuelCapacity"] = "Fuel tank capacity is not applicable to electric vehicles."
        }
        if (type == VehicleType.MOTORCYCLE && draft.transmissionType != null) {
            errors["transmissionType"] = "Transmission type is only available for cars."
        }

        if (errors.isNotEmpty() || type == null || nickname == null) return VehicleValidationResult.Invalid(errors)
        return VehicleValidationResult.Valid(
            draft.copy(
                vehicleType = type,
                nickname = nickname,
                manufacturer = manufacturer,
                model = model,
                variant = variant,
                registrationNumber = registrationNumber,
                insuranceProvider = insuranceProvider,
                insurancePolicyNumber = insurancePolicyNumber,
                pucNumber = pucNumber,
                colour = colour,
            ),
        )
    }

    fun supportedFuelTypes(type: VehicleType): Set<FuelType> = when (type) {
        VehicleType.CAR -> setOf(FuelType.PETROL, FuelType.DIESEL, FuelType.LPG, FuelType.CNG, FuelType.HYBRID, FuelType.ELECTRIC, FuelType.OTHER)
        VehicleType.MOTORCYCLE -> setOf(FuelType.PETROL, FuelType.ELECTRIC, FuelType.OTHER)
    }

    private fun requiredText(value: String, maxLength: Int): String? {
        val trimmed = value.trim()
        return trimmed.takeIf { it.isNotEmpty() && it.length <= maxLength && it.none(Char::isISOControl) }
    }

    private fun optionalText(
        value: String?,
        field: String,
        maxLength: Int,
        errors: MutableMap<String, String>,
    ): String? {
        val trimmed = value?.trim()?.takeIf(String::isNotEmpty) ?: return null
        if (trimmed.length > maxLength || trimmed.any(Char::isISOControl)) {
            errors[field] = "Enter no more than $maxLength printable characters."
            return null
        }
        return trimmed
    }
}
