package de.dailco.app

import org.junit.Assert.*
import org.junit.Test
import java.time.Instant
import javax.crypto.KeyGenerator
import java.util.Base64

class Update094Test {
    private val now = 1_800_000_000_000L

    @Test fun documentedLimitsAndWeights() {
        assertEquals(listOf(540,4500,9000),OPEN_METEO_WINDOWS.map { it.limit })
        assertEquals(2,WEATHER_REQUEST_UNITS)
        assertEquals(1,GEOCODING_REQUEST_UNITS)
    }

    @Test fun minuteLimitCountsWeightedAttemptsAndExpiresExactly() {
        val ledger = QuotaLedger(List(270){QuotaAttempt(now,2)})
        assertEquals(270,ledger.snapshot(now).counts[0].attempts)
        assertEquals(540,ledger.snapshot(now).counts[0].units)
        assertNull(ledger.reserve(now+59_999,1))
        assertNotNull(ledger.reserve(now+60_000,2))
    }

    @Test fun minuteLimitDoesNotPermitPartialWeatherRequest() {
        val ledger=QuotaLedger(List(539){QuotaAttempt(now,1)})
        assertNull(ledger.reserve(now,2))
        assertEquals(540,ledger.reserve(now,1)!!.snapshot(now).counts[0].units)
    }

    @Test fun hourLimitAppliesIndependentlyOfMinute() {
        val ledger=QuotaLedger(List(2250){QuotaAttempt(now-3_599_999,2)})
        assertEquals(0,ledger.snapshot(now).counts[0].units)
        assertNull(ledger.reserve(now,1))
        assertNotNull(ledger.reserve(now+1,2))
    }

    @Test fun dayLimitAppliesIndependentlyOfHour() {
        val ledger=QuotaLedger(List(4500){QuotaAttempt(now-86_399_999,2)})
        assertEquals(0,ledger.snapshot(now).counts[1].units)
        assertNull(ledger.reserve(now,1))
        val next=ledger.reserve(now+1,2)!!
        assertEquals(1,next.entries.size)
        assertEquals(2,next.snapshot(now+1).counts[2].units)
    }

    @Test fun quotaRoundTripPersistsAttemptsAndPause() {
        val start=QuotaLedger().reserve(now,2)!!.reserve(now+1,1)!!.copy(blockedUntil=now+1000)
        val restored=QuotaLedger.decode(start.encode())
        assertEquals(start,restored)
        assertNull(restored.reserve(now+999,1))
        assertNotNull(restored.reserve(now+1000,1))
    }

    @Test fun quotaClockRollbackDoesNotResetCounts() {
        val ledger=QuotaLedger(listOf(QuotaAttempt(now,2)))
        assertEquals(2,ledger.snapshot(now-100000).counts[0].units)
        val next=ledger.reserve(now-100000,1)!!
        assertEquals(now,next.entries.last().time)
        assertEquals(3,next.snapshot(now-100000).counts[0].units)
    }

    @Test fun invalidQuotaRejectsInsteadOfResetting() {
        listOf("", "0;not-a-time,2", "0;123,0", "0;3,1;2,1").forEach {
            assertTrue(runCatching { QuotaLedger.decode(it) }.isFailure)
        }
    }

    @Test fun retryAfterSecondsAndConservativeFallback() {
        assertEquals(now+1_200_000,retryAfterDeadline(now,"1200",429))
        assertEquals(now+900_000,retryAfterDeadline(now,"1",429))
        assertEquals(now+300_000,retryAfterDeadline(now,null,503))
        assertEquals(now+900_000,retryAfterDeadline(now,"invalid",429))
    }

    @Test fun retryAfterHttpDate() {
        val start=Instant.parse("2026-12-31T12:00:00Z").toEpochMilli()
        val end=Instant.parse("2026-12-31T12:30:00Z").toEpochMilli()
        assertEquals(end,retryAfterDeadline(start,"Thu, 31 Dec 2026 12:30:00 GMT",429))
    }

    private fun key()=KeyGenerator.getInstance("AES").apply{init(256)}.generateKey()

    @Test fun localEnvelopeRoundTripAndRandomNonce() {
        val key=key()
        val secret="https://example.invalid/calendar?token=fictional-secret"
        val first=LocalEnvelope.seal(secret,"settings",key)
        val second=LocalEnvelope.seal(secret,"settings",key)
        assertFalse(first.contains(secret))
        assertNotEquals(first,second)
        assertEquals(secret,LocalEnvelope.open(first,"settings",key))
        assertEquals(secret,LocalEnvelope.open(second,"settings",key))
    }

    @Test fun localEnvelopeRejectsWrongPurposeAndKey() {
        val correctKey=key()
        val sealed=LocalEnvelope.seal("private test data","settings",correctKey)
        assertTrue(runCatching{LocalEnvelope.open(sealed,"cache",correctKey)}.isFailure)
        assertTrue(runCatching{LocalEnvelope.open(sealed,"settings",key())}.isFailure)
    }

    @Test fun localEnvelopeRejectsChangedCiphertext() {
        val key=key()
        val parts=LocalEnvelope.seal("private test data","settings",key).split(':').toMutableList()
        val bytes=Base64.getDecoder().decode(parts[2])
        bytes[0]=(bytes[0].toInt() xor 1).toByte()
        parts[2]=Base64.getEncoder().encodeToString(bytes)
        assertTrue(runCatching{LocalEnvelope.open(parts.joinToString(":"),"settings",key)}.isFailure)
    }
}
