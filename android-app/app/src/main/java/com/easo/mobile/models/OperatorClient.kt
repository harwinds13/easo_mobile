package com.easo.mobile.models

import org.json.JSONObject

data class OperatorClient(
    val uid: String,
    val name: String,
    val email: String,
    val status: String,
    val balanceSeconds: Int,
    val hasActiveSession: Boolean
) {
    companion object {
        fun fromJson(json: JSONObject): OperatorClient {
            return OperatorClient(
                uid = json.optString("uid", ""),
                name = json.optString("name", ""),
                email = json.optString("email", ""),
                status = json.optString("status", "offline"),
                balanceSeconds = json.optInt("balanceSeconds", 0),
                hasActiveSession = json.optBoolean("hasActiveSession", false)
            )
        }
    }
}
