package com.driveverse.app

import android.content.Context
import android.util.Base64
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.android.gms.tasks.Tasks
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ServerValue
import com.google.firebase.messaging.FirebaseMessaging
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.security.MessageDigest
import java.util.UUID

/** Live RTDB checks. Never read, log, or return raw FCM tokens or Firebase UIDs. */
@RunWith(AndroidJUnit4::class)
class FirebaseDeviceTokenLifecycleTest {
    @Test
    fun currentAccountOwnsItsRegistrationAndOtherUidReadsAreDenied() {
        assertHostedFirebaseConfiguration()
        val user = requireNotNull(FirebaseAuth.getInstance().currentUser) {
            "Sign in to the disposable account and enable one notification preference first"
        }
        val database = FirebaseDatabase.getInstance()
        val ownReference = database.getReference("deviceTokens").child(user.uid)
        val currentKey = deviceKey(Tasks.await(FirebaseMessaging.getInstance().token))
        val ownSnapshot = Tasks.await(ownReference.get())
        val existingKeys = ownSnapshot.children.mapNotNull { it.key }.toSet()
        assertTrue("The current FCM registration must exist beneath the signed-in UID", currentKey in existingKeys)

        assertPermissionDenied(database.getReference("deviceTokens").get())
        assertPermissionDenied(database.getReference("deviceTokens/not-the-current-account").get())

        val siblingToken = "driveverse-synthetic-registration-${UUID.randomUUID()}"
        val siblingKey = deviceKey(siblingToken)
        assertFalse("The synthetic test registration key must be unique", siblingKey in existingKeys)
        Tasks.await(
            ownReference.child(siblingKey).setValue(
                mapOf(
                    "token" to siblingToken,
                    "platform" to "android",
                    "updatedAt" to ServerValue.TIMESTAMP,
                ),
            ),
        )

        val preferences = testPreferences()
        val saved = preferences.edit()
            .putString(KEY_ACCOUNT_UID_DIGEST, uidDigest(user.uid))
            .putString(KEY_CURRENT_DEVICE_KEY, currentKey)
            .putString(KEY_SYNTHETIC_SIBLING_KEY, siblingKey)
            .putStringSet(KEY_OTHER_DEVICE_KEYS, (existingKeys - currentKey) + siblingKey)
            .commit()
        assertTrue("Temporary token-test state must be saved for the sign-out check", saved)
    }

    /** Run after signing out in DriveVerse and signing back in with the same account. */
    @Test
    fun nextSignInRestoresCurrentRegistrationAndPreservesOtherRegistrations() {
        assertHostedFirebaseConfiguration()
        val user = requireNotNull(FirebaseAuth.getInstance().currentUser) {
            "Sign back in to the disposable account first"
        }
        val preferences = testPreferences()
        assertTrue(
            "Use the same disposable account that created the test registration",
            preferences.getString(KEY_ACCOUNT_UID_DIGEST, null) == uidDigest(user.uid),
        )
        val oldCurrentKey = preferences.getString(KEY_CURRENT_DEVICE_KEY, null)
        val siblingKey = preferences.getString(KEY_SYNTHETIC_SIBLING_KEY, null)
        val otherKeys = preferences.getStringSet(KEY_OTHER_DEVICE_KEYS, emptySet()).orEmpty()
        assertNotNull("Run currentAccountOwnsItsRegistrationAndOtherUidReadsAreDenied first", oldCurrentKey)
        assertNotNull("Run currentAccountOwnsItsRegistrationAndOtherUidReadsAreDenied first", siblingKey)

        val currentKey = deviceKey(Tasks.await(FirebaseMessaging.getInstance().token))
        val ownReference = FirebaseDatabase.getInstance().getReference("deviceTokens").child(user.uid)
        val snapshot = Tasks.await(ownReference.get())
        val remainingKeys = snapshot.children.mapNotNull { it.key }.toSet()
        assertTrue("The next sign-in must restore this device's registration", currentKey in remainingKeys)
        assertTrue("Other device registrations must remain intact", remainingKeys.containsAll(otherKeys))
        if (currentKey != oldCurrentKey) {
            assertFalse("The prior sign-out device registration must be removed", oldCurrentKey in remainingKeys)
        }

        try {
            Tasks.await(ownReference.child(requireNotNull(siblingKey)).removeValue())
            assertFalse(
                "The synthetic sibling registration must be removed after the test",
                Tasks.await(ownReference.child(siblingKey).get()).exists(),
            )
        } finally {
            assertTrue("Temporary token-test state must be cleared", preferences.edit().clear().commit())
        }
    }

    @Test
    fun cleanupSyntheticSiblingForCurrentAccount() {
        val user = requireNotNull(FirebaseAuth.getInstance().currentUser) {
            "Sign in to the account that created the synthetic registration"
        }
        val preferences = testPreferences()
        assertTrue(
            "Only the account that created the test registration may clean it up",
            preferences.getString(KEY_ACCOUNT_UID_DIGEST, null) == uidDigest(user.uid),
        )
        val siblingKey = preferences.getString(KEY_SYNTHETIC_SIBLING_KEY, null)
        if (siblingKey != null) {
            val ownReference = FirebaseDatabase.getInstance().getReference("deviceTokens").child(user.uid)
            Tasks.await(ownReference.child(siblingKey).removeValue())
        }
        assertTrue("Temporary token-test state must be cleared", preferences.edit().clear().commit())
    }

    private fun assertHostedFirebaseConfiguration() {
        val targetContext = InstrumentationRegistry.getInstrumentation().targetContext
        val buildConfig = targetContext.classLoader.loadClass("com.driveverse.app.BuildConfig")
        val useEmulators = buildConfig.getField("FIREBASE_USE_EMULATORS").getBoolean(null)
        assertTrue("The installed app must use the approved Firebase project", FirebaseApp.getInstance().options.projectId == "driveverse-2bc26")
        assertFalse("Token lifecycle checks must use hosted RTDB", useEmulators)
    }

    private fun assertPermissionDenied(task: com.google.android.gms.tasks.Task<*>) {
        val failure = runCatching { Tasks.await(task) }.exceptionOrNull()
        assertNotNull("The cross-user RTDB read must be rejected", failure)
        val failureMessages = generateSequence(failure) { it.cause }
            .mapNotNull { it.message }
            .joinToString(" ")
        assertTrue(
            "The cross-user RTDB read must fail at the Firebase rules boundary",
            failureMessages.contains("permission", ignoreCase = true) &&
                failureMessages.contains("denied", ignoreCase = true),
        )
    }

    private fun testPreferences() = InstrumentationRegistry.getInstrumentation().targetContext
        .getSharedPreferences(TEST_PREFERENCES, Context.MODE_PRIVATE)

    private fun uidDigest(uid: String): String = MessageDigest.getInstance("SHA-256")
        .digest(uid.toByteArray(Charsets.UTF_8))
        .joinToString(separator = "") { byte -> "%02x".format(byte.toInt() and 0xff) }

    private fun deviceKey(token: String): String = Base64.encodeToString(
        MessageDigest.getInstance("SHA-256").digest(token.toByteArray(Charsets.UTF_8)),
        Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING,
    )

    private companion object {
        const val TEST_PREFERENCES = "driveverse_acceptance_token_test"
        const val KEY_ACCOUNT_UID_DIGEST = "account_uid_digest"
        const val KEY_CURRENT_DEVICE_KEY = "current_device_key"
        const val KEY_SYNTHETIC_SIBLING_KEY = "synthetic_sibling_key"
        const val KEY_OTHER_DEVICE_KEYS = "other_device_keys"
    }
}
