package com.easo.mobile.services

import com.easo.mobile.Config
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class ApiResult(
    val statusCode: Int,
    val ok: Boolean,
    val data: JSONObject?,
    val errorCode: String?,
    val errorMessage: String?
)

class ApiService(private val deviceId: String? = null) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    private val jsonType = "application/json; charset=utf-8".toMediaType()
    private val auth = FirebaseAuth.getInstance()

    private suspend fun getToken(forceRefresh: Boolean = false): String? {
        return try {
            auth.currentUser?.getIdToken(forceRefresh)?.await()?.token
        } catch (e: Exception) {
            null
        }
    }

    private suspend fun request(
        method: String,
        path: String,
        body: JSONObject? = null,
        retry401: Boolean = true
    ): ApiResult = withContext(Dispatchers.IO) {
        val token = getToken() ?: return@withContext ApiResult(401, false, null, "no_token", "Not authenticated")
        val url = "${Config.apiBaseUrl}$path"

        val requestBody = body?.toString()?.toRequestBody(jsonType)
        val requestBuilder = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $token")
            .header("Content-Type", "application/json")
        if (deviceId != null) {
            requestBuilder.header("x-device-id", deviceId)
        }
        val request = requestBuilder.method(method, requestBody).build()

        try {
            val response = client.newCall(request).execute()
            val responseBody = response.body?.string()
            val json = try { JSONObject(responseBody ?: "{}") } catch (e: Exception) { JSONObject() }

            if (response.code == 401 && retry401) {
                // Force refresh token and retry once
                val newToken = getToken(forceRefresh = true)
                    ?: return@withContext ApiResult(401, false, null, "no_token", "Not authenticated")

                val retryBuilder = request.newBuilder()
                    .header("Authorization", "Bearer $newToken")
                if (deviceId != null) {
                    retryBuilder.header("x-device-id", deviceId)
                }
                val retryRequest = retryBuilder.build()
                val retryResponse = client.newCall(retryRequest).execute()
                val retryBody = retryResponse.body?.string()
                val retryJson = try { JSONObject(retryBody ?: "{}") } catch (e: Exception) { JSONObject() }

                val retryErr = retryJson.optJSONObject("error")
                return@withContext ApiResult(
                    statusCode = retryResponse.code,
                    ok = retryResponse.isSuccessful,
                    data = if (retryResponse.isSuccessful) retryJson else null,
                    errorCode = if (!retryResponse.isSuccessful) (retryErr?.optString("code") ?: retryJson.optString("code", null)) else null,
                    errorMessage = if (!retryResponse.isSuccessful) (retryErr?.optString("message") ?: retryJson.optString("message", null)) else null
                )
            }

            val err = json.optJSONObject("error")
            ApiResult(
                statusCode = response.code,
                ok = response.isSuccessful,
                data = if (response.isSuccessful) json else null,
                errorCode = if (!response.isSuccessful) (err?.optString("code") ?: json.optString("code", null)) else null,
                errorMessage = if (!response.isSuccessful) (err?.optString("message") ?: json.optString("message", null)) else null
            )
        } catch (e: Exception) {
            ApiResult(0, false, null, "network_error", e.message ?: "Network error")
        }
    }

    // --- Client endpoints ---

    suspend fun login(deviceId: String, deviceInfo: String): ApiResult {
        val body = JSONObject().apply {
            put("deviceId", deviceId)
            put("deviceInfo", deviceInfo)
        }
        return request("POST", "/client/login", body)
    }

    suspend fun me(): ApiResult {
        return request("GET", "/client/me")
    }

    suspend fun startSession(
        serviceId: String,
        deviceId: String,
        deviceInfo: String,
        dayPreferences: JSONObject?
    ): ApiResult {
        val body = JSONObject().apply {
            put("serviceId", serviceId)
            put("deviceId", deviceId)
            put("deviceInfo", deviceInfo)
            if (dayPreferences != null) put("dayPreferences", dayPreferences)
        }
        return request("POST", "/client/start", body)
    }

    suspend fun checkIn(sessionId: String): ApiResult {
        val body = JSONObject().apply {
            put("sessionId", sessionId)
        }
        return request("POST", "/client/check", body)
    }

    suspend fun stopSession(sessionId: String, reason: String = "manual"): ApiResult {
        val body = JSONObject().apply {
            put("sessionId", sessionId)
            put("reason", reason)
        }
        return request("POST", "/client/stop", body)
    }

    suspend fun operatorClients(): ApiResult {
        return request("GET", "/client/operator-clients")
    }

    suspend fun lookupByAtoz(email: String): ApiResult {
        val body = JSONObject().apply {
            put("email", email)
        }
        return request("POST", "/client/lookup-by-atoz", body)
    }

    // --- NO saveCookie — mobile does not capture browser cookies ---
}
