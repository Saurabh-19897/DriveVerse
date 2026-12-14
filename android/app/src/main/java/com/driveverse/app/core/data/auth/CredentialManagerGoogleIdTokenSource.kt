package com.driveverse.app.core.data.auth

import android.app.Activity
import android.content.Context
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.GetCredentialResponse
import com.driveverse.app.core.domain.auth.AuthFailure
import com.driveverse.app.core.domain.auth.AuthFailureCode
import com.driveverse.app.core.domain.auth.AuthResult
import com.driveverse.app.core.domain.auth.GoogleIdTokenSource
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import kotlinx.coroutines.CancellationException
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

interface GoogleCredentialProvider {
    suspend fun getCredential(activity: Activity, request: GetCredentialRequest): GetCredentialResponse
    suspend fun clearCredentialState()
}

@Singleton
class AndroidGoogleCredentialProvider @Inject constructor(
    @ApplicationContext private val context: Context,
) : GoogleCredentialProvider {
    override suspend fun getCredential(activity: Activity, request: GetCredentialRequest): GetCredentialResponse =
        CredentialManager.create(context).getCredential(activity, request)

    override suspend fun clearCredentialState() {
        CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
    }
}

@Singleton
class CredentialManagerGoogleIdTokenSource @Inject constructor(
    @ApplicationContext private val context: Context,
    private val credentialProvider: GoogleCredentialProvider,
) : GoogleIdTokenSource {
    override suspend fun requestIdToken(activity: Activity): AuthResult<String> = requestGoogleIdTokenResult(
        runCatching {
            val id = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
            if (id == 0) null else context.getString(id)
        }.getOrNull(),
    ) { webClientId ->
            val option = GetGoogleIdOption.Builder()
                .setServerClientId(webClientId)
                .setFilterByAuthorizedAccounts(false)
                .setAutoSelectEnabled(false)
                .build()
            val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
            val result = credentialProvider.getCredential(activity, request)
            GoogleIdTokenCredential.createFrom(result.credential.data).idToken
    }

    override suspend fun clearCredentialState(): AuthResult<Unit> = try {
        credentialProvider.clearCredentialState()
        AuthResult.Success(Unit)
    } catch (_: Exception) {
        AuthResult.Failure(AuthFailure(AuthFailureCode.GOOGLE_SIGN_IN_UNAVAILABLE))
    }
}

internal fun validatedGoogleWebClientId(value: String?): String? = value
    ?.trim()
    ?.takeIf { it.matches(GOOGLE_WEB_CLIENT_ID_PATTERN) }

private val GOOGLE_WEB_CLIENT_ID_PATTERN = Regex("^[A-Za-z0-9._-]+\\.apps\\.googleusercontent\\.com$")

/** Shared error boundary so provider configuration failures can be tested without invoking Google UI. */
internal suspend fun requestGoogleIdTokenResult(
    clientId: String?,
    request: suspend (validatedClientId: String) -> String,
): AuthResult<String> {
    val validatedClientId = validatedGoogleWebClientId(clientId)
        ?: return AuthResult.Failure(AuthFailure(AuthFailureCode.GOOGLE_SIGN_IN_UNAVAILABLE))
    return try {
        AuthResult.Success(request(validatedClientId))
    } catch (error: CancellationException) {
        throw error
    } catch (_: androidx.credentials.exceptions.GetCredentialCancellationException) {
        AuthResult.Failure(AuthFailure(AuthFailureCode.GOOGLE_SIGN_IN_CANCELLED))
    } catch (_: Exception) {
        AuthResult.Failure(AuthFailure(AuthFailureCode.GOOGLE_SIGN_IN_UNAVAILABLE))
    }
}
