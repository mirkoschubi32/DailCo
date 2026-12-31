package de.dailco.app

internal const val WEATHER_OPEN_MAX_AGE_MS = 45 * 60_000L
internal const val WEATHER_MIN_ATTEMPT_GAP_MS = 15 * 60_000L
internal val weatherRefreshOptions = listOf(0, 30, 60, 120)

internal fun effectiveWeatherRefreshMinutes(minutes: Int): Int =
    if (minutes == 0) 0 else minutes.coerceAtLeast(30)

internal enum class WeatherRefreshMode {
    ON_OPEN, MANUAL, PERIODIC;

    fun maxAgeMs(intervalMinutes: Int): Long = when (this) {
        ON_OPEN -> WEATHER_OPEN_MAX_AGE_MS
        MANUAL -> WEATHER_MIN_ATTEMPT_GAP_MS
        PERIODIC -> effectiveWeatherRefreshMinutes(intervalMinutes).coerceAtLeast(30) * 60_000L
    }
}

internal class WeatherRefreshCooldown : IllegalStateException(
    "Wetterabrufpause (15 min) / Weather refresh cooldown (15 min)"
)

/** Persist attempts, not just successes, to avoid retry loops after a failed request.
 * Keys are local SHA-256 forecast URL digests, never the URLs themselves. */
internal data class ForecastAttempts(val times: Map<String, Long> = emptyMap()) {
    fun reserve(now: Long, key: String): ForecastAttempts? {
        require(now >= 0 && key.matches(Regex("[0-9a-f]{64}")))
        val recent = times.filterValues { it > now - WEATHER_MIN_ATTEMPT_GAP_MS }
        if (key in recent) return null
        return ForecastAttempts(recent + (key to now))
    }

    fun encode(): String = times.entries.joinToString(";") { (key, time) -> "$key,$time" }

    companion object {
        fun decode(raw: String): ForecastAttempts {
            if (raw.isEmpty()) return ForecastAttempts()
            val parts = raw.split(';')
            require(parts.size <= OPEN_METEO_WINDOWS.last().limit)
            val times = parts.associate {
                val pair = it.split(',')
                require(pair.size == 2 && pair[0].matches(Regex("[0-9a-f]{64}")))
                pair[0] to pair[1].toLong().also { time -> require(time >= 0) }
            }
            require(times.size == parts.size)
            return ForecastAttempts(times)
        }
    }
}

/** Only provider-supplied response metadata. No extra HTTP request is made. */
internal data class MeteoResponseHeaders(
    val limit: String? = null,
    val remaining: String? = null,
    val reset: String? = null,
    val retryAfter: String? = null,
    val window: String? = null
) {
    companion object {
        fun read(header: (String) -> String?) = MeteoResponseHeaders(
            header("X-RateLimit-Limit"), header("X-RateLimit-Remaining"),
            header("X-RateLimit-Reset"), header("Retry-After"), header("X-RateLimit-Window")
        )
    }
}

internal enum class MeteoEndpoint { FORECAST, GEOCODING }

internal data class MeteoResponseInfo(
    val time: Long, val endpoint: MeteoEndpoint, val status: Int,
    val limit: String?, val remaining: String?, val resetAt: Long?,
    val retryAt: Long?, val windowSeconds: Long?
) {
    fun encode(): String = listOf(time, endpoint.name, status, limit, remaining, resetAt,
        retryAt, windowSeconds).joinToString("|") { it?.toString().orEmpty() }

    companion object {
        private fun number(value: String?): String? =
            value?.trim()?.takeIf { it.matches(Regex("[0-9]{1,14}(\\.[0-9]{1,10})?")) }
        private fun epochSeconds(value: String?): Long? =
            value?.trim()?.toLongOrNull()?.takeIf { it in 0..253402300799L }?.times(1000L)
        private fun validDate(value: Long?): Long? = value?.takeIf { it in 0..253402300799999L }
        private fun seconds(value: String?): Long? = value?.trim()?.toLongOrNull()?.takeIf { it > 0 }

        fun from(now: Long, endpoint: MeteoEndpoint, status: Int, h: MeteoResponseHeaders) =
            MeteoResponseInfo(now, endpoint, status, number(h.limit), number(h.remaining),
                epochSeconds(h.reset), validDate(parseRetryAfter(now, h.retryAfter)), seconds(h.window))

        fun decode(raw: String): MeteoResponseInfo? = runCatching {
            val p = raw.split('|')
            require(p.size == 8)
            MeteoResponseInfo(
                p[0].toLong().also { require(it >= 0) }, MeteoEndpoint.valueOf(p[1]),
                p[2].toInt().also { require(it in 100..599) }, number(p[3]), number(p[4]),
                validDate(p[5].toLongOrNull()), validDate(p[6].toLongOrNull()), seconds(p[7])
            )
        }.getOrNull()
    }
}
