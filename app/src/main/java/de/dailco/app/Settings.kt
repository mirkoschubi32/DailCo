package de.dailco.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.pow

enum class Module(val de: String, val en: String) {
    WEATHER("Wetter", "Weather"), COMMUTE("Pendlerwetter", "Commute weather"),
    CALENDAR("Kalender", "Calendar"), WASTE("Abfallkalender", "Waste collection"),
    BITCOIN("Bitcoin", "Bitcoin"), NEWS("Nachrichten", "News"), TODO("To-do-Liste", "To-do list"), MAIL("E-Mail", "Email"), SHOPPING("Einkaufsliste", "Shopping list"), NOTES("Notizen", "Notes")
}
data class ModuleConfig(val module: Module, val enabled: Boolean = true)
data class Location(val name: String, val latitude: Double, val longitude: Double)
data class CalendarKey(val name: String, val account: String, val type: String)
const val MAX_CALENDAR_SUBSCRIPTIONS=20
val shoppingHeightOptions=listOf(180,240,300,360,420,480,600,720)
const val DEFAULT_LIST_HEIGHT=360
data class CalendarSubscription(val id:String,val name:String,val url:String,val color:String="#568EC2",val enabled:Boolean=true) {
    fun valid()=runCatching{java.util.UUID.fromString(id).toString()==id}.getOrDefault(false) &&
        name.isNotBlank()&&name.length<=100&&validHttps(url)&&validHexColor(color)
    fun key()=CalendarKey(name,id,"DAILCO_ICAL")
}
internal fun normalizeCalendarUrl(value:String):String {
    val trimmed=value.trim()
    return if(trimmed.startsWith("webcal://",ignoreCase=true)) "https://"+trimmed.substring(9) else trimmed
}
const val DEFAULT_FEED_LIMIT = 6
const val MAX_FEED_LIMIT = 20
const val MAX_FEEDS = 25
data class Feed(val name: String, val url: String, val keywords: String = "", val exclude: String = "", val limit: Int = DEFAULT_FEED_LIMIT)
data class Todo(val id: String, val title: String, val completed: Boolean = false)
const val MAX_NOTES=200
const val MAX_NOTE_LENGTH=2500
data class Note(val id:String,val text:String)
enum class CommuteMode(val de:String,val en:String,val icon:String) {
    WALK("Zu Fuß","Walking","🚶"), BICYCLE("Fahrrad","Bicycle","🚲"), SCOOTER("Motorroller","Scooter","🛵"), MOTORCYCLE("Motorrad","Motorcycle","🏍️")
}
internal fun noteMatches(value:String,query:String)=query.trim().isEmpty()||value.contains(query.trim(),ignoreCase=true)

const val MAX_SHOPPING_ITEMS = 500
const val MAX_SHOPPING_CATEGORIES = 50
const val MAX_CATEGORY_LENGTH = 80
val calendarDayOptions = listOf(1,3,7,14,30)
const val MAX_COMMUTE_MINUTES = 180
const val DEFAULT_COMMUTE_MINUTES = 30
data class ShoppingItem(val id:String,val title:String,val prioritized:Boolean=false,val category:String="",val quantity:String="")
internal fun sortedShopping(items:List<ShoppingItem>):List<ShoppingItem> =
    items.filter{it.prioritized}+items.filterNot{it.prioritized}
internal fun validCommuteDuration(minutes:Int)=minutes in 1..MAX_COMMUTE_MINUTES
enum class BitcoinPeriod(val de: String, val en: String, val intervalMinutes: Int) {
    DAY("1 Tag", "1 day", 15),
    THREE_DAYS("3 Tage", "3 days", 30),
    WEEK("7 Tage", "7 days", 60),
    MONTH("1 Monat", "1 month", 240),
    THREE_MONTHS("3 Monate", "3 months", 240),
    YEAR("1 Jahr", "1 year", 1440);
    fun cutoff(end: java.time.ZonedDateTime): java.time.ZonedDateTime = when(this) {
        DAY -> end.minusDays(1)
        THREE_DAYS -> end.minusDays(3)
        WEEK -> end.minusDays(7)
        MONTH -> end.minusMonths(1)
        THREE_MONTHS -> end.minusMonths(3)
        YEAR -> end.minusYears(1)
    }
}
val refreshOptions = listOf(0, 1, 5, 10, 15, 30, 60, 120)
data class RefreshIntervals(
    val weather: Int = 0,
    val calendar: Int = 5,
    val bitcoin: Int = 5,
    val news: Int = 15,
    val mail: Int = 5
) {
    fun json() = JSONObject().put("weather",weather).put("calendar",calendar)
        .put("bitcoin",bitcoin).put("news",news).put("mail",mail)
    companion object {
        fun decode(j: JSONObject): RefreshIntervals {
            fun minutes(key: String) = j.getInt(key).also { require(it in refreshOptions) }
            return RefreshIntervals(effectiveWeatherRefreshMinutes(minutes("weather")),minutes("calendar"),minutes("bitcoin"),minutes("news"),minutes("mail"))
        }
    }
}

