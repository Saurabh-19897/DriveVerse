package com.driveverse.app

import android.content.Context
import android.net.Uri
import android.util.Base64
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.android.gms.tasks.Tasks
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/**
 * Live hosted-storage checks. Run one method at a time, switching accounts in DriveVerse
 * between methods. Object paths live only in the instrumentation package preferences and
 * response bodies (including signed URLs) are never printed.
 */
@RunWith(AndroidJUnit4::class)
class HostedPrivateStorageAcceptanceTest {
    @Test
    fun installedTargetUsesApprovedHostedProjects() {
        targetConfiguration()
    }

    @Test
    fun ownerUploadAndRead() {
        val config = targetConfiguration()
        val user = requireCurrentUser()
        val token = currentIdToken()
        val upload = request(config, "POST", token, path = null, body = TEST_PNG)
        assertEquals(201, upload.status)
        val path = JSONObject(upload.body.toString(Charsets.UTF_8)).optString("objectPath")
        assertTrue("The upload response must include an object path", path.isNotBlank())
        val pathStored = testPreferences().edit()
            .putString(KEY_OWNER_PATH, path)
            .putString(KEY_OWNER_UID_DIGEST, digest(user.uid))
            .commit()
        assertTrue("The test path must persist between account switches", pathStored)
        assertEquals(200, request(config, "GET", token, path).status)
    }

    @Test
    fun otherAccountCannotReadOrDeleteAndCannotOverwriteOwnerObject() {
        val config = targetConfiguration()
        val ownerPath = testPreferences().getString(KEY_OWNER_PATH, null)
        val ownerUidDigest = testPreferences().getString(KEY_OWNER_UID_DIGEST, null)
        assertNotNull("Run ownerUploadAndRead first", ownerPath)
        assertNotNull("Run ownerUploadAndRead first", ownerUidDigest)

        val user = requireCurrentUser()
        assertTrue(
            "Use a different Firebase account for the denial check",
            ownerUidDigest != digest(user.uid),
        )
        val token = currentIdToken()

        assertEquals(401, request(config, "GET", null, ownerPath).status)
        assertEquals(401, request(config, "GET", "not-a-firebase-token", ownerPath).status)
        assertEquals(404, request(config, "GET", token, ownerPath).status)
        assertEquals(404, request(config, "DELETE", token, ownerPath).status)

        // The upload API does not accept a caller-selected object path. A path query is ignored;
        // the server returns a new, B-owned object instead of overwriting A's object.
        var otherPath: String? = null
        try {
            val otherUpload = request(config, "POST", token, ownerPath, TEST_PNG)
            assertEquals(201, otherUpload.status)
            otherPath = JSONObject(otherUpload.body.toString(Charsets.UTF_8)).optString("objectPath")
            assertTrue(otherPath.isNotBlank())
            assertTrue("The upload API must allocate a new path", ownerPath != otherPath)
            assertEquals(200, request(config, "GET", token, otherPath).status)
        } finally {
            otherPath?.let {
                val cleanupStatus = request(config, "DELETE", token, it).status
                assertTrue("The B-owned synthetic object must be removed", cleanupStatus in 200..299 || cleanupStatus == 404)
            }
        }
    }

    @Test
    fun ownerCanStillReadAndThenRemoveTestObject() {
        val config = targetConfiguration()
        val ownerPath = testPreferences().getString(KEY_OWNER_PATH, null)
        assertNotNull("Run ownerUploadAndRead first", ownerPath)
        val user = requireCurrentUser()
        val ownerUidDigest = testPreferences().getString(KEY_OWNER_UID_DIGEST, null)
        assertTrue(
            "Sign back in with the original owner account",
            ownerUidDigest == digest(user.uid),
        )
        val token = currentIdToken()

        assertEquals(200, request(config, "GET", token, ownerPath).status)
        val deleteStatus = request(config, "DELETE", token, ownerPath).status
        assertTrue(deleteStatus in 200..299 || deleteStatus == 404)
        assertEquals(404, request(config, "GET", token, ownerPath).status)
        assertTrue("The temporary test handoff must be cleared", testPreferences().edit().clear().commit())
    }

    @Test
    fun cleanupSyntheticObjectProvidedByOwnerOnly() {
        val config = targetConfiguration()
        val path = requireNotNull(InstrumentationRegistry.getArguments().getString(ARG_CLEANUP_PATH)) {
            "Pass the synthetic object path using cleanup_path"
        }
        val user = requireCurrentUser()
        val ownerDigest = Base64.encodeToString(
            MessageDigest.getInstance("SHA-256").digest(user.uid.toByteArray(Charsets.UTF_8)),
            Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING,
        )
        val expectedPrefix = "profile_photo/$ownerDigest/"
        assertTrue("Cleanup accepts only this user's generated profile-photo path", path.startsWith(expectedPrefix))
        assertTrue(path.matches(Regex("^${Regex.escape(expectedPrefix)}[0-9a-f-]{36}\\.png$")))
        val status = request(config, "DELETE", currentIdToken(), path).status
        assertTrue("The synthetic object must be removed", status in 200..299 || status == 404)
        assertTrue("The temporary test handoff must be cleared", testPreferences().edit().clear().commit())
    }

