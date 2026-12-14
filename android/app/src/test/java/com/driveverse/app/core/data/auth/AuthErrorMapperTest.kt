package com.driveverse.app.core.data.auth

import com.driveverse.app.core.domain.auth.AuthFailureCode
import org.junit.Assert.assertEquals
import org.junit.Test

class AuthErrorMapperTest {
    @Test
    fun mapsSafeFirebaseFailureCategories() {
        assertEquals(AuthFailureCode.INVALID_EMAIL, AuthErrorMapper.mapCode("ERROR_INVALID_EMAIL"))
        assertEquals(AuthFailureCode.EMAIL_ALREADY_IN_USE, AuthErrorMapper.mapCode("ERROR_EMAIL_ALREADY_IN_USE"))
        assertEquals(AuthFailureCode.REAUTHENTICATION_REQUIRED, AuthErrorMapper.mapCode("ERROR_REQUIRES_RECENT_LOGIN"))
        assertEquals(AuthFailureCode.TOO_MANY_REQUESTS, AuthErrorMapper.mapCode("ERROR_TOO_MANY_REQUESTS"))
        assertEquals(AuthFailureCode.UNKNOWN, AuthErrorMapper.mapCode("ERROR_UNRECOGNIZED"))
        assertEquals(AuthFailureCode.UNKNOWN, AuthErrorMapper.mapCode(null))
    }
}
