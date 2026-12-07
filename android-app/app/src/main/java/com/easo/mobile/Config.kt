package com.easo.mobile

object Config {
    // --- Switch environment here ---
    private val env = Env.TEST

    val apiBaseUrl: String get() = when (env) {
        Env.TEST -> "https://api-wjykzx6iea-nn.a.run.app"
        Env.LIVE -> "https://api-gikhrisvya-nn.a.run.app"
    }

    const val SERVICE_ID = "atoz"
    const val LOW_BALANCE_SECONDS = 40 * 3600  // 40 hours
    const val HEARTBEAT_INTERVAL_MS = 49_000L  // 49 seconds

    enum class Env { TEST, LIVE }
}