internal fun greeting(hour: Int, language: String): String {
    require(hour in 0..23)
    return when (hour) {
        in 5..9 -> if(language=="de") "Guten Morgen" else "Good morning"
        in 10..13 -> if(language=="de") "Guten Mittag" else "Good day"
        in 14..18 -> if(language=="de") "Guten Nachmittag" else "Good afternoon"
        in 19..22 -> if(language=="de") "Guten Abend" else "Good evening"
        else -> if(language=="de") "Gute Nacht" else "Good night"
    }
}

// RGB strings are intentionally opaque: transparency could make text unreadable.
internal fun validHexColor(value:String):Boolean = Regex("#[0-9A-Fa-f]{6}").matches(value)
internal fun relativeLuminance(value:String):Double {
    require(validHexColor(value))
    val rgb=value.substring(1).toInt(16)
    fun linear(channel:Int):Double {
        val x=channel/255.0
        return if(x<=0.04045)x/12.92 else ((x+0.055)/1.055).pow(2.4)
    }
    return 0.2126*linear(rgb shr 16 and 255)+0.7152*linear(rgb shr 8 and 255)+0.0722*linear(rgb and 255)
}
internal fun contrastRatio(first:String,second:String):Double {
    val a=relativeLuminance(first); val b=relativeLuminance(second)
    return (maxOf(a,b)+0.05)/(minOf(a,b)+0.05)
}
data class CustomPalette(
    val background:String="#F4F7F5",
    val card:String="#FFFFFF",
    val text:String="#172B28",
    val cardText:String=text
) {
    fun valid():Boolean = listOf(background,card,text,cardText).all(::validHexColor)
    fun backgroundReadable():Boolean = valid() && contrastRatio(text,background)>=4.5
    fun cardReadable():Boolean = valid() && contrastRatio(cardText,card)>=4.5
    fun readable():Boolean = backgroundReadable() && cardReadable()
    fun json()=JSONObject().put("background",background).put("card",card).put("text",text).put("cardText",cardText)
    companion object {
        fun decode(j:JSONObject,legacy:Boolean=false):CustomPalette = CustomPalette(j.getString("background"),j.getString("card"),j.getString("text"),
            if(legacy)j.getString("text") else j.getString("cardText")).also {
            require(it.valid()) { "Ungültige Farben / Invalid colors" }
        }
        val DARK = CustomPalette("#101B19","#192825","#E5F4F0")
    }
}

