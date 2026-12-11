package com.driveverse.app.core.data.auth

import android.app.Activity
import android.content.Context
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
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

@Singleton
class CredentialManagerGoogleIdTokenSource @Inject constructor(
    @ApplicationContext private val context: Context,
) : GoogleIdTokenSource {
    override suspend fun requestIdToken(activity: Activity): AuthResult<String> {
        val webClientId = runCatching {
            val id = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
            if (id == 0) null else context.getString(id)
        }.getOrNull()?.takeIf(String::isNotBlank)
            ?: return AuthResult.Failure(AuthFailure(AuthFailureCode.GOOGLE_SIGN_IN_UNAVAILABLE))

        return try {
            val option = GetGoogleIdOption.Builder()
                .setServerClientId(webClientId)
                .setFilterByAuthorizedAccounts(false)
                .setAutoSelectEnabled(false)
                .build()
            val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
            val result = CredentialManager.create(context).getCredential(activity, request)
            val credential = GoogleIdTokenCredential.createFrom(result.credential.data)
            AuthResult.Success(credential.idToken)
        } catch (error: CancellationException) {
            throw error
        } catch (error: androidx.credentials.exceptions.GetCredentialCancellationException) {
            AuthResult.Failure(AuthFailure(AuthFailureCode.GOOGLE_SIGN_IN_CANCELLED))
        } catch (_: Exception) {
            AuthResult.Failure(AuthFailure(AuthFailureCode.GOOGLE_SIGN_IN_UNAVAILABLE))
        }
    }

    override suspend fun clearCredentialState(): AuthResult<Unit> = try {
        CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
        AuthResult.Success(Unit)
    } catch (_: Exception) {
        AuthResult.Failure(AuthFailure(AuthFailureCode.GOOGLE_SIGN_IN_UNAVAILABLE))
    }
}
