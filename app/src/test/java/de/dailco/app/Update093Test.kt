package de.dailco.app

import org.junit.Assert.*
import org.junit.Test
import org.json.JSONObject
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

class Update093Test {
    private val item=ShoppingItem(UUID.randomUUID().toString(),"Haferflocken",true,"Vorrat","2 × 500 g")
    private val settings=Settings(shopping=listOf(item),shoppingCategories=listOf("Vorrat"))

    @Test fun settingsSchemaElevenPreservesQuantity(){
        assertEquals(11,settings.json().getInt("schema"))
        assertEquals(settings,Settings.decode(settings.json().toString()))
    }
    @Test fun schemaTenMigratesQuantityToEmpty(){
        val legacy=settings.json().put("schema",10)
        legacy.getJSONArray("shopping").getJSONObject(0).remove("quantity")
        assertEquals(settings.copy(shopping=listOf(item.copy(quantity=""))),Settings.decode(legacy.toString()))
    }
    @Test fun quantitySurvivesJsonAndGermanEnglishCsv(){
        val json=decodeList(exportList(settings,BackupKind.SHOPPING),BackupKind.SHOPPING).shopping.single()
        assertEquals(item.copy(id=json.id),json)
        for(language in listOf("de","en")){
            val source=settings.copy(language=language,shopping=listOf(item.copy(quantity="- 2; 500 g")))
            val csv=decodeCsv(exportCsv(source,BackupKind.SHOPPING),BackupKind.SHOPPING,source).shopping.single()
            assertEquals(source.shopping.single().copy(id=csv.id),csv)
        }
    }
    @Test fun oldListFilesStillImport(){
        val json=JSONObject(exportList(settings,BackupKind.SHOPPING)).put("schema",1)
        json.getJSONArray("items").getJSONObject(0).remove("quantity")
        assertEquals("",decodeList(json.toString(),BackupKind.SHOPPING).shopping.single().quantity)
        assertEquals("",decodeCsv("Artikel;Kategorie;Priorität\nBrot;;Ja",BackupKind.SHOPPING,Settings()).shopping.single().quantity)
    }
    @Test fun invalidQuantityRejected(){
        assertThrows(IllegalArgumentException::class.java){checkedQuantity("x".repeat(41))}
        assertThrows(IllegalArgumentException::class.java){checkedQuantity("1\n2")}
    }
    @Test fun dayNightUsesForecastPlaceTimes(){
        val day=LocalDate.of(2026,12,30)
        val d=DailyWeather(day,1.0,8.0,20,2,day.atTime(8,0),day.atTime(16,0))
        val w=Weather(3.0,2,5.0,null,emptyList(),listOf(d),ZoneId.of("Europe/Berlin"))
        assertFalse(w.isDayAt(day.atTime(7,59)))
        assertTrue(w.isDayAt(day.atTime(8,0)))
        assertFalse(w.isDayAt(day.atTime(16,0)))
        assertTrue(w.isDayAt(day.plusDays(2).atStartOfDay()))
        assertNotEquals(symbol(0,true),symbol(0,false))
        assertNotEquals(symbol(2,true),symbol(2,false))
        assertEquals(symbol(61,true),symbol(61,false))
    }
    private val first="Dies ist ein frei erfundener längerer Testabsatz für die lokale Artikelvorschau, ohne echte Nachrichten oder geschützte Inhalte."
    private val second="Ein zweiter Absatz enthält gen&uuml;gend Text &amp; Sonderzeichen, damit der Lesemodus eine vollständige Vorschau erkennen kann."
    @Test fun articleReaderExtractsVisibleParagraphsOnly(){
        val html="<html><body><nav><p>Navigation</p></nav><article><p>$first</p><script>var x='<p>SECRET</p>';</script><div hidden><p>HIDDEN</p></div><img src='https://example.org/a.png'><p>$second</p></article></body></html>"
        val text=extractArticleText(html)!!.text
        assertTrue(text.contains(first));assertTrue(text.contains("genügend Text & Sonderzeichen"))
        listOf("Navigation","SECRET","HIDDEN","example.org").forEach{assertFalse(text.contains(it))}
    }
    @Test fun readerFallsBackOnPaywallAndMissingText(){
        assertNull(extractArticleText("<article><p>Short</p></article>"))
        assertNull(extractArticleText("<article><p>$first</p><p>$second</p><div class='paywall'>Subscribe</div></article>"))
        assertNull(extractArticleText("<html><p>$first</p><p>$second</p></html>"))
    }
    @Test fun readStatusTargetsOnlyMatchingUidAndValidity(){
        val h=MailHeader(12,34,"a","test",null,true)
        val other=h.copy(uid=13)
        val inbox=Inbox("test",8,listOf(h,other),0)
        val result=applyMailStatus(inbox,MailStatusUpdate(12,34,false,7))
        assertEquals(7,result.unread)
        assertFalse(result.messages.first().unread);assertTrue(result.messages.last().unread)
        assertEquals(inbox,applyMailStatus(inbox,MailStatusUpdate(12,35,false,7)))
        assertFalse(sameMailIdentity(h,34,0))
    }
}
