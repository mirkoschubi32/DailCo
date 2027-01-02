package de.dailco.app

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset

class UpdateTest {
    private val task = Todo("123e4567-e89b-12d3-a456-426614174000","Biotonne rausstellen",true)

    @Test fun backupRoundTrip() {
        val original=Settings(
            userName="Test",
            location=Location("Teststadt",48.0,9.0),
            bitcoinPeriod=BitcoinPeriod.THREE_MONTHS,
            todos=listOf(task),
            intervals=RefreshIntervals(30,0,10,30,120),
            showWeeklyForecast=false,
            theme="custom",
            palette=CustomPalette("#15212D","#203040","#F1F4F7"),
            modules=Module.entries.reversed().map { ModuleConfig(it,it!=Module.WEATHER) },
            calendars=listOf(CalendarKey("Privat","local","LOCAL")),
            wasteCalendars=listOf(CalendarKey("Abfall","local","LOCAL")),
            feeds=listOf(Feed("Beispiel","https://example.org/rss","Linux","Sport",3),Feed("Zweite Quelle","https://example.net/rss",limit=12))
        )
        assertEquals(original,Settings.decode(original.json().toString()))
    }

    @Test fun legacyBackupPreservesExistingTasksAndModuleOrder() {
        val original=Settings(userName="Test",commuteThere="07:30",modules=Module.entries.reversed().map{ModuleConfig(it,it!=Module.NEWS)})
        val legacy=original.json()
        legacy.put("schema",1).put("newsLimit",6)
        legacy.remove("todos");legacy.remove("bitcoinPeriod");legacy.remove("intervals")
        legacy.put("modules",JSONArray(original.modules.filter{it.module!=Module.TODO && it.module!=Module.MAIL && it.module!=Module.SHOPPING&&it.module!=Module.NOTES}.map {
            JSONObject().put("id",it.module.name).put("enabled",it.enabled)
        }))
        val migrated=Settings.decode(legacy.toString(),listOf(task))
        assertEquals("07:30",migrated.commuteThere)
        assertEquals(original.modules.filter{it.module!=Module.TODO && it.module!=Module.MAIL && it.module!=Module.SHOPPING&&it.module!=Module.NOTES}+ModuleConfig(Module.TODO)+ModuleConfig(Module.MAIL)+ModuleConfig(Module.SHOPPING)+ModuleConfig(Module.NOTES),migrated.modules)
        assertEquals(BitcoinPeriod.DAY,migrated.bitcoinPeriod)
        assertEquals(listOf(task),migrated.todos)
    }

    @Test fun schemaTwoMigrationPreservesTodosAndModuleOrder() {
        val original=Settings(
            userName="Alex",todos=listOf(task),bitcoinPeriod=BitcoinPeriod.YEAR,
            modules=Module.entries.reversed().map { ModuleConfig(it,it!=Module.WEATHER) }
        )
        val oldModules=original.modules.filter { it.module!=Module.MAIL && it.module!=Module.SHOPPING && it.module!=Module.NOTES }
        val legacy=original.json().put("schema",2).put("newsLimit",6)
            .put("modules",JSONArray(oldModules.map { JSONObject().put("id",it.module.name).put("enabled",it.enabled) }))
        legacy.remove("intervals")
        val migrated=Settings.decode(legacy.toString())
        assertEquals(oldModules+ModuleConfig(Module.MAIL)+ModuleConfig(Module.SHOPPING)+ModuleConfig(Module.NOTES),migrated.modules)
        assertEquals(listOf(task),migrated.todos)
        assertEquals(BitcoinPeriod.YEAR,migrated.bitcoinPeriod)
        assertEquals(RefreshIntervals(),migrated.intervals)
        assertEquals("Alex",migrated.userName)
    }

