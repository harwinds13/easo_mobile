package com.easo.mobile.models

import org.json.JSONArray
import org.json.JSONObject

data class DayPreferences(
    val preferred: MutableList<String> = mutableListOf(),
    val nonPreferred: MutableList<String> = mutableListOf()
) {
    fun toggle(dayId: String) {
        when {
            preferred.contains(dayId) -> {
                preferred.remove(dayId)
                nonPreferred.add(dayId)
            }
            nonPreferred.contains(dayId) -> {
                nonPreferred.remove(dayId)
            }
            else -> {
                preferred.add(dayId)
            }
        }
    }

    fun toJson(): JSONObject {
        val obj = JSONObject()
        obj.put("preferred", JSONArray(preferred))
        obj.put("nonPreferred", JSONArray(nonPreferred))
        return obj
    }

    companion object {
        val DAY_IDS = listOf("mon", "tue", "wed", "thu", "fri", "sat", "sun")
        val DAY_LABELS = mapOf(
            "mon" to "Mon", "tue" to "Tue", "wed" to "Wed",
            "thu" to "Thu", "fri" to "Fri", "sat" to "Sat", "sun" to "Sun"
        )

        fun fromJson(json: JSONObject?): DayPreferences {
            if (json == null) return DayPreferences()
            val pref = mutableListOf<String>()
            val nonPref = mutableListOf<String>()
            val prefArr = json.optJSONArray("preferred")
            val nonPrefArr = json.optJSONArray("nonPreferred")
            if (prefArr != null) {
                for (i in 0 until prefArr.length()) pref.add(prefArr.getString(i))
            }
            if (nonPrefArr != null) {
                for (i in 0 until nonPrefArr.length()) nonPref.add(nonPrefArr.getString(i))
            }
            return DayPreferences(pref, nonPref)
        }
    }
}
