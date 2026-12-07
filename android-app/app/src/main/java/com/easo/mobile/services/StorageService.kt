package com.easo.mobile.services

import android.content.Context
import com.easo.mobile.models.DayPreferences
import org.json.JSONObject

class StorageService(context: Context) {
    private val prefs = context.getSharedPreferences("easo_data", Context.MODE_PRIVATE)

    fun saveDayPreferences(dayPrefs: DayPreferences) {
        prefs.edit().putString("day_preferences", dayPrefs.toJson().toString()).apply()
    }

    fun loadDayPreferences(): DayPreferences {
        val raw = prefs.getString("day_preferences", null) ?: return DayPreferences()
        return try {
            DayPreferences.fromJson(JSONObject(raw))
        } catch (e: Exception) {
            DayPreferences()
        }
    }

    fun saveProfile(json: JSONObject) {
        prefs.edit().putString("last_profile", json.toString()).apply()
    }

    fun loadProfile(): JSONObject? {
        val raw = prefs.getString("last_profile", null) ?: return null
        return try { JSONObject(raw) } catch (e: Exception) { null }
    }

    fun clear() {
        prefs.edit().clear().apply()
    }
}
