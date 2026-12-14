package com.driveverse.app.core.domain.auth

import kotlinx.coroutines.flow.Flow

data class AuthUser(
    val uid: String,
    val email: String?,
    val displayName: String?,
    val emailVerified: Boolean,
    val providerIds: Set<String>,
)

data class AuthSession(
    val user: AuthUser,
    /** False means optional Supabase access is not provisioned; Firebase sign-in still succeeded. */
    val supabaseRoleClaimReady: Boolean,
    val emailVerificationSent: Boolean? = null,
)

enum class AuthFailureCode {
    CONFIGURATION_MISSING,
    INVALID_CREDENTIALS,
    INVALID_EMAIL,
    WEAK_PASSWORD,
    EMAIL_ALREADY_IN_USE,
    REAUTHENTICATION_REQUIRED,
    USER_DISABLED,
    TOO_MANY_REQUESTS,
    NETWORK_UNAVAILABLE,
    GOOGLE_SIGN_IN_CANCELLED,
    GOOGLE_SIGN_IN_UNAVAILABLE,
    UNKNOWN,
}

data class AuthFailure(val code: AuthFailureCode)

sealed interface AuthResult<out T> {
    data class Success<T>(val value: T) : AuthResult<T>
    data class Failure(val error: AuthFailure) : AuthResult<Nothing>
}

interface AuthRepository {
    val authState: Flow<AuthUser?>
    fun currentUser(): AuthUser?
    suspend fun idToken(forceRefresh: Boolean = false): AuthResult<String>
    suspend fun registerWithEmail(email: String, password: String, displayName: String): AuthResult<AuthSession>
    suspend fun signInWithEmail(email: String, password: String): AuthResult<AuthSession>
    suspend fun signInWithGoogleIdToken(idToken: String): AuthResult<AuthSession>
    suspend fun requestPasswordReset(email: String): AuthResult<Unit>
    suspend fun sendEmailVerification(): AuthResult<Unit>
    suspend fun reloadCurrentUser(): AuthResult<AuthUser>
    suspend fun reauthenticateWithPassword(password: String): AuthResult<Unit>
    suspend fun reauthenticateWithGoogleIdToken(idToken: String): AuthResult<Unit>
    suspend fun deleteCurrentUser(): AuthResult<Unit>
    suspend fun signOut(): AuthResult<Unit>
}

interface GoogleIdTokenSource {
    suspend fun requestIdToken(activity: android.app.Activity): AuthResult<String>
    suspend fun clearCredentialState(): AuthResult<Unit>
}

interface SupabaseIdentityClaimProvisioner {
    /** Requests a server-side, self-only assignment of the low-privilege Supabase role claim. */
    suspend fun provisionForCurrentUser(firebaseIdToken: String): Boolean
}
