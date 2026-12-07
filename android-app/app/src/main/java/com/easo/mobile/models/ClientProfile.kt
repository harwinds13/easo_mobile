package com.easo.mobile.models

import org.json.JSONObject

data class ClientProfile(
    val uid: String,
    val name: String,
    val email: String,
    val status: String,
    val isOperator: Boolean,
    val balanceSeconds: Int,
    val activeSession: Session?,
    val dayPreferences: DayPreferences
) {
    val isLowBalance: Boolean get() = balanceSeconds < com.easo.mobile.Config.LOW_BALANCE_SECONDS

    companion object {
        fun fromJson(json: JSONObject): ClientProfile {
            val sessionJson = json.optJSONObject("activeSession")
            return ClientProfile(
                uid = json.optString("uid", ""),
                name = json.optString("name", ""),
                email = json.optString("email", ""),
                status = json.optString("status", "offline"),
                isOperator = json.optBoolean("isOperator", false),
                balanceSeconds = json.optInt("balanceSeconds", 0),
                activeSession = if (sessionJson != null) Session.fromJson(sessionJson) else null,
                dayPreferences = DayPreferences.fromJson(json.optJSONObject("dayPreferences"))
            )
        }
    }
}
