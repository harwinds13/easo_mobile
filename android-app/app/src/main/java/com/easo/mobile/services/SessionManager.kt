package com.easo.mobile.services

import android.os.Handler
import android.os.Looper
import android.util.Log
import com.easo.mobile.Config
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.json.JSONObject

class SessionManager(private val api: ApiService) {

    private val handler = Handler(Looper.getMainLooper())
    private var heartbeatRunnable: Runnable? = null
    private var activeSessionId: String? = null

    var onHeartbeatResult: ((Boolean) -> Unit)? = null

    fun startHeartbeat(sessionId: String) {
        stopHeartbeat()
        activeSessionId = sessionId
        heartbeatRunnable = object : Runnable {
            override fun run() {
                CoroutineScope(Dispatchers.Main).launch {
                    try {
                        val result = api.checkIn(sessionId)
                        onHeartbeatResult?.invoke(result.ok)
                        if (!result.ok) {
                            Log.w("SessionManager", "Heartbeat failed: ${result.errorCode}")
                        }
                    } catch (e: Exception) {
                        Log.e("SessionManager", "Heartbeat error", e)
                        onHeartbeatResult?.invoke(false)
                    }
                }
                handler.postDelayed(this, Config.HEARTBEAT_INTERVAL_MS)
            }
        }
        handler.postDelayed(heartbeatRunnable!!, Config.HEARTBEAT_INTERVAL_MS)
    }

    fun stopHeartbeat() {
        heartbeatRunnable?.let { handler.removeCallbacks(it) }
        heartbeatRunnable = null
        activeSessionId = null
    }

    fun dispose() {
        stopHeartbeat()
        onHeartbeatResult = null
    }

    companion object {
        fun friendlyError(code: String?, fallback: String = "Something went wrong"): String {
            return when (code) {
                "not_found" -> "Account not found"
                "disabled" -> "Account is disabled"
                "device_mismatch" -> "This account is locked to another device"
                "INVALID_DEVICE" -> "Invalid device — this account is locked to another device"
                "already_running" -> "A session is already active"
                "no_balance" -> "No hours remaining"
                "session_not_found" -> "Session not found"
                "not_running" -> "No active session to stop"
                "network_error" -> "No internet connection"
                else -> fallback
            }
        }
    }
}