data class Settings(
    val userName: String = "",
    val language: String = "de",
    val theme: String = "system",
    val location: Location? = null,
    val commuteThere: String = "06:30",
    val commuteBack: String = "16:00",
    val modules: List<ModuleConfig> = Module.entries.map { ModuleConfig(it) },
    val calendars: List<CalendarKey> = emptyList(),
    val wasteCalendars: List<CalendarKey> = emptyList(),
    val separateWaste: Boolean = true,
    val hideEmpty: Boolean = false,
    val feeds: List<Feed> = emptyList(),
    val currency: String = "EUR",
    val bitcoinPeriod: BitcoinPeriod = BitcoinPeriod.DAY,
    val todos: List<Todo> = emptyList(),
    val intervals: RefreshIntervals = RefreshIntervals(),
    val showWeeklyForecast: Boolean = true,
    val palette: CustomPalette = CustomPalette(),
    val commuteThereMinutes: Int = DEFAULT_COMMUTE_MINUTES,
    val commuteBackMinutes: Int = DEFAULT_COMMUTE_MINUTES,
    val shopping: List<ShoppingItem> = emptyList(),
    val shoppingExpanded: Boolean = false,
    val shoppingCategories: List<String> = emptyList(),
    val shoppingAlphabetical: Boolean = false,
    val calendarDays: Int = 7,
    val notes: List<Note> = emptyList(),
    val collapsedModules: Set<Module> = emptySet(),
    val moduleColors: Map<Module,String> = emptyMap(),
    val secondLocation: Location? = null,
    val showHourlyForecast: Boolean = true,
    val commuteMode: CommuteMode = CommuteMode.BICYCLE,
    val newsNewestFirst: Boolean = false,
    val todoAutoScroll: Boolean = false,
    val shoppingAutoScroll: Boolean = false,
    val shoppingListHeight: Int = 360,
    val calendarSubscriptions:List<CalendarSubscription> = emptyList(),
    val allowedCommuteWeather:Set<CommuteWeather> = DEFAULT_COMMUTE_WEATHER,
    val commuteMinTemp:Int = DEFAULT_COMMUTE_MIN_TEMP,
    val newsListHeight:Int = DEFAULT_LIST_HEIGHT,
    val mailListHeight:Int = DEFAULT_LIST_HEIGHT,
    val shoppingMarkNewItems:Boolean = true
) {
    // Keep the retired module ID for compatibility with older backup files, but never render it.
    val dashboardModules get()=modules.filter{it.module!=Module.WASTE}
    val selectedAndroidCalendars get()=(calendars+wasteCalendars).distinct()
    internal fun newShoppingItem(title:String="",category:String="") =
        ShoppingItem(java.util.UUID.randomUUID().toString(),title,shoppingMarkNewItems,category.takeIf{it in shoppingCategories}.orEmpty())
    fun withWeatherLocation(second:Boolean, value:Location?) =
        if(second)copy(secondLocation=value) else copy(location=value)
    fun withAndroidCalendars(keys:List<CalendarKey>)=copy(calendars=keys.distinct(),wasteCalendars=emptyList(),separateWaste=false)
    fun json(): JSONObject = JSONObject().apply {
        put("format", "DailCo-settings"); put("schema", 11)
        put("userName", userName); put("language", language); put("theme", theme)
        put("location", location?.let { JSONObject().put("name", it.name).put("latitude", it.latitude).put("longitude", it.longitude) } ?: JSONObject.NULL)
        put("commuteThere", commuteThere); put("commuteBack", commuteBack)
        put("commuteThereMinutes",commuteThereMinutes);put("commuteBackMinutes",commuteBackMinutes)
        put("modules", JSONArray(modules.map { JSONObject().put("id", it.module.name).put("enabled", it.enabled) }))
        put("calendars", JSONArray(calendars.map(::calendarJson)))
        put("wasteCalendars", JSONArray(wasteCalendars.map(::calendarJson)))
        put("separateWaste", separateWaste); put("hideEmpty", hideEmpty)
        put("feeds", JSONArray(feeds.map { JSONObject().put("name", it.name).put("url", it.url).put("keywords", it.keywords).put("exclude", it.exclude).put("limit", it.limit) }))
        put("currency", currency)
        put("bitcoinPeriod", bitcoinPeriod.name)
        put("intervals", intervals.json()); put("showWeeklyForecast",showWeeklyForecast); put("palette",palette.json())
        put("todos", JSONArray(todos.map { JSONObject().put("id", it.id).put("title", it.title).put("completed", it.completed) }))
        put("shopping",JSONArray(shopping.map{JSONObject().put("id",it.id).put("title",it.title).put("prioritized",it.prioritized).put("category",it.category).put("quantity",it.quantity)}))
        put("shoppingExpanded",shoppingExpanded)
        put("shoppingCategories",JSONArray(shoppingCategories));put("shoppingAlphabetical",shoppingAlphabetical)
        put("calendarDays",calendarDays)
        put("notes",JSONArray(notes.map{JSONObject().put("id",it.id).put("text",it.text)}))
        put("collapsedModules",JSONArray(collapsedModules.map{it.name}.sorted()))
        put("moduleColors",JSONObject().apply{moduleColors.forEach{(m,color)->put(m.name,color)}})
        put("secondLocation",secondLocation?.let{JSONObject().put("name",it.name).put("latitude",it.latitude).put("longitude",it.longitude)} ?: JSONObject.NULL)
        put("showHourlyForecast",showHourlyForecast)
        put("commuteMode",commuteMode.name)
        put("newsNewestFirst",newsNewestFirst)
        put("todoAutoScroll",todoAutoScroll);put("shoppingAutoScroll",shoppingAutoScroll);put("shoppingListHeight",shoppingListHeight)
        put("shoppingMarkNewItems",shoppingMarkNewItems)
        put("calendarSubscriptions",JSONArray(calendarSubscriptions.map{JSONObject().put("id",it.id).put("name",it.name).put("url",it.url).put("color",it.color).put("enabled",it.enabled)}))
        put("allowedCommuteWeather",JSONArray(allowedCommuteWeather.map{it.name}.sorted()))
        put("commuteMinTemp",commuteMinTemp);put("newsListHeight",newsListHeight);put("mailListHeight",mailListHeight)
    }
    companion object {
        private fun calendarJson(c: CalendarKey) = JSONObject().put("name", c.name).put("account", c.account).put("type", c.type)
        private fun <T> readArray(a: JSONArray, max: Int, block: (JSONObject) -> T): List<T> {
            require(a.length() <= max) { "Zu viele Einträge / Too many entries" }
            return List(a.length()) { block(a.getJSONObject(it)) }
        }
        fun decode(raw: String, legacyTodos: List<Todo> = emptyList(),
                   legacyShopping:List<ShoppingItem> = emptyList(),legacyShoppingExpanded:Boolean=false,legacyCategories:List<String> = emptyList(),
                   legacyAlphabetical:Boolean=false,legacyNotes:List<Note> = emptyList(),legacyCalendarSubscriptions:List<CalendarSubscription> = emptyList()): Settings {
            val j = JSONObject(raw)
            val schema = j.getInt("schema")
            require(j.getString("format") == "DailCo-settings" && schema in 1..11) { "Unbekanntes Backup-Format / Unsupported backup" }
            val loc = if (j.isNull("location")) null else j.getJSONObject("location").let {
                val latitude = it.getDouble("latitude"); val longitude = it.getDouble("longitude")
                require(latitude in -90.0..90.0 && longitude in -180.0..180.0)
                Location(it.getString("name").take(150), latitude, longitude)
            }
            val storedModules = readArray(j.getJSONArray("modules"), Module.entries.size) {
                ModuleConfig(Module.valueOf(it.getString("id")), it.getBoolean("enabled"))
            }
            val expected = when(schema) {
                1 -> Module.entries.filter { it != Module.TODO && it != Module.MAIL && it != Module.SHOPPING && it != Module.NOTES }.toSet()
                2 -> Module.entries.filter { it != Module.MAIL && it != Module.SHOPPING && it != Module.NOTES }.toSet()
                in 3..5 -> Module.entries.filter{it!=Module.SHOPPING&&it!=Module.NOTES}.toSet()
                in 6..7 -> Module.entries.filter{it!=Module.NOTES}.toSet()
                else -> Module.entries.toSet()
            }
            require(storedModules.map { it.module }.toSet() == expected && storedModules.size == expected.size)
            val modules = storedModules + Module.entries.filter { it !in expected }.map { ModuleConfig(it) }
            fun calendarKeys(key: String) = readArray(j.getJSONArray(key), if(schema>=9)400 else 200) {
                CalendarKey(it.getString("name").take(250), it.getString("account").take(250), it.getString("type").take(250))
            }.distinct()
            // The former shared limit becomes the initial per-feed limit for older backups.
            val legacyLimit = if(schema<4) j.getInt("newsLimit").also{ require(it in 1..MAX_FEED_LIMIT) } else DEFAULT_FEED_LIMIT
            val feeds = readArray(j.getJSONArray("feeds"), MAX_FEEDS) {
                val url = it.getString("url")
                require(validHttps(url)) { "Nur HTTPS-Feeds / HTTPS feeds only" }
                val limit = if(schema<4) legacyLimit else it.getInt("limit")
                require(limit in 1..MAX_FEED_LIMIT) { "Ungültige Artikelanzahl / Invalid article limit" }
                Feed(it.getString("name").take(100), url, it.getString("keywords").take(500), it.getString("exclude").take(500), limit)
            }
            val lang = j.getString("language"); require(lang in listOf("de","en"))
            val theme = j.getString("theme"); require(theme in (if(schema<5) listOf("system","light","dark") else listOf("system","light","dark","custom")))
            val palette=if(schema<5) CustomPalette() else CustomPalette.decode(j.getJSONObject("palette"),legacy=schema<6)
            require(theme!="custom" || palette.readable()) { "Unzureichender Farbkontrast / Insufficient color contrast" }
            val there = j.getString("commuteThere"); val back = j.getString("commuteBack")
            require(validTime(there) && validTime(back)) { "Ungültige Uhrzeit / Invalid time" }
            val thereMinutes=if(schema<6)DEFAULT_COMMUTE_MINUTES else j.getInt("commuteThereMinutes")
            val backMinutes=if(schema<6)DEFAULT_COMMUTE_MINUTES else j.getInt("commuteBackMinutes")
            require(validCommuteDuration(thereMinutes)&&validCommuteDuration(backMinutes)) { "Ungültige Fahrtdauer / Invalid ride duration" }
            val cur = j.getString("currency"); require(cur in listOf("EUR","USD"))
            val bitcoinPeriod = if (schema == 1) BitcoinPeriod.DAY else BitcoinPeriod.valueOf(j.getString("bitcoinPeriod"))
            val todos = if (schema == 1) legacyTodos else readArray(j.getJSONArray("todos"), 200) {
                val id=it.getString("id")
                require(java.util.UUID.fromString(id).toString() == id) { "Ungültige Aufgaben-ID / Invalid task ID" }
                val title=it.getString("title").trim()
                require(title.isNotEmpty() && title.length<=200) { "Ungültige Aufgabe / Invalid task" }
                Todo(id,title,it.getBoolean("completed"))
            }
            require(todos.map { it.id }.distinct().size == todos.size)
            val categories=when {
                schema<6 -> legacyCategories
                schema==6 -> emptyList()
                else -> decodeCategories(j.getJSONArray("shoppingCategories"))
            }
            val shopping=if(schema<6)legacyShopping else readArray(j.getJSONArray("shopping"),MAX_SHOPPING_ITEMS){
                val id=it.getString("id")
                require(java.util.UUID.fromString(id).toString()==id) { "Ungültige Artikel-ID / Invalid item ID" }
                val title=it.getString("title").trim()
                require(title.isNotEmpty()&&title.length<=200) { "Ungültiger Artikel / Invalid item" }
                ShoppingItem(id,title,it.getBoolean("prioritized"),if(schema<7)"" else it.getString("category"),if(schema<11)"" else checkedQuantity(it.get("quantity") as? String ?: error("Invalid quantity")))
            }
            require(shopping.size<=MAX_SHOPPING_ITEMS && shopping.map{it.id}.distinct().size==shopping.size)
            require(shopping.all{it.category.isEmpty()||it.category in categories}) { "Unbekannte Einkaufskategorie / Unknown shopping category" }
            val alphabetical=if(schema<6)legacyAlphabetical else if(schema==6)false else j.getBoolean("shoppingAlphabetical")
            val calendarDays=if(schema<7)7 else j.getInt("calendarDays")
            require(calendarDays in calendarDayOptions)
            val shoppingExpanded=if(schema<6)legacyShoppingExpanded else j.getBoolean("shoppingExpanded")
            val notes=if(schema<8)legacyNotes else readArray(j.getJSONArray("notes"),MAX_NOTES){
                val id=it.getString("id");val body=it.getString("text").trim()
                require(java.util.UUID.fromString(id).toString()==id&&body.isNotEmpty()&&body.length<=MAX_NOTE_LENGTH)
                Note(id,body)
            }
            require(notes.size<=MAX_NOTES&&notes.map{it.id}.distinct().size==notes.size)
            val collapsed=if(schema<8)emptySet() else j.getJSONArray("collapsedModules").let{a->
                require(a.length()<=Module.entries.size)
                List(a.length()){Module.valueOf(a.getString(it))}.toSet()
            }
            val colors=if(schema<8)emptyMap() else j.getJSONObject("moduleColors").let{obj->
                require(obj.length()<=Module.entries.size)
                obj.keys().asSequence().associate{key->Module.valueOf(key) to obj.getString(key).also{require(validHexColor(it))}}
            }
            val second=if(schema<8||j.isNull("secondLocation"))null else j.getJSONObject("secondLocation").let{
                val lat=it.getDouble("latitude");val lon=it.getDouble("longitude")
                require(lat in -90.0..90.0&&lon in -180.0..180.0)
                Location(it.getString("name").take(150),lat,lon)
            }
            val height=if(schema<9)360 else j.getInt("shoppingListHeight")
            require(height in shoppingHeightOptions)
            val subscriptions=if(schema<9||!j.has("calendarSubscriptions"))legacyCalendarSubscriptions else readArray(j.getJSONArray("calendarSubscriptions"),MAX_CALENDAR_SUBSCRIPTIONS){
                CalendarSubscription(it.getString("id"),it.getString("name"),it.getString("url"),it.getString("color"),it.getBoolean("enabled")).also{sub->require(sub.valid())}
            }
            require(subscriptions.size<=MAX_CALENDAR_SUBSCRIPTIONS && subscriptions.all{it.valid()} &&
                subscriptions.map{it.id}.distinct().size==subscriptions.size && subscriptions.map{it.url}.distinct().size==subscriptions.size)
            val allowedWeather=if(schema<10)DEFAULT_COMMUTE_WEATHER else j.getJSONArray("allowedCommuteWeather").let{a->
                require(a.length()<=CommuteWeather.entries.size)
                val types=List(a.length()){CommuteWeather.valueOf(a.getString(it))}
                require(types.distinct().size==types.size)
                types.toSet()
            }
            val minTemp=if(schema<10)DEFAULT_COMMUTE_MIN_TEMP else j.getInt("commuteMinTemp")
            require(minTemp in MIN_COMMUTE_TEMP..MAX_COMMUTE_TEMP)
            val newsHeight=if(schema<10)DEFAULT_LIST_HEIGHT else j.getInt("newsListHeight")
            val mailHeight=if(schema<10)DEFAULT_LIST_HEIGHT else j.getInt("mailListHeight")
            require(newsHeight in shoppingHeightOptions && mailHeight in shoppingHeightOptions)
            val oldWaste=calendarKeys("wasteCalendars")
            // If previously only the waste tile was visible, preserve access in the unified calendar.
            val migratedModules=if(schema<9&&oldWaste.isNotEmpty()&&modules.any{it.module==Module.WASTE&&it.enabled})
                modules.map{if(it.module==Module.CALENDAR)it.copy(enabled=true) else it} else modules
            return Settings(j.getString("userName").take(60), lang, theme, loc, there, back,
                migratedModules, calendarKeys("calendars"), oldWaste,
                j.getBoolean("separateWaste"), j.getBoolean("hideEmpty"), feeds, cur, bitcoinPeriod, todos,
                if(schema<3) RefreshIntervals() else RefreshIntervals.decode(j.getJSONObject("intervals")),
                if(schema<5) true else j.getBoolean("showWeeklyForecast"),palette,
                thereMinutes,backMinutes,shopping,shoppingExpanded,categories,alphabetical,calendarDays,
                notes,collapsed,colors,second,if(schema<8)true else j.getBoolean("showHourlyForecast"),
                if(schema<8)CommuteMode.BICYCLE else CommuteMode.valueOf(j.getString("commuteMode")),
                if(schema<8)false else j.getBoolean("newsNewestFirst"),
                if(schema<9)false else j.getBoolean("todoAutoScroll"),
                if(schema<9)false else j.getBoolean("shoppingAutoScroll"),height,subscriptions,
                allowedWeather,minTemp,newsHeight,mailHeight,
                if(schema>=11&&j.has("shoppingMarkNewItems"))j.getBoolean("shoppingMarkNewItems") else true)
        }
    }
}