    @Test fun schemaThreeMigrationCopiesFormerGlobalLimitToEveryFeed() {
        val original=Settings(
            userName="Alex",todos=listOf(task),intervals=RefreshIntervals(30,5,10,30,60),
            feeds=listOf(Feed("A","https://example.org/a","Tech","Sport"),Feed("B","https://example.org/b")),
            modules=Module.entries.reversed().map{ModuleConfig(it,it!=Module.WEATHER)}
        )
        val old=original.json().put("schema",3).put("newsLimit",4)
        val modules=original.modules.filter{it.module!=Module.SHOPPING&&it.module!=Module.NOTES}
        old.put("modules",JSONArray(modules.map{JSONObject().put("id",it.module.name).put("enabled",it.enabled)}))
        val oldFeeds=old.getJSONArray("feeds")
        for(i in 0 until oldFeeds.length())oldFeeds.getJSONObject(i).remove("limit")
        val migrated=Settings.decode(old.toString())
        assertEquals(original.feeds.map{it.copy(limit=4)},migrated.feeds)
        assertEquals(original.todos,migrated.todos)
        assertEquals(modules+ModuleConfig(Module.SHOPPING)+ModuleConfig(Module.NOTES),migrated.modules)
        assertEquals(original.intervals,migrated.intervals)
        assertEquals(migrated,Settings.decode(migrated.json().toString()))
    }

    @Test fun schemaFourMigrationPreservesPreferences() {
        val old=Settings(userName="Alex",theme="dark",todos=listOf(task),
            feeds=listOf(Feed("A","https://example.org/a",limit=4)),intervals=RefreshIntervals(30,5,10,30,60))
        val json=old.json().put("schema",4)
        json.put("modules",JSONArray(old.modules.filter{it.module!=Module.SHOPPING&&it.module!=Module.NOTES}.map{JSONObject().put("id",it.module.name).put("enabled",it.enabled)}))
        json.remove("palette");json.remove("showWeeklyForecast")
        val migrated=Settings.decode(json.toString())
        assertEquals(old,migrated)
        assertTrue(migrated.showWeeklyForecast)
        assertEquals(CustomPalette(),migrated.palette)
    }

    @Test fun schemaFiveMigrationPreservesColorsAndNewShopping() {
        val old=Settings(theme="custom",palette=CustomPalette("#15212D","#203040","#F1F4F7"),todos=listOf(task),
            showWeeklyForecast=false)
        val json=old.json().put("schema",5)
        json.getJSONObject("palette").remove("cardText")
        json.put("modules",JSONArray(old.modules.filter{it.module!=Module.SHOPPING&&it.module!=Module.NOTES}.map{JSONObject().put("id",it.module.name).put("enabled",it.enabled)}))
        val shopping=listOf(ShoppingItem(task.id,"Hafermilch",true))
        val migrated=Settings.decode(json.toString(),legacyShopping=shopping,legacyShoppingExpanded=true)
        assertEquals(old.copy(shopping=shopping,shoppingExpanded=true),migrated)
        assertEquals(old.palette.text,migrated.palette.cardText)
        assertEquals(30,migrated.commuteThereMinutes)
    }

    @Test fun shoppingSupports500EntriesAndBackup() {
        val items=(1..MAX_SHOPPING_ITEMS).map{ShoppingItem(java.util.UUID(0,it.toLong()).toString(),"Artikel $it",it%3==0)}
        val s=Settings(shopping=items,shoppingExpanded=true,commuteThereMinutes=18,commuteBackMinutes=25)
        assertEquals(s,Settings.decode(s.json().toString()))
        assertThrows(IllegalArgumentException::class.java){
            Settings.decode(s.copy(shopping=items+ShoppingItem(java.util.UUID(1,1).toString(),"Zu viel")).json().toString())
        }
        assertThrows(IllegalArgumentException::class.java){Settings.decode(s.copy(shopping=listOf(items.first(),items.first())).json().toString())}
    }

    @Test fun shoppingPriorityIsStableAndReversible() {
        val items=(1..4).map{ShoppingItem(java.util.UUID(0,it.toLong()).toString(),"$it")}
        val marked=items.map{it.copy(prioritized=it.title in listOf("2","4"))}
        assertEquals(listOf("2","4","1","3"),sortedShopping(marked).map{it.title})
        assertEquals(items,sortedShopping(marked.map{it.copy(prioritized=false)}))
    }

