package de.dailco.app

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.util.UUID

class Update091Test {
    private val sample=Feed("=Beispiel; \"ÄÖ\"", "https://example.org/rss?lang=de&mode=all", "Linux, Android\nTest", "'Sport", 12)
    private val old=Settings(userName="Alex",feeds=listOf(Feed("Alte Quelle","https://example.net/feed")),
        todos=listOf(Todo(UUID.randomUUID().toString(),"Beispielaufgabe")),
        calendarSubscriptions=listOf(CalendarSubscription(UUID.randomUUID().toString(),"Test","https://example.org/private/test.ics")),
        shoppingListHeight=480)

    @Test fun schemaNineMigrationKeepsExistingDataAndUsesNewDefaults(){
        val json=old.json().put("schema",9)
        listOf("allowedCommuteWeather","commuteMinTemp","newsListHeight","mailListHeight").forEach{json.remove(it)}
        val restored=Settings.decode(json.toString())
        assertEquals(old,restored)
        assertEquals(8,restored.commuteMinTemp)
        assertEquals(360,restored.newsListHeight)
        assertEquals(360,restored.mailListHeight)
        assertTrue(CommuteWeather.SUNNY in restored.allowedCommuteWeather)
        assertEquals(CommuteWeather.entries.toSet(),restored.allowedCommuteWeather)
    }

    @Test fun schemaTenRoundTripAndRedactedBackup(){
        val value=old.copy(allowedCommuteWeather=setOf(CommuteWeather.CLOUDY,CommuteWeather.RAIN),commuteMinTemp=12,newsListHeight=720,mailListHeight=180)
        assertEquals(10,value.json().getInt("schema"))
        assertEquals(value,Settings.decode(value.json().toString()))
        val withoutPrivateLinks=exportList(value,BackupKind.ALL)
        assertFalse(withoutPrivateLinks.contains(value.calendarSubscriptions.single().url))
        assertEquals(value,Settings.decode(withoutPrivateLinks,legacyCalendarSubscriptions=value.calendarSubscriptions))
        val noWeather=value.copy(allowedCommuteWeather=emptySet())
        assertEquals(noWeather,Settings.decode(noWeather.json().toString()))
    }

    @Test fun schemaTenRejectsInvalidHeightsAndThreshold(){
        assertThrows(IllegalArgumentException::class.java){Settings.decode(old.copy(newsListHeight=1).json().toString())}
        assertThrows(IllegalArgumentException::class.java){Settings.decode(old.copy(mailListHeight=9999).json().toString())}
        assertThrows(IllegalArgumentException::class.java){Settings.decode(old.copy(commuteMinTemp=41).json().toString())}
        assertThrows(IllegalArgumentException::class.java){Settings.decode(old.json().put("allowedCommuteWeather",JSONArray(listOf("SUNNY","SUNNY"))).toString())}
    }

    @Test fun newsJsonImportOnlyReplacesSubscriptions(){
        val source=old.copy(feeds=listOf(sample,Feed("Zweite","https://example.net/atom",limit=1)))
        val payload=exportList(source,BackupKind.NEWS)
        assertFalse(payload.contains(old.calendarSubscriptions.single().url))
        assertFalse(payload.contains(old.todos.single().title))
        val backup=decodeList(payload,BackupKind.NEWS)
        assertEquals(2,backup.count)
        assertEquals(old.copy(feeds=source.feeds),backup.applyTo(old))
    }

    @Test fun newsCsvRoundTripInBothLanguages(){
        for(language in listOf("de","en")){
            val source=old.copy(language=language,feeds=listOf(sample))
            val csv=exportCsv(source,BackupKind.NEWS)
            assertTrue(csv.startsWith("\uFEFF"))
            assertTrue(csv.contains("'=Beispiel"))
            assertEquals(source.feeds,decodeCsv(csv,BackupKind.NEWS,old).feeds)
            assertEquals(old.copy(feeds=source.feeds),decodeCsv(csv,BackupKind.NEWS,old).applyTo(old))
        }
    }