fun validTime(s: String) = Regex("([01]\\d|2[0-3]):[0-5]\\d").matches(s)
fun validHttps(s: String): Boolean = try {
    val u = java.net.URI(s)
    s.length <= 2048 && u.scheme.equals("https", true) && !u.host.isNullOrBlank() && u.userInfo == null
} catch (_: Exception) { false }

class SettingsStore(context: Context) {
    private val pref = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private val crypto = LocalCrypto("de.dailco.app.settings.v1")

    // Migrate atomically in the same preference file. Decode before removing legacy data.
    // Fail closed on missing key, corruption or failed write; never replace it with defaults.
    fun read(): Settings = synchronized(lock) {
        val encrypted = pref.getString("encrypted_v1", null)
        if (encrypted != null) {
            val settings = Settings.decode(crypto.open(encrypted, "settings"))
            if (pref.contains("data")) check(pref.edit().remove("data").commit())
            settings
        } else {
            val legacy = pref.getString("data", null)
            if (legacy == null) Settings()
            else Settings.decode(legacy).also { write(it) }
        }
    }
    fun write(s: Settings) = synchronized(lock) {
        val existing = pref.getString("encrypted_v1", null)
        // Do not overwrite an existing unreadable envelope.
        if (existing != null) crypto.open(existing, "settings")
        val encrypted = crypto.seal(s.json().toString(), "settings", create = existing == null)
        check(pref.edit().putString("encrypted_v1", encrypted).remove("data").commit()) {
            "Einstellungen konnten nicht sicher gespeichert werden / Could not securely save settings"
        }
    }
    private companion object { val lock = Any() }
}