    @Test fun mixedColorsAndHslConversion() {
        assertTrue(CustomPalette("#30475E","#F9DDA9","#E2E8F0","#30475E").readable())
        assertFalse(CustomPalette("#30475E","#F9DDA9","#E2E8F0","#E2E8F0").readable())
        assertFalse(CustomPalette("#30475E","#F9DDA9","#30475E","#30475E").readable())
        for(hex in listOf("#FFFFFF","#000000","#808080","#30475E","#F9DDA9","#E2E8F0","#FF0000","#00FF00","#0000FF","#F32196")) {
            assertEquals(hex,hexToHsl(hex).toHex())
        }
        assertEquals("#FF0000",HslColor(360f,100f,50f).toHex())
        assertEquals("#808080",HslColor(240f,0f,50f).toHex())
    }

    @Test fun validatesCommuteDurations() {
        assertTrue(validCommuteDuration(1))
        assertTrue(validCommuteDuration(180))
        assertFalse(validCommuteDuration(0))
        assertThrows(IllegalArgumentException::class.java){
            Settings.decode(Settings(commuteThereMinutes=181).json().toString())
        }
    }

    @Test fun schemaSixMigrationAndNewSettingsRoundTrip() {
        val old=Settings(userName="Alex",shopping=listOf(ShoppingItem(task.id,"Äpfel",true)),shoppingExpanded=true)
        val json=old.json().put("schema",6)
        json.put("modules",JSONArray(old.modules.filter{it.module!=Module.NOTES}.map{JSONObject().put("id",it.module.name).put("enabled",it.enabled)}))
        json.remove("shoppingCategories");json.remove("shoppingAlphabetical");json.remove("calendarDays")
        json.getJSONArray("shopping").getJSONObject(0).remove("category")
        assertEquals(old,Settings.decode(json.toString()))
        val customized=old.copy(shoppingCategories=listOf("Obst"),shopping=old.shopping.map{it.copy(category="Obst")},shoppingAlphabetical=true,calendarDays=14)
        assertEquals(customized,Settings.decode(customized.json().toString()))
    }

    @Test fun schemaSevenMigrationAndNewFeaturesRoundTrip(){
        val note=Note(task.id,"Mehrzeilige\nNotiz")
        val old=Settings(userName="Alex",todos=listOf(task),shopping=listOf(ShoppingItem(task.id,"Apfel",true,"Obst")),shoppingCategories=listOf("Obst"))
        val json=old.json().put("schema",7)
        json.put("modules",JSONArray(old.modules.filter{it.module!=Module.NOTES}.map{JSONObject().put("id",it.module.name).put("enabled",it.enabled)}))
        assertEquals(old,Settings.decode(json.toString()))
        assertEquals(listOf(note),Settings.decode(json.toString(),legacyNotes=listOf(note)).notes)
        val current=old.copy(notes=listOf(note),moduleColors=mapOf(Module.TODO to "#E1D2F3"),collapsedModules=setOf(Module.MAIL,Module.NEWS),
            secondLocation=Location("Berlin",52.52,13.41),showHourlyForecast=false,commuteMode=CommuteMode.SCOOTER,newsNewestFirst=true)
        assertEquals(current,Settings.decode(current.json().toString()))
        assertTrue(noteMatches(note.text,"NOTIZ"))
        assertFalse(noteMatches(note.text,"Apfel"))
        assertThrows(IllegalArgumentException::class.java){Settings.decode(current.copy(moduleColors=mapOf(Module.WEATHER to "invalid")).json().toString())}
    }

    @Test fun remainingRainUsesOnlyOverlappingHoursThroughMidnight(){
        val day=LocalDate.parse("2026-12-28")
        val hours=(0..24).map{h->Hour(day.atStartOfDay().plusHours(h.toLong()),7.0,when(h){10->100;19->30;24->60;else->10},12.0,3)}
        val w=Weather(7.0,3,12.0,null,hours,emptyList(),ZoneOffset.UTC)
        val at=day.atTime(18,30).toInstant(ZoneOffset.UTC)
        assertEquals(RemainingRain(60,true),w.remainingRain(at))
        assertEquals(RemainingRain(30,false),w.copy(hours=hours.dropLast(1)).remainingRain(at))
        assertEquals(RemainingRain(60,true),w.remainingRain(day.atTime(23,59).toInstant(ZoneOffset.UTC)))
        assertEquals(RemainingRain(100,true),w.remainingRain(day.atTime(9,0).toInstant(ZoneOffset.UTC)))
    }

