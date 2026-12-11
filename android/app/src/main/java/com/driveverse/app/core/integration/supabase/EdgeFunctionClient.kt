package com.driveverse.app.core.integration.supabase

import com.driveverse.app.core.common.CloudConfigurationProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.net.URLEncoder
import javax.inject.Inject
import javax.inject.Singleton

data class EdgeFunctionResponse(val status: Int, val body: ByteArray) {
    val isSuccessful: Boolean get() = status in 200..299
    fun jsonOrNull(): JSONObject? = runCatching { JSONObject(String(body, Charsets.UTF_8)) }.getOrNull()
}

@Singleton
class EdgeFunctionClient @Inject constructor(
    private val cloudConfigurationProvider: CloudConfigurationProvider,
) {
    suspend fun validateRegisteredNotificationTokens(firebaseIdToken: String): EdgeFunctionResponse =
        postJson("test-notification", firebaseIdToken, validationOnlyNotificationPayload())

    suspend fun postJson(functionName: String, firebaseIdToken: String, payload: JSONObject): EdgeFunctionResponse =
        request(functionName, "POST", firebaseIdToken, "application/json", payload.toString().toByteArray())

    suspend fun request(
        functionName: String,
        method: String,
        firebaseIdToken: String,
        contentType: String,
        body: ByteArray? = null,
        queryParameters: Map<String, String> = emptyMap(),
    ): EdgeFunctionResponse = withContext(Dispatchers.IO) {
        require(functionName.matches(Regex("^[a-z0-9-]{1,80}$"))) { "Invalid Edge Function name" }
        require(method in setOf("GET", "POST", "PUT", "DELETE")) { "Unsupported request method" }
        val config = cloudConfigurationProvider.value
        check(config.supabaseConfigured) { "Supabase client configuration is unavailable" }
        check(firebaseIdToken.isNotBlank()) { "A Firebase ID token is required" }
        val base = URI(config.supabaseUrl.trimEnd('/'))
        check(base.scheme == "https" || base.host in setOf("127.0.0.1", "10.0.2.2", "localhost")) {
            "Supabase URL must use HTTPS outside local development"
        }
        val query = queryParameters.entries.joinToString("&") { (key, value) ->
            "${URLEncoder.encode(key, Charsets.UTF_8.name())}=${URLEncoder.encode(value, Charsets.UTF_8.name())}"
        }
        val endpoint = "${config.supabaseUrl.trimEnd('/')}/functions/v1/$functionName" + if (query.isEmpty()) "" else "?$query"
        val connection = URL(endpoint).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = method
            connection.connectTimeout = CONNECT_TIMEOUT_MS
            connection.readTimeout = READ_TIMEOUT_MS
            connection.setRequestProperty("Authorization", "Bearer $firebaseIdToken")
            connection.setRequestProperty("apikey", config.supabasePublishableKey)
            connection.setRequestProperty("Accept", "application/json")
            connection.setRequestProperty("Content-Type", contentType)
            if (body != null) {
                connection.doOutput = true
                connection.setFixedLengthStreamingMode(body.size)
                connection.outputStream.use { it.write(body) }
            }
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val response = stream?.use { input ->
                val output = java.io.ByteArrayOutputStream()
                val buffer = ByteArray(8 * 1024)
                var total = 0
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    total += count
                    check(total <= MAX_RESPONSE_BYTES) { "Edge Function response exceeds the allowed size" }
                    output.write(buffer, 0, count)
                }
                output.toByteArray()
            } ?: byteArrayOf()
            EdgeFunctionResponse(status, response)
        } finally {
            connection.disconnect()
        }
    }

    private companion object {
        const val CONNECT_TIMEOUT_MS = 10_000
        const val READ_TIMEOUT_MS = 15_000
        const val MAX_RESPONSE_BYTES = 2 * 1024 * 1024
    }
}

internal fun validationOnlyNotificationPayload(): JSONObject = JSONObject().put("validate_only", true)
