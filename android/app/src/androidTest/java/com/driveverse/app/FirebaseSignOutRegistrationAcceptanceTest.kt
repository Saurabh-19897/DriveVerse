package com.driveverse.app

import android.content.Context
import android.os.Bundle
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.driveverse.app.core.data.auth.FirebaseAuthRepository
import com.driveverse.app.core.data.notifications.DeviceTokenCleanupResult
import com.driveverse.app.core.data.notifications.FirebaseDeviceTokenRepository
import com.driveverse.app.core.data.notifications.DeviceTokenRepository
import com.driveverse.app.core.domain.auth.AuthFailure
import com.driveverse.app.core.domain.auth.AuthFailureCode
import com.driveverse.app.core.domain.auth.AuthResult
import com.driveverse.app.core.domain.auth.GoogleIdTokenSource
import com.driveverse.app.core.domain.auth.SupabaseIdentityClaimProvisioner
import com.driveverse.app.core.integration.firebase.FirebaseRealtimeDatabaseDataSource
import com.driveverse.app.core.integration.notifications.NotificationCategory
import com.driveverse.app.core.integration.notifications.NotificationPreferences
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.messaging.FirebaseMessaging
import com.google.android.gms.tasks.Tasks
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.security.MessageDigest

/** Two-step live test: run signOut first, then run the verification after signing back in as Account A. */
@RunWith(AndroidJUnit4::class)
class FirebaseSignOutRegistrationAcceptanceTest {
    @Test
    fun productionSignOutRemovesTheExactCurrentRegistrationAndClearsFirebaseSession() = runBlocking {
        assertHostedFirebaseConfiguration()
        val firebaseAuth = FirebaseAuth.getInstance()
        val user = requireNotNull(firebaseAuth.currentUser) { "Sign in to the disposable Account A first" }
        val database = firebaseDatabase()
        val ownReference = database.getReference("deviceTokens").child(user.uid)
        val token = Tasks.await(FirebaseMessaging.getInstance().token)
        val oldKey = deviceKey(token)
        val before = Tasks.await(ownReference.get())
        val beforePairs = registrationFingerprints(before)
        val oldKeyFingerprint = fingerprint(oldKey)
        val currentKeyPresent = beforePairs.any { it.startsWith("$oldKeyFingerprint:") }
        val defaultSnapshot = runCatching {
            Tasks.await(
                FirebaseDatabase.getInstance(FirebaseApp.getInstance())
                    .getReference("deviceTokens")
                    .child(user.uid)
                    .get(),
            )
        }.getOrNull()
        val defaultPairs = defaultSnapshot?.let(::registrationFingerprints).orEmpty()
        InstrumentationRegistry.getInstrumentation().sendStatus(0, Bundle().apply {
            putInt("configured_registration_count", before.childrenCount.toInt())
            putBoolean("configured_current_key_present", currentKeyPresent)
            putInt("default_registration_count", defaultSnapshot?.childrenCount?.toInt() ?: -1)
            putBoolean("default_current_key_present", defaultPairs.any { it.startsWith("$oldKeyFingerprint:") })
            putBoolean(
                "firebase_app_url_matches_build_config",
                FirebaseApp.getInstance().options.databaseUrl == firebaseDatabaseUrl(),
            )
        })
        assertTrue("The current device registration must exist under Account A", currentKeyPresent)

        val unrelatedPairs = beforePairs.filterNot { it.startsWith("$oldKeyFingerprint:") }.toSet()
        val preferences = testPreferences()
        assertTrue(
            "Temporary fingerprints must be saved before sign-out",
            preferences.edit()
                .putString(KEY_ACCOUNT_UID_FINGERPRINT, fingerprint(user.uid))
                .putString(KEY_OLD_KEY_FINGERPRINT, oldKeyFingerprint)
                .putStringSet(KEY_UNRELATED_REGISTRATION_FINGERPRINTS, unrelatedPairs.toSet())
                .putInt(KEY_UNRELATED_REGISTRATION_COUNT, unrelatedPairs.size)
                .remove(KEY_CLEANUP_OBSERVED)
                .remove(KEY_OLD_KEY_PRESENT_AFTER_CLEANUP)
                .remove(KEY_UNRELATED_PRESERVED)
                .commit(),
        )

        val realTokenRepository = FirebaseDeviceTokenRepository(
            auth = firebaseAuth,
            database = FirebaseRealtimeDatabaseDataSource(database, firebaseAuth),
            notificationPreferences = EnabledTestNotificationPreferences,
            context = InstrumentationRegistry.getInstrumentation().targetContext,
        )
        val observingRepository = ObservingTokenRepository(
            delegate = realTokenRepository,
            ownReference = ownReference,
            oldKeyFingerprint = oldKeyFingerprint,
            unrelatedPairs = unrelatedPairs,
        )
        val authRepository = FirebaseAuthRepository(
            firebaseAuth = firebaseAuth,
            googleIdTokenSource = NoGoogleCredentialSource(),
            identityClaimProvisioner = SupabaseClaimNoOp,
            deviceTokenRepository = observingRepository,
        )

        val result = authRepository.signOut()
        assertTrue("The production sign-out path must complete", result is AuthResult.Success)
        assertNull("Firebase authentication must be cleared", firebaseAuth.currentUser)
        assertTrue("The live cleanup hook must have observed RTDB after removal", observingRepository.cleanupObserved)
        assertFalse("The exact previous registration must be absent before auth is cleared", observingRepository.oldKeyPresentAfterCleanup)
        assertTrue("Pre-existing unrelated registrations must remain unchanged", observingRepository.unrelatedRegistrationsPreserved)
        assertTrue(
            "Sanitized sign-out evidence must be saved for the re-sign-in check",
            preferences.edit()
                .putBoolean(KEY_CLEANUP_OBSERVED, true)
                .putBoolean(KEY_OLD_KEY_PRESENT_AFTER_CLEANUP, observingRepository.oldKeyPresentAfterCleanup)
                .putBoolean(KEY_UNRELATED_PRESERVED, observingRepository.unrelatedRegistrationsPreserved)
                .putString(KEY_CLEANUP_RESULT, observingRepository.cleanupResult?.name)
                .commit(),
        )
    }

