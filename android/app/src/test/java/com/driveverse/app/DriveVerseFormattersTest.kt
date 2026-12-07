package com.driveverse.app

import com.driveverse.app.core.common.DriveVerseFormatters
import com.driveverse.app.core.common.InputValidation
import com.driveverse.app.core.datastore.AppThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class DriveVerseFormattersTest {
    @Test
    fun distanceUsesOneDecimalPlaceAndUnit() {
        assertEquals("1,234.6 km", DriveVerseFormatters.distance(1234.56, Locale.US))
    }

    @Test
    fun currencyUsesRequestedLocaleAndCurrency() {
        assertEquals("$1,250", DriveVerseFormatters.currency(1250.0, "USD", Locale.US))
    }

    @Test
    fun inputValidationRejectsBlankAndMalformedValues() {
        assertTrue(InputValidation.isNonBlank(" trip name "))
        assertFalse(InputValidation.isNonBlank("  \n"))
        assertTrue(InputValidation.isValidEmail("driver@example.com"))
        assertFalse(InputValidation.isValidEmail("driver@invalid"))
    }

    @Test
    fun themeModesHaveStableStoredNames() {
        assertEquals(listOf("SYSTEM", "LIGHT", "DARK"), AppThemeMode.entries.map { it.name })
    }
}
