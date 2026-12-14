package com.driveverse.app.core.data.auth

import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import com.driveverse.app.core.domain.auth.AuthFailure
import com.driveverse.app.core.domain.auth.AuthFailureCode
import com.driveverse.app.core.domain.auth.AuthRepository
import com.driveverse.app.core.domain.auth.AuthResult
import com.driveverse.app.core.domain.auth.AuthSession
import com.driveverse.app.core.domain.auth.AuthUser
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GoogleSignInSupportTest {
    @Test
    fun invalidClientIdShapesAreRejectedWithoutRetainingThem() {
        listOf(null, "", "   ", "not-an-oauth-client-id", "client@example.com").forEach { input ->
            assertNull(validatedGoogleWebClientId(input))
        }
        val expected = "123456789012.apps.googleusercontent.com"
        assertEquals(expected, validatedGoogleWebClientId(" $expected "))
    }

    @Test
    fun malformedIdSkipsProviderAndUnrecognizedIdConfigurationErrorMapsToSafeFailure() = runBlocking {
        var providerCalls = 0
        val malformed = requestGoogleIdTokenResult("not-an-oauth-client-id") {
            providerCalls += 1
            "synthetic-token"
        }
        assertEquals(AuthFailureCode.GOOGLE_SIGN_IN_UNAVAILABLE, (malformed as AuthResult.Failure).error.code)
        assertEquals("Malformed configuration must not invoke the provider", 0, providerCalls)

        val syntheticClientId = "123456789012-unrecognized.apps.googleusercontent.com"
        val syntheticProviderMessage = "synthetic provider configuration failure"
        val unrecognized = requestGoogleIdTokenResult(syntheticClientId) { receivedClientId ->
            providerCalls += 1
            assertEquals(syntheticClientId, receivedClientId)
            throw GetCredentialProviderConfigurationException(syntheticProviderMessage)
        }
        assertEquals(AuthFailureCode.GOOGLE_SIGN_IN_UNAVAILABLE, (unrecognized as AuthResult.Failure).error.code)
        assertEquals("The simulated provider failure must be handled", 1, providerCalls)
        val message = AuthFailureMessages.message(unrecognized.error.code)
        assertEquals("Google sign-in is unavailable in this build.", message)
        assertTrue(!message.contains(syntheticClientId))
        assertTrue(!message.contains(syntheticProviderMessage))
    }

    @Test
    fun providerFailureSkipsFirebaseGoogleExchangeAndEmailSignInRemainsAvailable() = runBlocking {
        val repository = FakeAuthRepository()
        val failure = AuthResult.Failure(AuthFailure(AuthFailureCode.GOOGLE_SIGN_IN_UNAVAILABLE))

        val result = exchangeGoogleIdTokenResult(failure, repository)

        assertEquals(AuthFailureCode.GOOGLE_SIGN_IN_UNAVAILABLE, (result as AuthResult.Failure).error.code)
        assertEquals(0, repository.googleSignInCalls)
        assertNull(repository.currentUser())
        val message = AuthFailureMessages.message(failure.error.code)
        assertEquals("Google sign-in is unavailable in this build.", message)
        assertTrue(!message.contains(SYNTHETIC_CLIENT_ID))
        assertTrue(!message.contains(SYNTHETIC_PROVIDER_ERROR))

        val emailResult = repository.signInWithEmail("qa@example.test", "synthetic-password")
        assertTrue("Email/password sign-in remains available", emailResult is AuthResult.Success)
        assertEquals(1, repository.emailSignInCalls)
    }

    private class FakeAuthRepository : AuthRepository {
        private val state = MutableStateFlow<AuthUser?>(null)
        override val authState: Flow<AuthUser?> = state
        var emailSignInCalls = 0
        var googleSignInCalls = 0

        override fun currentUser(): AuthUser? = state.value
        override suspend fun idToken(forceRefresh: Boolean): AuthResult<String> = AuthResult.Success("synthetic-id-token")
        override suspend fun registerWithEmail(email: String, password: String, displayName: String): AuthResult<AuthSession> =
            AuthResult.Failure(AuthFailure(AuthFailureCode.UNKNOWN))
        override suspend fun signInWithEmail(email: String, password: String): AuthResult<AuthSession> {
            emailSignInCalls += 1
            val user = AuthUser("synthetic-uid", email, "QA", true, setOf("password"))
            state.value = user
            return AuthResult.Success(AuthSession(user, supabaseRoleClaimReady = false))
        }
        override suspend fun signInWithGoogleIdToken(idToken: String): AuthResult<AuthSession> {
            googleSignInCalls += 1
            return AuthResult.Failure(AuthFailure(AuthFailureCode.UNKNOWN))
        }
        override suspend fun requestPasswordReset(email: String): AuthResult<Unit> = AuthResult.Success(Unit)
        override suspend fun sendEmailVerification(): AuthResult<Unit> = AuthResult.Success(Unit)
        override suspend fun reloadCurrentUser(): AuthResult<AuthUser> =
            state.value?.let { AuthResult.Success(it) } ?: AuthResult.Failure(AuthFailure(AuthFailureCode.UNKNOWN))
        override suspend fun reauthenticateWithPassword(password: String): AuthResult<Unit> = AuthResult.Success(Unit)
        override suspend fun reauthenticateWithGoogleIdToken(idToken: String): AuthResult<Unit> = AuthResult.Success(Unit)
        override suspend fun deleteCurrentUser(): AuthResult<Unit> = AuthResult.Success(Unit)
        override suspend fun signOut(): AuthResult<Unit> {
            state.value = null
            return AuthResult.Success(Unit)
        }
    }

    private companion object {
        const val SYNTHETIC_CLIENT_ID = "123456789012-unrecognized.apps.googleusercontent.com"
        const val SYNTHETIC_PROVIDER_ERROR = "synthetic provider configuration failure"
    }
}
