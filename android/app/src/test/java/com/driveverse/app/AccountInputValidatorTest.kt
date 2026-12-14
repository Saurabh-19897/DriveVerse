package com.driveverse.app

import com.driveverse.app.core.domain.account.AccountInputValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AccountInputValidatorTest {
    @Test
    fun emailIsTrimmedAndBounded() {
        assertTrue(AccountInputValidator.validEmail("  driver@example.test "))
        assertEquals("driver@example.test", AccountInputValidator.normalizeEmail(" Driver@Example.Test "))
        assertFalse(AccountInputValidator.validEmail("no-at-sign"))
        assertFalse(AccountInputValidator.validEmail("driver @example.test"))
        assertFalse(AccountInputValidator.validEmail("a".repeat(250) + "@example.test"))
    }

    @Test
    fun passwordLengthCoversMinimumAndMaximum() {
        assertFalse(AccountInputValidator.validPassword("short7"))
        assertTrue(AccountInputValidator.validPassword("12345678"))
        assertTrue(AccountInputValidator.validPassword("p".repeat(128)))
        assertFalse(AccountInputValidator.validPassword("p".repeat(129)))
    }

    @Test
    fun displayNamesAreTrimmedAndRejectControlCharacters() {
        assertEquals("Sam Driver", AccountInputValidator.normalizeDisplayName("  Sam Driver  "))
        assertNull(AccountInputValidator.normalizeDisplayName("  "))
        assertNull(AccountInputValidator.normalizeDisplayName("A\nB"))
        assertNull(AccountInputValidator.normalizeDisplayName("n".repeat(61)))
    }

    @Test
    fun phoneNumbersNormalizeAllowedSeparatorsAndEnforceBounds() {
        assertEquals("+919876543210", AccountInputValidator.normalizePhoneNumber("+91 (98765) 43210"))
        assertEquals("1234567", AccountInputValidator.normalizePhoneNumber("123-4567"))
        assertNull(AccountInputValidator.normalizePhoneNumber("12345"))
        assertNull(AccountInputValidator.normalizePhoneNumber("++1234567"))
        assertNull(AccountInputValidator.normalizePhoneNumber("1234567x"))
    }

    @Test
    fun relationshipIsOptionalAndBounded() {
        assertNull(AccountInputValidator.normalizeRelationship("   "))
        assertEquals("Sibling", AccountInputValidator.normalizeRelationship("Sibling"))
        assertNull(AccountInputValidator.normalizeRelationship("R".repeat(41)))
    }
}
