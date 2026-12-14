package com.driveverse.app

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.res.Resources
import androidx.credentials.GetCredentialRequest
import androidx.credentials.GetCredentialResponse
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.driveverse.app.core.data.auth.CredentialManagerGoogleIdTokenSource
import com.driveverse.app.core.data.auth.GoogleCredentialProvider
import com.driveverse.app.core.domain.auth.AuthFailureCode
import com.driveverse.app.core.domain.auth.AuthResult
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Isolated Android runtime checks. Provider failures are simulated; no Google UI is opened. */
@RunWith(AndroidJUnit4::class)
class GoogleClientIdFallbackTest {
    @Test
    fun missingClientIdReturnsSafeFailureBeforeCredentialProvider() = runBlocking {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = object : ContextWrapper(instrumentation.targetContext) {
            override fun getPackageName(): String = "com.driveverse.test.no_google_client_id"
        }
        val provider = RecordingProvider()
        val initialUid = FirebaseAuth.getInstance().currentUser?.uid
        val result = source(context, provider).requestIdToken(detachedActivity())

        assertSafeGoogleFailure(result)
        assertEquals("Missing configuration must not invoke Credential Manager", 0, provider.calls)
        assertFirebaseSessionUnchanged(initialUid)
    }

    @Test
    fun malformedNonemptyClientIdReturnsSafeFailureBeforeCredentialProvider() = runBlocking {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = configuredContext(instrumentation.targetContext, "not-an-oauth-client-id")
        val provider = RecordingProvider()
        val initialUid = FirebaseAuth.getInstance().currentUser?.uid
        val result = source(context, provider).requestIdToken(detachedActivity())

        assertSafeGoogleFailure(result)
        assertEquals("Malformed configuration must not invoke Credential Manager", 0, provider.calls)
        assertFirebaseSessionUnchanged(initialUid)
    }

    @Test
    fun unrecognizedClientIdProviderConfigurationErrorIsHandledWithoutDisclosure() = runBlocking {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val syntheticClientId = "123456789012-unrecognized.apps.googleusercontent.com"
        val syntheticProviderMessage = "synthetic provider configuration failure"
        val context = configuredContext(instrumentation.targetContext, syntheticClientId)
        val provider = RecordingProvider(
            failure = GetCredentialProviderConfigurationException(syntheticProviderMessage),
        )
        val initialUid = FirebaseAuth.getInstance().currentUser?.uid
        val result = source(context, provider).requestIdToken(detachedActivity())

        assertSafeGoogleFailure(result)
        assertEquals("The isolated provider must receive exactly one request", 1, provider.calls)
        assertEquals(
            "Google sign-in is unavailable in this build.",
            com.driveverse.app.core.data.auth.AuthFailureMessages.message(AuthFailureCode.GOOGLE_SIGN_IN_UNAVAILABLE),
        )
        assertFirebaseSessionUnchanged(initialUid)
    }

    private fun source(context: Context, provider: RecordingProvider) =
        CredentialManagerGoogleIdTokenSource(context, provider)

    private fun configuredContext(base: Context, clientId: String): Context {
        val resources = ClientIdResources(base, clientId)
        return object : ContextWrapper(base) {
            override fun getResources(): Resources = resources
        }
    }

    private fun detachedActivity(): Activity {
        var activity: Activity? = null
        InstrumentationRegistry.getInstrumentation().runOnMainSync { activity = Activity() }
        return requireNotNull(activity)
    }

    private fun assertSafeGoogleFailure(result: AuthResult<String>) {
        assertTrue("Google configuration/provider failure must remain recoverable", result is AuthResult.Failure)
        assertEquals(AuthFailureCode.GOOGLE_SIGN_IN_UNAVAILABLE, (result as AuthResult.Failure).error.code)
    }

    private fun assertFirebaseSessionUnchanged(initialUid: String?) {
        assertTrue("The isolated Google failure must not create or replace a Firebase session", initialUid == FirebaseAuth.getInstance().currentUser?.uid)
    }

    private class RecordingProvider(
        private val failure: Exception? = null,
    ) : GoogleCredentialProvider {
        var calls: Int = 0

        override suspend fun getCredential(activity: Activity, request: GetCredentialRequest): GetCredentialResponse {
            calls += 1
            throw requireNotNull(failure) { "The isolated test provider never returns credentials" }
        }

        override suspend fun clearCredentialState() = Unit
    }

    private class ClientIdResources(
        private val base: Context,
        private val clientId: String,
    ) : Resources(base.assets, base.resources.displayMetrics, base.resources.configuration) {
        override fun getIdentifier(name: String, defType: String, defPackage: String): Int =
            if (name == WEB_CLIENT_ID_RESOURCE && defType == "string" && defPackage == base.packageName) {
                TEST_RESOURCE_ID
            } else {
                super.getIdentifier(name, defType, defPackage)
            }

        override fun getString(id: Int): String = if (id == TEST_RESOURCE_ID) clientId else super.getString(id)

        private companion object {
            const val WEB_CLIENT_ID_RESOURCE = "default_web_client_id"
            const val TEST_RESOURCE_ID = 0x7f0fffee
        }
    }
}
