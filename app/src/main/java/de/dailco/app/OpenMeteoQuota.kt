package de.dailco.app

import android.content.Context
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

// 90% of the documented free-service limits, in deliberately conservative whole units.
// The seven-day forecast requests 14 variable entries; reserve 2 units, search 1.
internal const val WEATHER_REQUEST_UNITS = 2
internal const val GEOCODING_REQUEST_UNITS = 1
internal data class QuotaWindow(val durationMs: Long, val limit: Int)
internal val OPEN_METEO_WINDOWS = listOf(
    QuotaWindow(60_000L, 540), QuotaWindow(3_600_000L, 4_500), QuotaWindow(86_400_000L, 9_000)
)
internal data class QuotaAttempt(val time: Long, val units: Int)
internal data class QuotaCount(val attempts: Int, val units: Int, val limit: Int)
internal data class QuotaSnapshot(val counts: List<QuotaCount>, val blockedUntil: Long, val response: MeteoResponseInfo? = null)
internal class OpenMeteoLimited : IllegalStateException("Open-Meteo: Abrufpause / request limit")

/** Pure sliding-window logic; future timestamps after a clock rollback count conservatively. */
internal data class QuotaLedger(
    val entries: List<QuotaAttempt> = emptyList(),
    val blockedUntil: Long = 0L
) {
    fun prune(now: Long): QuotaLedger = copy(entries = entries.filter { it.time > now - OPEN_METEO_WINDOWS.last().durationMs })
    fun snapshot(now: Long): QuotaSnapshot = QuotaSnapshot(OPEN_METEO_WINDOWS.map { window ->
        val active = entries.filter { it.time > now - window.durationMs }
        QuotaCount(active.size, active.sumOf { it.units }, window.limit)
    }, blockedUntil.takeIf { it > now } ?: 0L)
    fun reserve(now: Long, units: Int): QuotaLedger? {
        require(now >= 0 && units in 1..WEATHER_REQUEST_UNITS)
        val current = prune(now)
        val snap = current.snapshot(now)
        if (snap.blockedUntil > now || snap.counts.any { it.units + units > it.limit }) return null
        // Do not move request timestamps backwards when the device clock is corrected.
        val timestamp = maxOf(now, current.entries.lastOrNull()?.time ?: now)
        return current.copy(entries = current.entries + QuotaAttempt(timestamp, units))
    }
    fun encode(): String = buildString {
        append(blockedUntil)
        entries.forEach { append(';').append(it.time).append(',').append(it.units) }
    }
    companion object {
        fun decode(raw: String): QuotaLedger {
            val parts = raw.split(';')
            require(parts.size <= OPEN_METEO_WINDOWS.last().limit + 1)
            val until = parts.first().toLong().also { require(it >= 0) }
            val entries = parts.drop(1).map {
                val pair = it.split(',')
                require(pair.size == 2)
                QuotaAttempt(pair[0].toLong().also { n -> require(n >= 0) },
                    pair[1].toInt().also { n -> require(n in 1..WEATHER_REQUEST_UNITS) })
            }
            require(entries.zipWithNext().all { (a,b) -> a.time <= b.time })
            return QuotaLedger(entries, until)
        }
    }
}

internal fun parseRetryAfter(now: Long, header: String?): Long? {
    val value = header?.trim().orEmpty()
    val seconds = value.toLongOrNull()
    val parsed = if (seconds != null && seconds >= 0) {
        // Saturate on overflow instead of unintentionally allowing an immediate retry.
        if (seconds > (Long.MAX_VALUE - now) / 1000L) Long.MAX_VALUE else now + seconds * 1000L
    } else runCatching {
        ZonedDateTime.parse(value, DateTimeFormatter.RFC_1123_DATE_TIME).toInstant().toEpochMilli()
    }.getOrNull()
    return parsed
}

internal fun retryAfterDeadline(now: Long, header: String?, status: Int): Long {
    val fallback = now + if (status == 429) 15 * 60_000L else 5 * 60_000L
    return maxOf(fallback, parseRetryAfter(now, header) ?: fallback)
}

/** Persist the reservation BEFORE network I/O; cache eviction does not reset this ledger. */
internal class OpenMeteoQuota(context: Context) {
    private val pref = context.getSharedPreferences("open_meteo_quota", Context.MODE_PRIVATE)
    private fun read(): QuotaLedger = QuotaLedger.decode(pref.getString("ledger", "0") ?: error("Quota unavailable"))
    fun reserve(units: Int, forecastKey: String? = null): Unit = synchronized(lock) {
        val now = System.currentTimeMillis()
        val updated = read().reserve(now, units) ?: throw OpenMeteoLimited()
        val edit = pref.edit().putString("ledger", updated.encode())
        if (forecastKey != null) {
            val attempts = ForecastAttempts.decode(pref.getString("forecast_attempts", "") ?: error("Quota unavailable"))
            val next = attempts.reserve(now, forecastKey) ?: throw WeatherRefreshCooldown()
            edit.putString("forecast_attempts", next.encode())
        }
        check(edit.commit()) { "Open-Meteo: quota storage unavailable" }
    }
    fun observeResponse(endpoint: MeteoEndpoint, status: Int, headers: MeteoResponseHeaders): Unit = synchronized(lock) {
        val now = System.currentTimeMillis()
        val edit = pref.edit().putString("last_response", MeteoResponseInfo.from(now, endpoint, status, headers).encode())
        if (status == 429 || status == 503) {
            val old = read().prune(now)
            edit.putString("ledger", old.copy(blockedUntil = maxOf(old.blockedUntil,
                retryAfterDeadline(now, headers.retryAfter, status))).encode())
        }
        check(edit.commit()) { "Open-Meteo: quota storage unavailable" }
    }
    fun snapshot(): QuotaSnapshot = synchronized(lock) {
        read().snapshot(System.currentTimeMillis()).copy(
            response = MeteoResponseInfo.decode(pref.getString("last_response", "").orEmpty()))
    }
    private companion object { val lock = Any() }
}