    @Test fun encryptedBackupAuthenticatesAndIncludesMailOnlyWhenEncrypted(){
        val account=MailAccount(task.id,"Test","imap.example.org",993,"test@example.org","Dummy-secret-678!")
        val settings=Settings(notes=listOf(Note(task.id,"Testnotiz")),todos=listOf(task))
        val secret="Test-Backup-Passphrase"
        val encrypted=encryptFullBackup(settings,listOf(account),secret.toCharArray())
        assertFalse(encrypted.contains(account.password))
        assertFalse(encrypted.contains(account.username))
        assertFalse(exportList(settings,BackupKind.ALL).contains(account.password))
        assertNotEquals(encrypted,encryptFullBackup(settings,listOf(account),secret.toCharArray()))
        val restored=decryptFullBackup(encrypted,secret.toCharArray())
        assertEquals(settings,restored.settings)
        assertEquals(account.password,restored.accounts.single().password)
        assertEquals(account.username,restored.accounts.single().username)
        assertThrows(Exception::class.java){decryptFullBackup(encrypted,"Falsches-Passwort".toCharArray())}
        val tampered=JSONObject(encrypted)
        val bytes=java.util.Base64.getDecoder().decode(tampered.getString("ciphertext"))
        bytes[0]=(bytes[0].toInt() xor 1).toByte()
        tampered.put("ciphertext",java.util.Base64.getEncoder().encodeToString(bytes))
        assertThrows(Exception::class.java){decryptFullBackup(tampered.toString(),secret.toCharArray())}
    }

    @Test fun priorityAboveCategoriesAndAlphabeticalWithinGroups() {
        val items=listOf(
            ShoppingItem(java.util.UUID(0,1).toString(),"Zucker",false,"Trocken"),
            ShoppingItem(java.util.UUID(0,2).toString(),"Banane",true,"Obst"),
            ShoppingItem(java.util.UUID(0,3).toString(),"Nudeln",false,"Trocken"),
            ShoppingItem(java.util.UUID(0,4).toString(),"Apfel",true,"Obst"),
            ShoppingItem(java.util.UUID(0,5).toString(),"Karotte",false,"Obst"),
            ShoppingItem(java.util.UUID(0,6).toString(),"Seife")
        )
        val categories=listOf("Trocken","Obst")
        val grouped=shoppingGroups(items,categories,true,java.util.Locale.GERMAN)
        assertEquals(listOf("priority","category:Trocken","category:Obst","category:"),grouped.map{it.key})
        assertEquals(listOf("Apfel","Banane","Nudeln","Zucker","Karotte","Seife"),grouped.flatMap{it.items}.map{it.title})
        assertEquals(listOf("Banane","Apfel","Zucker","Nudeln","Karotte","Seife"),shoppingGroups(items,categories,false,java.util.Locale.GERMAN).flatMap{it.items}.map{it.title})
        val unmarked=items.map{if(it.title=="Apfel")it.copy(prioritized=false) else it}
        assertEquals(listOf("Apfel","Karotte"),shoppingGroups(unmarked,categories,true,java.util.Locale.GERMAN).first{it.label=="Obst"}.items.map{it.title})
    }

    @Test fun listBackupImportsOnlySelectedList() {
        val original=Settings(userName="Alex",todos=listOf(task),shoppingCategories=listOf("Obst"),shoppingAlphabetical=true,
            shopping=listOf(ShoppingItem(task.id,"Äpfel",true,"Obst")),shoppingExpanded=true)
        val shopping=decodeList(exportList(original,BackupKind.SHOPPING),BackupKind.SHOPPING)
        val updated=shopping.applyTo(original)
        assertEquals(original.shopping.map{it.copy(id="")},updated.shopping.map{it.copy(id="")})
        assertEquals(original.copy(shopping=updated.shopping),updated)
        val todos=decodeList(exportList(original,BackupKind.TODO),BackupKind.TODO).applyTo(original)
        assertEquals(original.todos.map{it.copy(id="")},todos.todos.map{it.copy(id="")})
        assertEquals(original.copy(todos=todos.todos),todos)
        assertThrows(IllegalArgumentException::class.java){decodeList(exportList(original,BackupKind.SHOPPING),BackupKind.TODO)}
        assertThrows(IllegalArgumentException::class.java){decodeList(exportList(original.copy(shoppingCategories=emptyList()),BackupKind.SHOPPING),BackupKind.SHOPPING)}
        assertThrows(IllegalArgumentException::class.java){decodeList(exportList(original.copy(shoppingCategories=listOf("Obst","obst")),BackupKind.SHOPPING),BackupKind.SHOPPING)}
    }