    private fun targetConfiguration(): TargetConfiguration {
        val targetContext = InstrumentationRegistry.getInstrumentation().targetContext
        val firebaseProjectId = FirebaseApp.getInstance().options.projectId
        val targetBuildConfig = targetContext.classLoader.loadClass("com.driveverse.app.BuildConfig")
        val isEmulator = targetBuildConfig.getField("FIREBASE_USE_EMULATORS").getBoolean(null)
        val supabaseUrl = targetBuildConfig.getField("SUPABASE_URL").get(null) as String
        val supabaseProjectRef = targetBuildConfig.getField("SUPABASE_PROJECT_REF").get(null) as String
        val supabasePublishableKey = targetBuildConfig.getField("SUPABASE_PUBLISHABLE_KEY").get(null) as String
        assertTrue("The installed app must target the approved Firebase project", firebaseProjectId == "driveverse-2bc26")
        assertTrue("The installed app must target the approved Supabase project", supabaseProjectRef == "ncxjwirolzxdegvbywxv")
        assertFalse("Hosted acceptance cannot use Firebase emulators", isEmulator)
        assertTrue("Hosted acceptance requires HTTPS Supabase configuration", supabaseUrl.startsWith("https://"))
        assertTrue("Hosted acceptance requires the public client key", supabasePublishableKey.isNotBlank())
        return TargetConfiguration(supabaseUrl, supabasePublishableKey)
    }

    private fun requireCurrentUser() = requireNotNull(FirebaseAuth.getInstance().currentUser) {
        "Sign in to the intended disposable Firebase test account first"
    }

    private fun currentIdToken(): String {
        val token = Tasks.await(requireCurrentUser().getIdToken(true)).token
        return requireNotNull(token) { "Firebase did not return an ID token" }
    }

    private fun request(
        config: TargetConfiguration,
        method: String,
        firebaseIdToken: String?,
        path: String?,
        body: ByteArray? = null,
    ): HttpResult {
        val url = Uri.parse(config.supabaseUrl.trimEnd('/') + "/functions/v1/private-storage")
            .buildUpon()
            .appendQueryParameter("kind", "profile_photo")
            .apply { if (path != null) appendQueryParameter("path", path) }
            .build()
        val connection = URL(url.toString()).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = method
            connection.connectTimeout = TIMEOUT_MS
            connection.readTimeout = TIMEOUT_MS
            connection.setRequestProperty("apikey", config.supabasePublishableKey)
            connection.setRequestProperty("Accept", "application/json")
            connection.setRequestProperty("Content-Type", if (body == null) "application/json" else "image/png")
            if (firebaseIdToken != null) connection.setRequestProperty("Authorization", "Bearer $firebaseIdToken")
            if (body != null) {
                connection.doOutput = true
                connection.setFixedLengthStreamingMode(body.size)
                connection.outputStream.use { it.write(body) }
            }
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val output = ByteArrayOutputStream()
            stream?.use { input ->
                val buffer = ByteArray(1024)
                var total = 0
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    total += count
                    check(total <= MAX_RESPONSE_BYTES) { "Unexpectedly large function response" }
                    output.write(buffer, 0, count)
                }
            }
            return HttpResult(status, output.toByteArray())
        } finally {
            connection.disconnect()
        }
    }

    private fun testPreferences() = InstrumentationRegistry.getInstrumentation().targetContext
        .getSharedPreferences(TEST_PREFERENCES, Context.MODE_PRIVATE)

    private fun digest(value: String): String = MessageDigest.getInstance("SHA-256")
        .digest(value.toByteArray(Charsets.UTF_8))
        .joinToString(separator = "") { byte -> "%02x".format(byte.toInt() and 0xff) }

    private data class HttpResult(val status: Int, val body: ByteArray)
    private data class TargetConfiguration(val supabaseUrl: String, val supabasePublishableKey: String)

    private companion object {
        const val TEST_PREFERENCES = "driveverse_acceptance_storage_test"
        const val KEY_OWNER_PATH = "owner_object_path"
        const val KEY_OWNER_UID_DIGEST = "owner_uid_digest"
        const val ARG_CLEANUP_PATH = "cleanup_path"
        const val TIMEOUT_MS = 15_000
        const val MAX_RESPONSE_BYTES = 64 * 1024
        val TEST_PNG = byteArrayOf(
            0x89.toByte(), 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a,
        )
    }
}
