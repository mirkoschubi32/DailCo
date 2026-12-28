package de.dailco.app

import org.junit.Assert.*
import org.junit.Test
import java.time.*

class Calendar09Test {
    private val source=CalendarSubscription("123e4567-e89b-12d3-a456-426614174000","Verein","https://example.org/private/token.ics")
    private val from=LocalDate.of(2026,12,28)
    private fun parse(vararg rows:String)=parseInternetCalendar(
        listOf("BEGIN:VCALENDAR","VERSION:2.0",*rows,"END:VCALENDAR").joinToString("\r\n"),
        source,from,from.plusDays(29),ZoneOffset.UTC)
    @Test fun ordinaryAllDayAndFoldedSummary(){
        val result=parse("BEGIN:VEVENT","UID:x","DTSTART;VALUE=DATE:20261228","DTEND;VALUE=DATE:20261229",
            "SUMMARY:Abfall\\, Papier","  und Pappe","END:VEVENT",
            "BEGIN:VEVENT","UID:y","DTSTART:20261228T120000Z","DURATION:PT1H","SUMMARY:Termin","END:VEVENT")
        assertFalse(result.incomplete);assertEquals(2,result.events.size)
        assertEquals("Abfall, Papier und Pappe",result.events.first().title)
        assertTrue(result.events.first().allDay);assertEquals(from,eventDate(result.events.first(),true))
        assertEquals(3_600_000L,result.events.last().end-result.events.last().start)
    }
    @Test fun weeklyExceptionsAndCancellation(){
        val result=parse("BEGIN:VEVENT","UID:series","DTSTART:20261228T120000Z","DURATION:PT1H",
            "RRULE:FREQ=WEEKLY;COUNT=4;BYDAY=MO","EXDATE:20270104T120000Z","SUMMARY:Training","END:VEVENT",
            "BEGIN:VEVENT","UID:series","RECURRENCE-ID:20270111T120000Z","DTSTART:20270112T120000Z","SUMMARY:Verschoben","END:VEVENT",
            "BEGIN:VEVENT","UID:series","RECURRENCE-ID:20270118T120000Z","STATUS:CANCELLED","END:VEVENT")
        assertFalse(result.incomplete)
        assertEquals(listOf("Training","Verschoben"),result.events.map{it.title})
        assertEquals(Instant.parse("2027-01-12T12:00:00Z").toEpochMilli(),result.events.last().start)
    }
    @Test fun unsupportedRulesAreFlaggedAndEmptyFeedIsValid(){
        assertFalse(parse().incomplete);assertEquals(0,parse().events.size)
        assertTrue(parse("BEGIN:VEVENT","UID:u","DTSTART:20261228T120000Z","RRULE:FREQ=HOURLY","SUMMARY:Test","END:VEVENT").incomplete)
    }
    @Test fun daylightSavingAndUrlNormalization(){
        val e=parse("BEGIN:VEVENT","UID:x","DTSTART;TZID=Europe/Berlin:20261228T090000","SUMMARY:Ort","END:VEVENT").events.single()
        assertEquals(Instant.parse("2026-12-28T08:00:00Z").toEpochMilli(),e.start)
        assertEquals("https://example.org/test.ics",normalizeCalendarUrl("webcal://example.org/test.ics"))
        assertFalse(source.copy(url="http://example.org/test.ics").valid())
    }
    @Test fun weatherWindowIncludesNextTwoDates(){
        val hours=(0..100).map{Hour(from.atStartOfDay().plusHours(it.toLong()),4.0,10,5.0,3)}
        val w=Weather(4.0,3,5.0,null,hours,emptyList(),ZoneOffset.UTC)
        val result=w.upcomingHours(from.atTime(22,35).toInstant(ZoneOffset.UTC))
        assertEquals(36,result.size)
        assertEquals(from.atTime(22,0),result.first().time)
        assertEquals(from.plusDays(2).atTime(9,0),result.last().time)
    }
    @Test fun schemaEightPreservesWasteCalendarAndSettings(){
        val waste=CalendarKey("Abfall","local","LOCAL")
        val old=Settings(wasteCalendars=listOf(waste),modules=Module.entries.map{ModuleConfig(it,it!=Module.CALENDAR)})
        val restored=Settings.decode(old.json().put("schema",8).toString())
        assertTrue(restored.dashboardModules.none{it.module==Module.WASTE})
        assertTrue(restored.dashboardModules.first{it.module==Module.CALENDAR}.enabled)
        assertEquals(listOf(waste),restored.selectedAndroidCalendars)
        assertFalse(restored.todoAutoScroll);assertEquals(360,restored.shoppingListHeight)
    }
    @Test fun schemaNineRoundTripAndRedactedBackup(){
        val settings=Settings(todoAutoScroll=true,shoppingAutoScroll=true,shoppingListHeight=600,calendarSubscriptions=listOf(source))
        assertEquals(settings,Settings.decode(settings.json().toString()))
        val plain=exportList(settings,BackupKind.ALL)
        assertFalse(plain.contains(source.url))
        assertEquals(settings,Settings.decode(plain,legacyCalendarSubscriptions=listOf(source)))
        assertTrue(Settings.decode(plain).calendarSubscriptions.isEmpty())
        assertThrows(IllegalArgumentException::class.java){Settings.decode(settings.copy(shoppingListHeight=9999).json().toString())}
    }
}
