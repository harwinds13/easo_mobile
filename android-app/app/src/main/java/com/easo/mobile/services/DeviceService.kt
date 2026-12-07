package com.easo.mobile.services

import android.content.Context
import android.os.Build
import java.util.UUID

object DeviceService {
    private const val PREF_NAME = "easo_device"
    private const val KEY_DEVICE_ID = "device_id"

    private var cachedId: String? = null

    fun getDeviceId(context: Context): String {
        cachedId?.let { return it }
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        var id = prefs.getString(KEY_DEVICE_ID, null)
        if (id == null) {
            id = UUID.randomUUID().toString()
            prefs.edit().putString(KEY_DEVICE_ID, id).apply()
        }
        cachedId = id
        return id
    }

    fun getDeviceInfo(): String {
        val brand = Build.BRAND.replaceFirstChar { it.uppercase() }
        val model = Build.MODEL
        val version = Build.VERSION.RELEASE
        return "EASO App on $brand $model (Android $version)"
    }
}
