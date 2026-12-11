package com.driveverse.app

import com.driveverse.app.core.integration.supabase.validationOnlyNotificationPayload
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TestNotificationRequestTest {
    @Test
    fun validationPayloadContainsOnlyTheValidationFlag() {
        val payload = validationOnlyNotificationPayload()

        assertEquals(setOf("validate_only"), payload.keys().asSequence().toSet())
        assertTrue(payload.getBoolean("validate_only"))
    }
}
