package com.easo.mobile.models

import org.json.JSONObject

data class Session(
    val id: String,
    val clientId: String,
    val serviceId: String,
    val status: String,
    val startedAtMs: Long,
    val stoppedAtMs: Long?,
    val lastHeartbeatMs: Long?,
    val stopReason: String?
) {
    val isActive: Boolean
        get() = status in listOf("created", "pending", "running", "accepted", "processing")

    companion object {
        fun fromJson(json: JSONObject): Session {
            return Session(
                id = json.optString("sessionId", json.optString("id", "")),
                clientId = json.optString("clientId", ""),
                serviceId = json.optString("serviceId", ""),
                status = json.optString("status", ""),
                startedAtMs = json.optLong("startedAtMs", 0),
                stoppedAtMs = if (json.has("stoppedAtMs")) json.optLong("stoppedAtMs") else null,
                lastHeartbeatMs = if (json.has("lastHeartbeatMs")) json.optLong("lastHeartbeatMs") else null,
                stopReason = json.optString("stopReason", null)
            )
        }
    }
}