    @Test
    fun signInRestoresCurrentOwnedRegistrationAndClassifiesKeyReuseOrRotation() {
        assertHostedFirebaseConfiguration()
        val user = requireNotNull(FirebaseAuth.getInstance().currentUser) { "Sign back in to Account A first" }
        val preferences = testPreferences()
        assertTrue("Run the production sign-out test before this re-sign-in check", preferences.getBoolean(KEY_CLEANUP_OBSERVED, false))
        assertFalse("The previous registration was absent during sign-out", preferences.getBoolean(KEY_OLD_KEY_PRESENT_AFTER_CLEANUP, true))
        assertTrue("Unrelated registrations were preserved during sign-out", preferences.getBoolean(KEY_UNRELATED_PRESERVED, false))
        assertTrue("The same disposable account must be used", preferences.getString(KEY_ACCOUNT_UID_FINGERPRINT, null) == fingerprint(user.uid))

        val currentToken = Tasks.await(FirebaseMessaging.getInstance().token)
        val currentKey = deviceKey(currentToken)
        val currentKeyFingerprint = fingerprint(currentKey)
        val ownReference = firebaseDatabase().getReference("deviceTokens").child(user.uid)
        val currentPairs = registrationFingerprints(Tasks.await(ownReference.get()))
        assertTrue("The current device must have a registration beneath the signed-in UID", currentPairs.any { it.startsWith("$currentKeyFingerprint:") })

        val oldKeyFingerprint = requireNotNull(preferences.getString(KEY_OLD_KEY_FINGERPRINT, null))
        val unrelatedPairs = preferences.getStringSet(KEY_UNRELATED_REGISTRATION_FINGERPRINTS, emptySet()).orEmpty()
        assertTrue("Pre-existing unrelated registrations must still be present", currentPairs.containsAll(unrelatedPairs))
        val sameKeyReused = currentKeyFingerprint == oldKeyFingerprint
        val oldKeyStillPresent = currentPairs.any { it.startsWith("$oldKeyFingerprint:") }
        val cleanupResult = preferences.getString(KEY_CLEANUP_RESULT, null)
        val outcome = when {
            sameKeyReused && oldKeyStillPresent -> "REMOVED_THEN_SAME_KEY_REUSED"
            !sameKeyReused && !oldKeyStillPresent -> "REMOVED_THEN_NEW_KEY_CREATED"
            else -> "OLD_KEY_RETAINED"
        }
        assertNotNull("The sanitized token cleanup result must have been recorded", cleanupResult)
        assertTrue("Temporary test state must be cleared", preferences.edit().clear().commit())

        // These fixed labels are safe test evidence; no registration key, token, UID, or account data is emitted.
        InstrumentationRegistry.getInstrumentation().sendStatus(0, android.os.Bundle().apply {
            putString("fcm_lifecycle_outcome", outcome)
            putBoolean("unrelated_registrations_preserved", currentPairs.containsAll(unrelatedPairs))
            putInt("unrelated_registration_count", unrelatedPairs.size)
            putString("cleanup_result", cleanupResult)
        })
        assertFalse("The exact old registration must not remain after a rotated-key sign-in", outcome == "OLD_KEY_RETAINED")
    }

