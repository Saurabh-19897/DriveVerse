package com.driveverse.app.core.data.auth

import com.driveverse.app.core.domain.auth.AuthFailure
import com.driveverse.app.core.domain.auth.AuthFailureCode
import com.driveverse.app.core.domain.auth.AuthRepository
import com.driveverse.app.core.domain.auth.AuthResult
import com.driveverse.app.core.domain.auth.AuthSession
import com.driveverse.app.core.domain.auth.AuthUser
import com.driveverse.app.core.domain.auth.GoogleIdTokenSource
import com.driveverse.app.core.domain.auth.SupabaseIdentityClaimProvisioner
import com.driveverse.app.core.data.notifications.DeviceTokenRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirebaseAuthRepository @Inject constructor(
    private val firebaseAuth: FirebaseAuth?,
    private val googleIdTokenSource: GoogleIdTokenSource,
    private val identityClaimProvisioner: SupabaseIdentityClaimProvisioner,
    private val deviceTokenRepository: DeviceTokenRepository,
) : AuthRepository {
    override val authState: Flow<AuthUser?> = callbackFlow {
        val auth = firebaseAuth
        if (auth == null) {
            trySend(null)
            close()
            return@callbackFlow
        }
        val authListener = FirebaseAuth.AuthStateListener { trySend(it.currentUser?.toDomain()) }
        val tokenListener = FirebaseAuth.IdTokenListener { trySend(it.currentUser?.toDomain()) }
        auth.addAuthStateListener(authListener)
        auth.addIdTokenListener(tokenListener)
        awaitClose {
            auth.removeAuthStateListener(authListener)
            auth.removeIdTokenListener(tokenListener)
        }
    }

    override fun currentUser(): AuthUser? = firebaseAuth?.currentUser?.toDomain()

    override suspend fun idToken(forceRefresh: Boolean): AuthResult<String> {
        val user = firebaseAuth?.currentUser ?: return failure(AuthFailureCode.CONFIGURATION_MISSING)
        return try {
            AuthResult.Success(requireNotNull(user.getIdToken(forceRefresh).await().token))
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            AuthResult.Failure(AuthFailure(AuthErrorMapper.map(error)))
        }
    }

    override suspend fun signInWithEmail(email: String, password: String): AuthResult<AuthSession> {
        val auth = firebaseAuth ?: return failure(AuthFailureCode.CONFIGURATION_MISSING)
        return try {
            val user = auth.signInWithEmailAndPassword(email.trim(), password).await().user
                ?: return failure(AuthFailureCode.UNKNOWN)
            AuthResult.Success(user.toSession())
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            AuthResult.Failure(AuthFailure(AuthErrorMapper.map(error)))
        }
    }

    override suspend fun registerWithEmail(
        email: String,
        password: String,
        displayName: String,
    ): AuthResult<AuthSession> {
        val auth = firebaseAuth ?: return failure(AuthFailureCode.CONFIGURATION_MISSING)
        return try {
            val user = auth.createUserWithEmailAndPassword(email.trim(), password).await().user
                ?: return failure(AuthFailureCode.UNKNOWN)
            val verificationSent = try {
                user.updateProfile(
                    com.google.firebase.auth.UserProfileChangeRequest.Builder()
                        .setDisplayName(displayName.trim())
                        .build(),
                ).await()
                user.sendEmailVerification().await()
                true
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                false
            }
            AuthResult.Success(user.toSession(emailVerificationSent = verificationSent))
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            AuthResult.Failure(AuthFailure(AuthErrorMapper.map(error)))
        }
    }

    override suspend fun signInWithGoogleIdToken(idToken: String): AuthResult<AuthSession> {
        val auth = firebaseAuth ?: return failure(AuthFailureCode.CONFIGURATION_MISSING)
        if (idToken.isBlank()) return failure(AuthFailureCode.GOOGLE_SIGN_IN_UNAVAILABLE)
        return try {
            val credential = GoogleAuthProvider.getCredential(idToken, null)
            val user = auth.signInWithCredential(credential).await().user
                ?: return failure(AuthFailureCode.UNKNOWN)
            AuthResult.Success(user.toSession())
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            AuthResult.Failure(AuthFailure(AuthErrorMapper.map(error)))
        }
    }

    override suspend fun requestPasswordReset(email: String): AuthResult<Unit> {
        val auth = firebaseAuth ?: return failure(AuthFailureCode.CONFIGURATION_MISSING)
        return try {
            auth.sendPasswordResetEmail(email.trim()).await()
            AuthResult.Success(Unit)
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            AuthResult.Failure(AuthFailure(AuthErrorMapper.map(error)))
        }
    }

    override suspend fun sendEmailVerification(): AuthResult<Unit> {
        val user = firebaseAuth?.currentUser ?: return failure(AuthFailureCode.CONFIGURATION_MISSING)
        return try {
            user.sendEmailVerification().await()
            AuthResult.Success(Unit)
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            AuthResult.Failure(AuthFailure(AuthErrorMapper.map(error)))
        }
    }

    override suspend fun reloadCurrentUser(): AuthResult<AuthUser> {
        val auth = firebaseAuth ?: return failure(AuthFailureCode.CONFIGURATION_MISSING)
        val user = auth.currentUser ?: return failure(AuthFailureCode.CONFIGURATION_MISSING)
        return try {
            user.reload().await()
            val refreshedUser = auth.currentUser?.toDomain() ?: return failure(AuthFailureCode.CONFIGURATION_MISSING)
            AuthResult.Success(refreshedUser)
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            AuthResult.Failure(AuthFailure(AuthErrorMapper.map(error)))
        }
    }

    override suspend fun reauthenticateWithPassword(password: String): AuthResult<Unit> {
        val user = firebaseAuth?.currentUser ?: return failure(AuthFailureCode.CONFIGURATION_MISSING)
        val email = user.email ?: return failure(AuthFailureCode.INVALID_CREDENTIALS)
        return try {
            user.reauthenticate(EmailAuthProvider.getCredential(email, password)).await()
            AuthResult.Success(Unit)
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            AuthResult.Failure(AuthFailure(AuthErrorMapper.map(error)))
        }
    }

    override suspend fun reauthenticateWithGoogleIdToken(idToken: String): AuthResult<Unit> {
        val user = firebaseAuth?.currentUser ?: return failure(AuthFailureCode.CONFIGURATION_MISSING)
        if (idToken.isBlank()) return failure(AuthFailureCode.GOOGLE_SIGN_IN_UNAVAILABLE)
        return try {
            val credential = GoogleAuthProvider.getCredential(idToken, null)
            user.reauthenticate(credential).await()
            AuthResult.Success(Unit)
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            AuthResult.Failure(AuthFailure(AuthErrorMapper.map(error)))
        }
    }

    override suspend fun deleteCurrentUser(): AuthResult<Unit> {
        val user = firebaseAuth?.currentUser ?: return failure(AuthFailureCode.CONFIGURATION_MISSING)
        return try {
            user.delete().await()
            // The deletion coordinator must record the identity deletion before any
            // further suspension, so it can recover local cleanup after a restart.
            AuthResult.Success(Unit)
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            AuthResult.Failure(AuthFailure(AuthErrorMapper.map(error)))
        }
    }

    override suspend fun signOut(): AuthResult<Unit> {
        val auth = firebaseAuth ?: return failure(AuthFailureCode.CONFIGURATION_MISSING)
        return try {
            deviceTokenRepository.unregisterCurrentDeviceToken()
            auth.signOut()
            googleIdTokenSource.clearCredentialState()
            AuthResult.Success(Unit)
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            AuthResult.Failure(AuthFailure(AuthErrorMapper.map(error)))
        }
    }

    private suspend fun com.google.firebase.auth.FirebaseUser.toSession(
        emailVerificationSent: Boolean? = null,
    ): AuthSession {
        val token = getIdToken(false).await().token
        val roleReady = token?.let {
            try {
                identityClaimProvisioner.provisionForCurrentUser(it)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                false
            }
        } ?: false
        if (roleReady) getIdToken(true).await()
        deviceTokenRepository.refreshCurrentDeviceToken()
        return AuthSession(toDomain(), roleReady, emailVerificationSent)
    }

    private fun com.google.firebase.auth.FirebaseUser.toDomain() = AuthUser(
        uid = uid,
        email = email,
        displayName = displayName,
        emailVerified = isEmailVerified,
        providerIds = providerData.mapNotNull { it.providerId.takeIf(String::isNotBlank) }.toSet(),
    )

    private fun <T> failure(code: AuthFailureCode): AuthResult<T> =
        AuthResult.Failure(AuthFailure(code))
}