    @Test fun csvSupportsReorderedHeadersAndEmptySources(){
        val csv="URL,Article limit,Name,Exclude,Keywords\r\nhttps://example.org/feed,7,Beispiel,Sport,Linux\r\n"
        assertEquals(listOf(Feed("Beispiel","https://example.org/feed","Linux","Sport",7)),decodeCsv(csv,BackupKind.NEWS,old).feeds)
        val empty=exportCsv(old.copy(feeds=emptyList()),BackupKind.NEWS)
        assertEquals(old.copy(feeds=emptyList()),decodeCsv(empty,BackupKind.NEWS,old).applyTo(old))
    }

    @Test fun newsImportRejectsBrokenOrOversizedInput(){
        val header="Name;URL;Suchbegriffe;Ausschließen;Artikelanzahl\n"
        assertThrows(IllegalArgumentException::class.java){decodeCsv(header+"Beispiel;http://example.org/feed;;;6\n",BackupKind.NEWS,old)}
        assertThrows(IllegalArgumentException::class.java){decodeCsv(header+"Beispiel;https://example.org/feed;;;21\n",BackupKind.NEWS,old)}
        assertThrows(IllegalArgumentException::class.java){decodeCsv(header+"Beispiel;https://example.org/feed;;6\n",BackupKind.NEWS,old)}
        assertThrows(IllegalArgumentException::class.java){decodeCsv(header+(1..26).joinToString(""){"A;https://example.org/feed$it;;;6\n"},BackupKind.NEWS,old)}
        val source=JSONObject(exportList(old,BackupKind.NEWS))
        source.getJSONArray("items").getJSONObject(0).put("limit",2.5)
        assertThrows(IllegalArgumentException::class.java){decodeList(source.toString(),BackupKind.NEWS)}
        val wrong=exportList(old,BackupKind.TODO)
        assertThrows(IllegalArgumentException::class.java){decodeList(wrong,BackupKind.NEWS)}
    }

    private val day=LocalDate.of(2026,1,1)
    private fun forecast(vararg samples:Pair<Double,Int>):RideForecast{
        val hours=samples.mapIndexed{i,(temp,code)->Hour(day.atTime(7+i,0),temp,15,12.0,code)}
        return Weather(10.0,0,12.0,null,hours,emptyList(),ZoneId.of("Europe/Berlin")).rideForecast(day,LocalTime.of(7,30),30)
    }

    @Test fun commuteSmileyUsesAllRelevantHourlyConditionsAndStrictThreshold(){
        val good=forecast(9.0 to 0,10.0 to 3)
        val selected=setOf(CommuteWeather.SUNNY,CommuteWeather.CLOUDY)
        assertEquals(CommuteSuitability.MATCH,commuteSuitability(good,selected,8))
        // Precipitation probability is displayed separately, not silently equated with observed rain.
        assertEquals(15,good.maxRain)
        assertEquals(CommuteSuitability.NO_MATCH,commuteSuitability(forecast(8.0 to 0,9.0 to 3),selected,8))
        assertEquals(CommuteSuitability.NO_MATCH,commuteSuitability(forecast(12.0 to 0,7.0 to 3),selected,8))
        assertEquals(CommuteSuitability.NO_MATCH,commuteSuitability(forecast(12.0 to 0,12.0 to 61),selected,8))
        assertEquals(CommuteSuitability.NO_MATCH,commuteSuitability(good,emptySet(),8))
        assertEquals(CommuteSuitability.MATCH,commuteSuitability(forecast(12.0 to 61,12.0 to 81),setOf(CommuteWeather.RAIN),8))
        assertEquals(CommuteSuitability.MATCH,commuteSuitability(forecast(12.0 to 0,12.0 to 61),DEFAULT_COMMUTE_WEATHER,8))
    }

    @Test fun commuteNeverPositiveWithMissingInvalidOrOfflineWeather(){
        val good=forecast(9.0 to 0,10.0 to 3)
        assertEquals(CommuteSuitability.UNKNOWN,commuteSuitability(good,DEFAULT_COMMUTE_WEATHER,8,offline=true))
        assertEquals(CommuteSuitability.UNKNOWN,commuteSuitability(forecast(9.0 to 0),DEFAULT_COMMUTE_WEATHER,8))
        assertEquals(CommuteSuitability.UNKNOWN,commuteSuitability(forecast(9.0 to 0,Double.NaN to 3),DEFAULT_COMMUTE_WEATHER,8))
        assertEquals(CommuteSuitability.UNKNOWN,commuteSuitability(forecast(9.0 to 0,10.0 to -1),DEFAULT_COMMUTE_WEATHER,8))
    }
}