    @Test fun palettesRequireOpaqueValidReadableColors() {
        assertTrue(CustomPalette().readable())
        assertTrue(CustomPalette.DARK.readable())
        assertEquals(21.0,contrastRatio("#000000","#FFFFFF"),0.00001)
        assertFalse(CustomPalette("#FFFFFF","#FFFFFF","#EEEEEE").readable())
        assertFalse(CustomPalette("#FFFFFF","#000000","#FFFFFF").readable())
        assertFalse(validHexColor("#80FFFFFF"))
        assertFalse(validHexColor("#ZZZZZZ"))
        assertThrows(IllegalArgumentException::class.java){
            Settings.decode(Settings(theme="custom",palette=CustomPalette("#FFFFFF","#FFFFFF","#EEEEEE")).json().toString())
        }
        assertThrows(IllegalArgumentException::class.java){
            Settings.decode(Settings(palette=CustomPalette(background="bad")).json().toString())
        }
    }

    @Test fun providersGroupedInConfiguredOrderWithDatesWithinEachGroup() {
        val a=Feed("99 Bitcoin","https://example.org/a",limit=3)
        val b=Feed("UseBitcoin","https://example.org/b",limit=2)
        val rows=listOf(Article("B newer","https://example.org/b/2",b.name,40),
            Article("A recent","https://example.org/a/2",a.name,30),
            Article("B older","https://example.org/b/1",b.name,20),
            Article("A older","https://example.org/a/1",a.name,10))
        val groups=groupedNews(listOf(a,b),rows)
        assertEquals(listOf(a.name,b.name),groups.map{it.first})
        assertEquals(listOf("A recent","A older"),groups[0].second.map{it.title})
        assertEquals(listOf("B newer","B older"),groups[1].second.map{it.title})
        assertEquals(rows.toSet(),groups.flatMap{it.second}.toSet())
    }

    @Test fun rejectsInvalidPerFeedLimit() {
        val invalid=Settings(feeds=listOf(Feed("A","https://example.org/rss",limit=21))).json()
        assertThrows(IllegalArgumentException::class.java){Settings.decode(invalid.toString())}
    }

    @Test fun sourceLimitsAreIndependentAndNewestFirst() {
        val a=Feed("A","https://example.org/a",limit=2)
        val b=Feed("B","https://example.org/b",limit=3)
        fun article(feed:Feed,id:Int,date:Long)=Article("$id","${feed.url}/$id",feed.name,date)
        val rows=mergeLimitedArticles(listOf(
            a to listOf(article(a,1,1),article(a,2,20),article(a,3,30),article(a,3,30)),
            b to listOf(article(b,1,3),article(b,2,4),article(b,3,5),article(b,4,6))
        ))
        assertEquals(5,rows.size)
        assertEquals(2,rows.count{it.source=="A"})
        assertEquals(3,rows.count{it.source=="B"})
        assertEquals(listOf(30L,20L,6L,5L,4L),rows.map{it.published})
        val same=article(a,3,30)
        assertEquals(listOf(same),mergeLimitedArticles(listOf(a to listOf(same),b to listOf(same.copy(source="B")))))
    }

    private fun weatherFixture():String {
        val first=LocalDate.parse("2026-12-27")
        val days=(0L..6L).map{first.plusDays(it)}
        val times=days.flatMap{date->(0..23).map{date.atTime(it,0)}}
        val daily=JSONObject()
            .put("time",JSONArray(days.map{it.toString()}))
            .put("temperature_2m_min",JSONArray((0..6).map{it-6}))
            .put("temperature_2m_max",JSONArray((0..6).map{it+1}))
            .put("precipitation_probability_max",JSONArray((0..6).map{it*10}))
            .put("weather_code",JSONArray(listOf(0,1,3,61,73,3,2)))
            .put("sunrise",JSONArray(days.map{it.atTime(8,10).toString()}))
            .put("sunset",JSONArray(days.map{it.atTime(16,30).toString()}))
        val hourly=JSONObject()
            .put("time",JSONArray(times.map{it.toString()}))
            .put("temperature_2m",JSONArray(times.map{it.dayOfMonth+it.hour/100.0}))
            .put("precipitation_probability",JSONArray(times.map{it.hour}))
            .put("wind_speed_10m",JSONArray(times.map{it.hour+1}))
            .put("weather_code",JSONArray(times.map{3}))
        val current=JSONObject().put("temperature_2m",2).put("weather_code",3)
            .put("wind_speed_10m",12).put("time",first.atTime(12,0).toString())
        return JSONObject().put("timezone","Europe/Berlin").put("current",current)
            .put("daily",daily).put("hourly",hourly).toString()
    }

