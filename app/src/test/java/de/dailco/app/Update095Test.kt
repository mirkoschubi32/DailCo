package de.dailco.app

import org.junit.Assert.*
import org.junit.Test
import java.time.Instant

class Update095Test {
    private val now = 1_798_718_400_000L
    private val first = "a".repeat(64)
    private val second = "b".repeat(64)

    @Test fun weatherDefaultsToOnOpenAndManual() {
        assertEquals(0, Settings().intervals.weather)
        assertEquals(listOf(0, 30, 60, 120), weatherRefreshOptions)
        assertEquals(listOf(0, 1, 5, 10, 15, 30, 60, 120), refreshOptions)
    }

    @Test fun migratesOnlyFormerShortWeatherIntervals() {
        for (old in refreshOptions) {
            val settings = Settings(intervals=RefreshIntervals(old, 1, 5, 10, 15))
            val restored = Settings.decode(settings.json().toString())
            assertEquals(if(old in 1..15) 30 else old, restored.intervals.weather)
            assertEquals(settings.intervals.copy(weather=restored.intervals.weather), restored.intervals)
        }
    }

    @Test fun refreshModesUseIndependentFreshnessThresholds() {
        assertEquals(45 * 60_000L, WeatherRefreshMode.ON_OPEN.maxAgeMs(0))
        assertEquals(15 * 60_000L, WeatherRefreshMode.MANUAL.maxAgeMs(120))
        assertEquals(30 * 60_000L, WeatherRefreshMode.PERIODIC.maxAgeMs(30))
        assertEquals(60 * 60_000L, WeatherRefreshMode.PERIODIC.maxAgeMs(60))
        assertEquals(120 * 60_000L, WeatherRefreshMode.PERIODIC.maxAgeMs(120))
    }

    @Test fun cooldownSurvivesPersistenceEvenWithoutSuccessfulResponse() {
        val reserved = requireNotNull(ForecastAttempts().reserve(now, first))
        val reloaded = ForecastAttempts.decode(reserved.encode())
        assertEquals(reserved, reloaded)
        assertNull(reloaded.reserve(now+WEATHER_MIN_ATTEMPT_GAP_MS-1, first))
        assertNotNull(reloaded.reserve(now+WEATHER_MIN_ATTEMPT_GAP_MS, first))
        assertNull(reloaded.reserve(now-60_000, first))
    }

    @Test fun distinctLocationsAreIndependentAndOldAttemptsExpire() {
        val one = requireNotNull(ForecastAttempts().reserve(now, first))
        val both = requireNotNull(one.reserve(now+1, second))
        assertNull(both.reserve(now+2, first))
        assertNull(both.reserve(now+2, second))
        val later = requireNotNull(both.reserve(now+WEATHER_MIN_ATTEMPT_GAP_MS+1, first))
        assertEquals(setOf(first), later.times.keys)
    }

    @Test fun readsHeaderValuesAndPersistsExactSnapshot() {
        val headers = MeteoResponseHeaders.read(mapOf(
            "X-RateLimit-Limit" to "600", "X-RateLimit-Remaining" to "598.7",
            "X-RateLimit-Reset" to ((now+60_000)/1000).toString(),
            "Retry-After" to "120", "X-RateLimit-Window" to "60"
        )::get)
        val info = MeteoResponseInfo.from(now,MeteoEndpoint.FORECAST,429,headers)
        assertEquals("600",info.limit)
        assertEquals("598.7",info.remaining)
        assertEquals(now+60_000,info.resetAt!!)
        assertEquals(now+120_000,info.retryAt!!)
        assertEquals(60L,info.windowSeconds!!)
        assertEquals(info,MeteoResponseInfo.decode(info.encode()))
        assertEquals(now+900_000,retryAfterDeadline(now,headers.retryAfter,429))
    }

    @Test fun missingOrMalformedHeadersAreNotInvented() {
        val none = MeteoResponseInfo.from(now,MeteoEndpoint.GEOCODING,200,MeteoResponseHeaders())
        assertNull(none.limit)
        assertNull(none.remaining)
        assertNull(none.resetAt)
        assertNull(none.retryAt)
        assertNull(none.windowSeconds)
        assertEquals(none,MeteoResponseInfo.decode(none.encode()))
        val bad = MeteoResponseInfo.from(now,MeteoEndpoint.FORECAST,429,
            MeteoResponseHeaders("wrong","-1","bad","bad","0"))
        assertNull(bad.limit)
        assertNull(bad.remaining)
        assertNull(bad.resetAt)
        assertNull(bad.retryAt)
        assertNull(bad.windowSeconds)
        assertNull(MeteoResponseInfo.decode("invalid"))
    }

    @Test fun zeroRemainingAndRetryDateAreValid() {
        val start = Instant.parse("2026-12-31T12:00:00Z").toEpochMilli()
        val end = Instant.parse("2026-12-31T12:30:00Z").toEpochMilli()
        val info = MeteoResponseInfo.from(start,MeteoEndpoint.GEOCODING,503,
            MeteoResponseHeaders(remaining="0",retryAfter="Thu, 31 Dec 2026 12:30:00 GMT"))
        assertEquals("0",info.remaining)
        assertEquals(end,info.retryAt!!)
        assertEquals(end,retryAfterDeadline(start,"Thu, 31 Dec 2026 12:30:00 GMT",503))
    }
}
