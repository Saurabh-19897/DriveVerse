package com.driveverse.app.core.data.auth

import com.driveverse.app.core.common.CloudConfigurationProvider
import com.driveverse.app.core.domain.auth.SupabaseIdentityClaimProvisioner
import com.driveverse.app.core.integration.supabase.EdgeFunctionClient
import kotlinx.coroutines.CancellationException
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SupabaseRoleClaimProvisioner @Inject constructor(
    private val cloudConfigurationProvider: CloudConfigurationProvider,
    private val edgeFunctionClient: EdgeFunctionClient,
) : SupabaseIdentityClaimProvisioner {
    override suspend fun provisionForCurrentUser(firebaseIdToken: String): Boolean {
        if (!cloudConfigurationProvider.value.supabaseConfigured) return false
        return try {
            val response = edgeFunctionClient.postJson(
                functionName = "provision-firebase-role",
                firebaseIdToken = firebaseIdToken,
                payload = JSONObject(),
            )
            response.isSuccessful && response.jsonOrNull()?.optBoolean("ready") == true
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            false
        }
    }
}