    @Test fun dailyAmountsDistinguishDryDaysFromMissingValues() {
        val fixture = JSONObject(weatherFixture())
        assertNull(parseWeather(fixture.toString()).days.first().precipitationMm)
        fixture.getJSONObject("daily").put("precipitation_sum", JSONArray("[0,2.4,null,-1]"))
        assertEquals(listOf(0.0,2.4,null,null,null,null,null),
            parseWeather(fixture.toString()).days.map { it.precipitationMm })
    }

    @Test fun weatherParsesSevenDaysAndFourCommuteDates() {
        val w=parseWeather(weatherFixture())
        val first=LocalDate.parse("2026-12-27")
        assertEquals(7,w.days.size)
        assertEquals(168,w.hours.size)
        assertEquals(first.plusDays(6),w.days.last().date)
        assertEquals(7.0,w.dayOn(first.plusDays(6))!!.high,0.001)
        assertEquals(60,w.days.last().risk)
        assertEquals(61,w.dayOn(first.plusDays(3))!!.code)
        for(i in 0L..3L) {
            val date=first.plusDays(i)
            val there=w.hourAt(date,LocalTime.parse("06:30"))!!
            val back=w.hourAt(date,LocalTime.parse("16:00"))!!
            assertEquals(date,there.time.toLocalDate())
            assertEquals(6,there.time.hour)
            assertEquals(16,back.time.hour)
            assertEquals(date.dayOfMonth+0.06,there.temp,0.0001)
            assertEquals(16,back.rain)
        }
        // An offline cache loaded after midnight must not relabel yesterday as today.
        val nextLocalDay=w.localDate(Instant.parse("2026-12-27T23:10:00Z"))
        assertEquals(first.plusDays(1),nextLocalDay)
        assertEquals(nextLocalDay,w.hourAt(nextLocalDay,LocalTime.of(6,30))!!.time.toLocalDate())
        assertNull(w.dayOn(first.plusDays(7)))
        assertNull(w.hourAt(first.minusDays(1),LocalTime.of(6,30)))
    }

    @Test fun rideUsesOverlappingPrecedingHourIntervals() {
        val w=parseWeather(weatherFixture())
        val first=LocalDate.parse("2026-12-27")
        val ride=w.rideForecast(first,LocalTime.of(7,30),30)
        assertEquals(listOf(first.atTime(8,0)),ride.intervalEnds)
        assertEquals(8,ride.maxRain)
        assertEquals(7,ride.departure!!.time.hour)
        assertTrue(ride.complete)
        assertEquals(9,w.rideForecast(first,LocalTime.of(7,30),31).maxRain)
        assertEquals(8,w.rideForecast(first,LocalTime.of(7,0),60).maxRain)
        val overnight=w.rideForecast(first,LocalTime.of(23,30),60)
        assertEquals(listOf(first.plusDays(1).atTime(0,0),first.plusDays(1).atTime(1,0)),overnight.intervalEnds)
        assertEquals(1,overnight.maxRain)
        val partial=w.copy(hours=w.hours.filterNot{it.time==first.atTime(8,0)})
        assertFalse(partial.rideForecast(first,LocalTime.of(7,30),31).complete)
        assertEquals(9,partial.rideForecast(first,LocalTime.of(7,30),31).maxRain)
        assertEquals(-1,partial.rideForecast(first,LocalTime.of(7,30),30).maxRain)
    }

