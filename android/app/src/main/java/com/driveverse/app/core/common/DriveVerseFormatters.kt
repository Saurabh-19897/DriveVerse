package com.driveverse.app.core.common

import java.text.NumberFormat
import java.util.Locale

object DriveVerseFormatters {
    fun distance(kilometers: Double, locale: Locale = Locale.getDefault()): String {
        val format = NumberFormat.getNumberInstance(locale).apply { maximumFractionDigits = 1 }
        return "${format.format(kilometers)} km"
    }

    fun currency(amount: Double, currencyCode: String, locale: Locale = Locale.getDefault()): String =
        NumberFormat.getCurrencyInstance(locale).apply {
            this.currency = java.util.Currency.getInstance(currencyCode)
            maximumFractionDigits = 0
        }.format(amount)
}

object InputValidation {
    fun isNonBlank(value: String): Boolean = value.isNotBlank()

    fun isValidEmail(value: String): Boolean =
        EMAIL_PATTERN.matches(value.trim())

    private val EMAIL_PATTERN = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
}