internal object AuthErrorMapper {
    fun map(error: Throwable): AuthFailureCode = mapCode((error as? FirebaseAuthException)?.errorCode)

    internal fun mapCode(errorCode: String?): AuthFailureCode = when (errorCode) {
        "ERROR_INVALID_EMAIL" -> AuthFailureCode.INVALID_EMAIL
        "ERROR_EMAIL_ALREADY_IN_USE" -> AuthFailureCode.EMAIL_ALREADY_IN_USE
        "ERROR_WRONG_PASSWORD", "ERROR_USER_NOT_FOUND", "ERROR_INVALID_CREDENTIAL" ->
            AuthFailureCode.INVALID_CREDENTIALS
        "ERROR_WEAK_PASSWORD" -> AuthFailureCode.WEAK_PASSWORD
        "ERROR_REQUIRES_RECENT_LOGIN" -> AuthFailureCode.REAUTHENTICATION_REQUIRED
        "ERROR_USER_DISABLED" -> AuthFailureCode.USER_DISABLED
        "ERROR_TOO_MANY_REQUESTS" -> AuthFailureCode.TOO_MANY_REQUESTS
        "ERROR_NETWORK_REQUEST_FAILED" -> AuthFailureCode.NETWORK_UNAVAILABLE
        "ERROR_CREDENTIAL_ALREADY_IN_USE", "ERROR_ACCOUNT_EXISTS_WITH_DIFFERENT_CREDENTIAL" ->
            AuthFailureCode.INVALID_CREDENTIALS
        else -> AuthFailureCode.UNKNOWN
    }
}