    @Test fun weatherHandlesMissingDailyValuesWithoutInventingForecasts() {
        val fixture=JSONObject(weatherFixture())
        fixture.getJSONObject("daily").getJSONArray("temperature_2m_min").put(2,JSONObject.NULL)
        fixture.getJSONObject("daily").getJSONArray("precipitation_probability_max").put(2,JSONObject.NULL)
        fixture.getJSONObject("daily").getJSONArray("sunrise").put(2,JSONObject.NULL)
        val w=parseWeather(fixture.toString())
        assertTrue(w.days[2].low.isNaN())
        assertEquals(-1,w.days[2].risk)
        assertNull(w.days[2].sunrise)
    }

    @Test fun greetingAtEveryHour() {
        val expected=listOf("Gute Nacht","Gute Nacht","Gute Nacht","Gute Nacht","Gute Nacht",
            "Guten Morgen","Guten Morgen","Guten Morgen","Guten Morgen","Guten Morgen",
            "Guten Mittag","Guten Mittag","Guten Mittag","Guten Mittag",
            "Guten Nachmittag","Guten Nachmittag","Guten Nachmittag","Guten Nachmittag","Guten Nachmittag",
            "Guten Abend","Guten Abend","Guten Abend","Guten Abend","Gute Nacht")
        assertEquals(expected,(0..23).map{greeting(it,"de")})
        assertEquals("Good night",greeting(0,"en"))
        assertEquals("Good morning",greeting(5,"en"))
        assertEquals("Good day",greeting(10,"en"))
        assertEquals("Good afternoon",greeting(14,"en"))
        assertEquals("Good evening",greeting(19,"en"))
        assertEquals("Good night",greeting(23,"en"))
    }

    @Test fun invalidRefreshIntervalRejected() {
        val backup=Settings().json()
        backup.getJSONObject("intervals").put("mail",-1)
        assertThrows(IllegalArgumentException::class.java){Settings.decode(backup.toString())}
    }

    @Test fun secureMailAccountValidation() {
        assertTrue(validMailAccount("Privat","imap.example.org",993,"user@example.org","secret"))
        assertFalse(validMailAccount("Privat","http://imap.example.org",993,"user","secret"))
        assertFalse(validMailAccount("Privat","imap.example.org",0,"user","secret"))
        assertFalse(validMailAccount("Privat","imap.example.org",993,"user",""))
        assertFalse(validMailAccount("Privat","imap.example.org",993,"user\n","secret"))
        assertFalse(Settings().json().has("mailAccounts"))
    }

    @Test fun rejectsDuplicateTaskIds() {
        val backup=Settings(todos=listOf(task,task.copy(title="Andere Aufgabe"))).json()
        assertThrows(IllegalArgumentException::class.java){Settings.decode(backup.toString())}
    }

    private fun fixture(period:BitcoinPeriod, count:Int):String {
        val end=Instant.parse("2026-12-27T12:00:00Z").epochSecond
        val stride=period.intervalMinutes*60L
        val rows=JSONArray()
        repeat(count) { i ->
            val start=end-(count-1-i)*stride
            val price=1000.0+i
            rows.put(JSONArray().put(start).put(price).put(price).put(price).put(price).put(price).put("1").put(1))
        }
        return JSONObject().put("error",JSONArray())
            .put("result",JSONObject().put("XXBTZEUR",rows).put("last",end)).toString()
    }

    @Test fun marketWindowsFitKrakenHistory() {
        for(period in BitcoinPeriod.entries) {
            val result=parseBitcoin(fixture(period,720),period)
            assertFalse(period.name,result.partial)
            assertTrue(result.points.size>=2)
            val newest=Instant.ofEpochSecond(result.points.last().timestamp).atZone(ZoneOffset.UTC)
            val target=period.cutoff(newest).toEpochSecond()
            assertTrue(result.points.first().timestamp<=target)
            assertTrue(target-result.points.first().timestamp<period.intervalMinutes*60L)
            assertEquals(1719.0,result.price,0.000001)
            assertEquals((result.price/result.points.first().close-1)*100,result.change,0.000001)
        }
    }

    @Test fun truncatedHistoryMarkedPartial() {
        val result=parseBitcoin(fixture(BitcoinPeriod.YEAR,3),BitcoinPeriod.YEAR)
        assertTrue(result.partial)
        assertEquals(3,result.points.size)
    }
}