    private fun assertHostedFirebaseConfiguration() {
        val projectId = FirebaseApp.getInstance().options.projectId
        val buildConfig = InstrumentationRegistry.getInstrumentation().targetContext.classLoader
            .loadClass("com.driveverse.app.BuildConfig")
        val useEmulators = buildConfig.getField("FIREBASE_USE_EMULATORS").getBoolean(null)
        assertTrue("This test targets the approved hosted Firebase project", projectId == "driveverse-2bc26")
        assertFalse("The lifecycle test must use hosted RTDB", useEmulators)
        assertTrue("The app must have its approved hosted database URL", firebaseDatabaseUrl().isNotBlank())
    }

    private fun firebaseDatabase(): FirebaseDatabase = FirebaseDatabase.getInstance(
        FirebaseApp.getInstance(),
        firebaseDatabaseUrl(),
    )

    private fun firebaseDatabaseUrl(): String = InstrumentationRegistry.getInstrumentation().targetContext.classLoader
        .loadClass("com.driveverse.app.BuildConfig")
        .getField("FIREBASE_DATABASE_URL")
        .get(null) as String

    private fun testPreferences() = InstrumentationRegistry.getInstrumentation().targetContext
        .getSharedPreferences(TEST_PREFERENCES, Context.MODE_PRIVATE)

    private fun registrationFingerprints(snapshot: DataSnapshot): Set<String> = snapshot.children.mapNotNull { child ->
        val key = child.key ?: return@mapNotNull null
        val token = child.child("token").getValue(String::class.java) ?: return@mapNotNull null
        "${fingerprint(key)}:${fingerprint(token)}"
    }.toSet()

    private fun fingerprint(value: String): String = MessageDigest.getInstance("SHA-256")
        .digest(value.toByteArray(Charsets.UTF_8))
        .joinToString(separator = "") { byte -> "%02x".format(byte.toInt() and 0xff) }

    private fun deviceKey(token: String): String = android.util.Base64.encodeToString(
        MessageDigest.getInstance("SHA-256").digest(token.toByteArray(Charsets.UTF_8)),
        android.util.Base64.URL_SAFE or android.util.Base64.NO_WRAP or android.util.Base64.NO_PADDING,
    )

    private inner class ObservingTokenRepository(
        private val delegate: DeviceTokenRepository,
        private val ownReference: com.google.firebase.database.DatabaseReference,
        private val oldKeyFingerprint: String,
        private val unrelatedPairs: Set<String>,
    ) : DeviceTokenRepository by delegate {
        var cleanupObserved: Boolean = false
            private set
        var oldKeyPresentAfterCleanup: Boolean = true
            private set
        var unrelatedRegistrationsPreserved: Boolean = false
            private set
        var cleanupResult: DeviceTokenCleanupResult? = null
            private set

        override suspend fun unregisterCurrentDeviceToken(): DeviceTokenCleanupResult {
            cleanupResult = delegate.unregisterCurrentDeviceToken()
            val afterPairs = registrationFingerprints(Tasks.await(ownReference.get()))
            cleanupObserved = true
            oldKeyPresentAfterCleanup = afterPairs.any { it.startsWith("$oldKeyFingerprint:") }
            unrelatedRegistrationsPreserved = afterPairs.containsAll(unrelatedPairs)
            return requireNotNull(cleanupResult)
        }
    }

    private class NoGoogleCredentialSource : GoogleIdTokenSource {
        override suspend fun requestIdToken(activity: android.app.Activity): AuthResult<String> =
            AuthResult.Failure(AuthFailure(AuthFailureCode.GOOGLE_SIGN_IN_UNAVAILABLE))
        override suspend fun clearCredentialState(): AuthResult<Unit> = AuthResult.Success(Unit)
    }

    private object SupabaseClaimNoOp : SupabaseIdentityClaimProvisioner {
        override suspend fun provisionForCurrentUser(firebaseIdToken: String): Boolean = false
    }

    private object EnabledTestNotificationPreferences : NotificationPreferences {
        override suspend fun isEnabled(ownerUid: String, category: NotificationCategory): Boolean = true
        override suspend fun anyEnabled(ownerUid: String): Boolean = true
    }

    private companion object {
        const val TEST_PREFERENCES = "driveverse_signout_token_acceptance"
        const val KEY_ACCOUNT_UID_FINGERPRINT = "account_uid_fingerprint"
        const val KEY_OLD_KEY_FINGERPRINT = "old_registration_key_fingerprint"
        const val KEY_UNRELATED_REGISTRATION_FINGERPRINTS = "unrelated_registration_fingerprints"
        const val KEY_UNRELATED_REGISTRATION_COUNT = "unrelated_registration_count"
        const val KEY_CLEANUP_OBSERVED = "cleanup_observed"
        const val KEY_OLD_KEY_PRESENT_AFTER_CLEANUP = "old_key_present_after_cleanup"
        const val KEY_UNRELATED_PRESERVED = "unrelated_registrations_preserved"
        const val KEY_CLEANUP_RESULT = "cleanup_result"
    }
}
