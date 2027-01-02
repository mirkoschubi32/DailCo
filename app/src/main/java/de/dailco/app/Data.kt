package de.dailco.app

import android.content.ContentUris
import android.content.Context
import android.provider.CalendarContract
import android.util.Xml
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.time.*
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import java.security.MessageDigest
import kotlin.math.abs

data class Cached<T>(val data: T, val updated: Long, val offline: Boolean = false)
data class Hour(val time: LocalDateTime, val temp: Double, val rain: Int, val wind: Double, val code: Int)
data class DailyWeather(
    val date: LocalDate, val low: Double, val high: Double, val risk: Int, val code: Int,
    val sunrise: LocalDateTime?, val sunset: LocalDateTime?, val precipitationMm: Double? = null
)
data class Weather(
    val now: Double, val code: Int, val wind: Double, val observedAt: LocalDateTime?,
    val hours: List<Hour>, val days: List<DailyWeather>, val zone: ZoneId
) {
    fun dayOn(date: LocalDate): DailyWeather? = days.firstOrNull{it.date == date}
    fun isDayAt(time:LocalDateTime):Boolean {
        val day=dayOn(time.toLocalDate()) ?: return true
        val sunrise=day.sunrise ?: return true
        val sunset=day.sunset ?: return true
        return if(sunrise<sunset)time>=sunrise&&time<sunset else true
    }
    fun hourAt(date: LocalDate,time: LocalTime): Hour? =
        hours.firstOrNull { it.time.toLocalDate()==date && it.time.hour==time.hour }
    fun localDate(at: Instant): LocalDate = at.atZone(zone).toLocalDate()
    fun upcomingHours(at:Instant,count:Int=36):List<Hour>{
        require(count in 1..168)
        val start=at.atZone(zone).toLocalDateTime().truncatedTo(ChronoUnit.HOURS)
        return hours.filter{it.time>=start&&it.time<start.plusHours(count.toLong())}.sortedBy{it.time}
    }


    fun remainingRain(at:Instant):RemainingRain {
        val start=at.atZone(zone).toLocalDateTime()
        val end=start.toLocalDate().plusDays(1).atStartOfDay()
        val endpoints=generateSequence(start.truncatedTo(ChronoUnit.HOURS).plusHours(1)){it.plusHours(1)}
            .takeWhile{!it.isAfter(end)}.toList()
        val byTime=hours.groupBy{it.time}
        val known=endpoints.mapNotNull{byTime[it]?.singleOrNull()?.rain?.takeIf{r->r in 0..100}}
        return RemainingRain(known.maxOrNull() ?: -1,known.size==endpoints.size)
    }

    // Open-Meteo's precipitation probability is for the preceding hour.
    // A ride [start,end) intersects only hourly periods that overlap it, including midnight.
    fun rideForecast(date:LocalDate,time:LocalTime,minutes:Int):RideForecast {
        require(validCommuteDuration(minutes))
        val start=date.atTime(time)
        val end=start.plusMinutes(minutes.toLong())
        val firstEnd=start.truncatedTo(ChronoUnit.HOURS).plusHours(1)
        val endpoints=generateSequence(firstEnd){it.plusHours(1)}
            .takeWhile{it.minusHours(1).isBefore(end)}.toList()
        val byTime=hours.groupBy{it.time}
        // A missing or ambiguous local timestamp (DST transition) is not invented.
        val matching=endpoints.mapNotNull{byTime[it]?.singleOrNull()}
        val knownRisks=matching.map{it.rain}.filter{it in 0..100}
        val departure=byTime[start.truncatedTo(ChronoUnit.HOURS)]?.singleOrNull()
        val precipitationCode=matching.map{it.code}.filter{it in 51..99}.maxOrNull()
        return RideForecast(start,end,departure,knownRisks.maxOrNull() ?: -1,
            knownRisks.size==endpoints.size,precipitationCode ?: departure?.code ?: -1,endpoints,
            listOfNotNull(departure)+matching)
    }
}
data class RemainingRain(val maxRain:Int,val complete:Boolean)
data class RideForecast(
    val start:LocalDateTime,val end:LocalDateTime,val departure:Hour?,
    val maxRain:Int,val complete:Boolean,val code:Int,val intervalEnds:List<LocalDateTime>,
    val conditionHours:List<Hour> = emptyList()
)
data class PricePoint(val timestamp: Long, val close: Double)
data class Bitcoin(val price: Double, val change: Double, val points: List<PricePoint>, val intervalMinutes: Int, val partial: Boolean)
data class CalendarEntry(val id: Long, val key: CalendarKey,val color:String?=null)
data class Event(val title: String, val start: Long, val end: Long, val allDay: Boolean, val calendar: CalendarKey,val color:String?=null)
data class Article(val title: String, val link: String, val source: String, val published: Long?)
data class News(val articles: List<Article>, val failedFeeds: Int, val totalFeeds: Int)
private fun encode(s: String) = URLEncoder.encode(s, "UTF-8")
private fun hash(s: String) = MessageDigest.getInstance("SHA-256").digest(s.toByteArray()).joinToString("") { "%02x".format(it.toInt() and 255) }

object Net {
    internal fun get(url: String, maxBytes: Int = 2_000_000, articleHtml:Boolean=false,
            beforeRequest: (() -> Unit)? = null, onResponse: ((Int,MeteoResponseHeaders) -> Unit)? = null): String {
        require(validHttps(url))
        var current = url
        repeat(5) {
            if(articleHtml)require(publicArticleHost(URL(current).host)){"Non-public article host"}
            beforeRequest?.invoke()
            val c = URL(current).openConnection() as HttpURLConnection
            try {
                c.connectTimeout = 8000; c.readTimeout = 12000
                c.instanceFollowRedirects = false
                // Keep persistent response caching under DailCo's encrypted cache control.
                c.useCaches=false
                if(articleHtml){
                    c.setRequestProperty("Accept","text/html, application/xhtml+xml")
                }
                c.setRequestProperty("User-Agent", "DailCo/${BuildConfig.VERSION_NAME} (Android)")
                val code = c.responseCode
                onResponse?.invoke(code, MeteoResponseHeaders.read { name -> c.getHeaderField(name) })
                if (code in 300..399) {
                    // Provider requests must not escape the known endpoint or silently follow redirects.
                    check(beforeRequest == null) { "Unexpected provider redirect" }
                    val location = c.getHeaderField("Location") ?: error("Redirect ohne Ziel")
                    current = URL(URL(current), location).toString()
                    require(validHttps(current)) { "Unsicheres Weiterleitungsziel" }
                } else {
                    check(code in 200..299) { "HTTP $code" }
                    if(articleHtml)require(c.contentType?.substringBefore(';')?.trim()?.lowercase(Locale.ROOT) in setOf("text/html","application/xhtml+xml")){"Unsupported article format"}
                    c.inputStream.use { input ->
                        val bytes = java.io.ByteArrayOutputStream()
                        val buffer = ByteArray(8192)
                        while (true) {
                            val n = input.read(buffer)
                            if (n < 0) break
                            require(bytes.size() + n <= maxBytes) { "Antwort zu groß" }
                            bytes.write(buffer,0,n)
                        }
                        return bytes.toString("UTF-8")
                    }
                }
            } finally { c.disconnect() }
        }
        error("Zu viele Weiterleitungen")
    }
}

class DataRepository(context: Context) {
    private val cache = context.getSharedPreferences("public_cache", Context.MODE_PRIVATE)
    private val crypto = LocalCrypto("de.dailco.app.cache.v1")
    private val quota = OpenMeteoQuota(context)
    private var allowedSources = emptySet<String>()
    private var paused = false
    init {
        synchronized(cacheLock) {
            // Previous versions stored raw ICS/RSS. They are disposable, unlike settings:
            // delete all legacy cache entries on upgrade instead of keeping a plaintext copy.
            generation++
            if (!cache.getBoolean("encrypted_v1", false)) {
                check(cache.edit().clear().putBoolean("encrypted_v1", true).putBoolean("weather_keys_v2",true).commit())
            } else if (!cache.getBoolean("weather_keys_v2",false)) {
                // Older encrypted public keys did not distinguish forecasts and prices.
                // Discard those disposable entries once; retain calendar and RSS snapshots.
                val edit=cache.edit()
                cache.all.keys.filter{it.startsWith("data_")}.forEach{edit.remove(it)}
                check(edit.putBoolean("weather_keys_v2",true).commit())
            }
        }
    }

    private fun cacheKey(key: String) = when {
        key.startsWith("ical:") -> "ical_" + hash(key)
        key.startsWith("feed:") -> "feed_" + hash(key)
        key.startsWith("https://api.open-meteo.com/v1/forecast?") -> "weather_" + hash(key)
        else -> "data_" + hash(key)
    }

    // Only configured sources may populate the disk cache. Also clean orphaned sources at startup.
    internal fun configureSources(s: Settings): Unit = synchronized(cacheLock) {
        val next = (s.calendarSubscriptions.filter { it.enabled }.map { cacheKey("ical:" + it.url) } +
                s.feeds.map { cacheKey("feed:" + it.url) } +
                listOfNotNull(s.location,s.secondLocation).map { cacheKey(forecastUrl(it)) }).toSet()
        if (next != allowedSources) generation++
        allowedSources = next
        val stale = cache.all.keys.filter {
            (it.startsWith("ical_") || it.startsWith("feed_") || it.startsWith("weather_")) && it.removeSuffix("_time") !in next
        }
        if (stale.isNotEmpty()) {
            val edit = cache.edit()
            stale.forEach { edit.remove(it) }
            check(edit.commit()) { "Cache cleanup failed" }
        }
    }

    // Invalidate all in-flight writers and pause retrieval until leaving settings.
    internal fun pauseAndClearCache() = synchronized(cacheLock) {
        paused = true
        generation++
        check(cache.edit().clear().putBoolean("encrypted_v1", true).putBoolean("weather_keys_v2",true).commit()) { "Cache cleanup failed" }
    }
    internal fun resumeCache(): Unit = synchronized(cacheLock) { paused = false; generation++; Unit }
    internal fun weatherQuota(): QuotaSnapshot = quota.snapshot()

    private fun eligible(k: String, epoch: Long): Boolean =
        !paused && generation == epoch &&
                (!(k.startsWith("ical_") || k.startsWith("feed_") || k.startsWith("weather_")) || k in allowedSources)

    private fun begin(): Long = synchronized(cacheLock) {
        check(!paused) { "Cache paused" }
        generation
    }
    private fun <T> readCached(k: String, epoch: Long, parse: (String) -> T): Cached<T>? {
        val stored = synchronized(cacheLock) {
            if (!eligible(k,epoch)) return null
            val raw = cache.getString(k,null) ?: return null
            raw to cache.getLong(k+"_time",0)
        }
        try {
            val parsed = parse(crypto.open(stored.first,k))
            return synchronized(cacheLock) {
                if (eligible(k,epoch)) Cached(parsed,stored.second,true) else null
            }
        } catch (_:Exception) {
            synchronized(cacheLock) {
                if (eligible(k,epoch) && cache.getString(k,null)==stored.first)
                    cache.edit().remove(k).remove(k+"_time").apply()
            }
            return null
        }
    }
    private fun <T> cached(key: String, url: String, epoch: Long = begin(),
                           maxAgeMs: Long = 0L, fetch: () -> String = { Net.get(url) }, parse: (String) -> T): Cached<T> {
        val k = cacheKey(key)
        synchronized(cacheLock) { check(eligible(k,epoch)) { "Source or cache no longer active" } }
        if (maxAgeMs > 0) {
            val stamp = synchronized(cacheLock) { cache.getLong(k+"_time",0) }
            val age = System.currentTimeMillis() - stamp
            if (stamp > 0 && age >= 0L && age < maxAgeMs)
                readCached(k,epoch,parse)?.let { return it.copy(offline=false) }
        }
        val text: String
        val value: T
        try {
            text = fetch()
            value = parse(text)
        } catch (e: Exception) {
            val old = readCached(k,epoch,parse)
            if (old != null) return old
            if (e is OpenMeteoLimited || e is WeatherRefreshCooldown) throw e
            // Network exceptions sometimes include a full private URL. Never surface it.
            throw IllegalStateException("Abruf fehlgeschlagen / Request failed")
        }
        val now = System.currentTimeMillis()
        // Perform crypto off the cache lock, then verify the generation before writing.
        // No plaintext fallback even if the device's encryption key is unavailable.
        val sealed = runCatching { crypto.seal(text,k,create=true) }.getOrNull()
        synchronized(cacheLock) {
            check(eligible(k,epoch)) { "Source or cache no longer active" }
            if (sealed != null) cache.edit().putString(k,sealed).putLong(k+"_time",now).apply()
        }
        return Cached(value,now)
    }

    private fun meteoRequest(url: String, units: Int, endpoint: MeteoEndpoint): String =
        Net.get(url,beforeRequest={quota.reserve(units, if(endpoint==MeteoEndpoint.FORECAST) hash(url) else null)},
            onResponse={status,headers->
            quota.observeResponse(endpoint,status,headers)
            if (status==429 || status==503) throw OpenMeteoLimited()
        })

    internal fun calendar(source:CalendarSubscription,from:LocalDate,to:LocalDate,zone:ZoneId):Cached<IcalResult> =
        cached("ical:"+source.url,source.url){raw->parseInternetCalendar(raw,source,from,to,zone)}

    fun searchPlaces(query: String): List<Location> {
        val url = "https://geocoding-api.open-meteo.com/v1/search?name=${encode(query)}&count=8&language=de&format=json"
        val j = try { JSONObject(meteoRequest(url,GEOCODING_REQUEST_UNITS,MeteoEndpoint.GEOCODING)) }
            catch(e:OpenMeteoLimited){throw e}
            catch(_:Exception){throw IllegalStateException("Ortssuche fehlgeschlagen / Location search failed")}
        val a = j.optJSONArray("results") ?: return emptyList()
        return List(a.length()) {
            val r = a.getJSONObject(it)
            val name = listOf(r.optString("name"),r.optString("admin1"),r.optString("country")).filter(String::isNotBlank).distinct().joinToString(", ")
            Location(name, r.getDouble("latitude"), r.getDouble("longitude"))
        }
    }
    private fun forecastUrl(loc:Location) =
        "https://api.open-meteo.com/v1/forecast?latitude=${loc.latitude}&longitude=${loc.longitude}&current=temperature_2m,weather_code,wind_speed_10m&hourly=temperature_2m,precipitation_probability,wind_speed_10m,weather_code&daily=temperature_2m_min,temperature_2m_max,precipitation_probability_max,precipitation_sum,weather_code,sunrise,sunset&timezone=auto&forecast_days=7"

    internal fun weather(loc: Location, mode: WeatherRefreshMode, intervalMinutes: Int): Cached<Weather> {
        val url = forecastUrl(loc)
        // Serialize forecasts; identical selected coordinates share a recent successful response.
        val epoch=begin()
        return synchronized(forecastLock) {
            cached(url,url,epoch,maxAgeMs=mode.maxAgeMs(intervalMinutes),
                fetch={meteoRequest(url,WEATHER_REQUEST_UNITS,MeteoEndpoint.FORECAST)},parse=::parseWeather)
        }
    }
    fun bitcoin(currency: String, period: BitcoinPeriod): Cached<Bitcoin> {
        val interval=period.intervalMinutes
        val url = "https://api.kraken.com/0/public/OHLC?pair=XBT${currency}&interval=$interval"
        return cached(url,url) { raw -> parseBitcoin(raw,period) }
    }
    fun news(feeds: List<Feed>): Cached<News> {
        val epoch=begin()
        val results = ArrayList<Pair<Feed,Cached<List<Article>>>>(); var failures = 0
        for (f in feeds) {
            try {
                val res = cached("feed:" + f.url,f.url,epoch) { raw -> parseFeed(raw, f) }
                if (res.offline) failures++
                results.add(f to res)
            } catch (_:Exception) { failures++ }
        }
        check(feeds.isEmpty() || results.isNotEmpty()) { "Keine Nachrichtenquelle erreichbar" }
        val articles = mergeLimitedArticles(results.map { (feed,cached)->feed to cached.data })
        val time = results.minOfOrNull { it.second.updated } ?: System.currentTimeMillis()
        return Cached(News(articles,failures,feeds.size),time,failures > 0)
    }
    private companion object {
        val cacheLock=Any()
        val forecastLock=Any()
        var generation=0L
    }
}

// Keep each source's quota independent. Filtered results are sorted before imposing the quota.
// Deduplicate within each source, then across sources; no second global cap is imposed.
internal fun mergeLimitedArticles(sources: List<Pair<Feed,List<Article>>>): List<Article> {
    fun key(a: Article) = a.link.ifBlank { a.title.trim().lowercase(Locale.ROOT) }
    return sources.flatMap { (feed,articles) ->
        require(feed.limit in 1..MAX_FEED_LIMIT)
        articles.sortedByDescending { it.published ?: 0L }.distinctBy(::key).take(feed.limit)
    }.sortedByDescending { it.published ?: 0L }.distinctBy(::key)
}

// Providers follow the order of the configured feeds, not their last publication date.
internal fun groupedNews(feeds:List<Feed>,articles:List<Article>):List<Pair<String,List<Article>>> {
    val bySource=articles.groupBy{it.source}
    return (feeds.map{it.name}+bySource.keys).distinct().mapNotNull{source->
        bySource[source]?.let{source to it.sortedByDescending{article->article.published ?: 0L}}
    }
}

// The local timestamps returned by Open-Meteo belong to the requested weather location.
// Match dates explicitly rather than assuming the first hourly record still represents today.
internal fun parseWeather(raw: String): Weather {
    val j = JSONObject(raw)
    val d = j.getJSONObject("daily")
    val c = j.getJSONObject("current")
    val h = j.getJSONObject("hourly")
    val hoursTime = h.getJSONArray("time")
    val daysTime = d.getJSONArray("time")
    val zone = ZoneId.of(j.getString("timezone"))
    fun decimal(obj: JSONObject,key: String,i: Int) = obj.optJSONArray(key)?.optDouble(i,Double.NaN) ?: Double.NaN
    fun integer(obj: JSONObject,key: String,i: Int) = obj.optJSONArray(key)?.optInt(i,-1) ?: -1
    fun probability(n:Int) = n.takeIf{it in 0..100} ?: -1
    fun timestamp(value:String?): LocalDateTime? = try {
        value?.takeIf{it.isNotBlank() && it!="null"}?.let{LocalDateTime.parse(it)}
    } catch(_:Exception){ null }
    val hours = List(hoursTime.length()) { i ->
        Hour(LocalDateTime.parse(hoursTime.getString(i)),decimal(h,"temperature_2m",i),
            probability(integer(h,"precipitation_probability",i)),decimal(h,"wind_speed_10m",i),integer(h,"weather_code",i))
    }
    val days = List(daysTime.length()) { i ->
        DailyWeather(LocalDate.parse(daysTime.getString(i)),decimal(d,"temperature_2m_min",i),
            decimal(d,"temperature_2m_max",i),probability(integer(d,"precipitation_probability_max",i)),integer(d,"weather_code",i),
            timestamp(d.optJSONArray("sunrise")?.optString(i)),timestamp(d.optJSONArray("sunset")?.optString(i)),
            decimal(d,"precipitation_sum",i).takeIf { it.isFinite() && it >= 0 })
    }
    require(days.isNotEmpty() && hours.isNotEmpty()) { "Keine Wettervorhersage / No forecast" }
    return Weather(c.optDouble("temperature_2m",Double.NaN),c.optInt("weather_code",-1),
        c.optDouble("wind_speed_10m",Double.NaN),timestamp(c.optString("time")),hours,days,zone)
}

// Kraken returns epoch seconds for candle START times and the last row is the
// currently open candle. Its close is the latest traded price, not a future price.
internal fun parseBitcoin(raw: String, period: BitcoinPeriod): Bitcoin {
    val j = JSONObject(raw)
    require(j.getJSONArray("error").length() == 0) { "Kraken API error" }
    val r = j.getJSONObject("result")
    val pair = r.keys().asSequence().first { it != "last" }
    val a = r.getJSONArray(pair)
    val candles = (0 until a.length()).mapNotNull { i ->
        val row=a.getJSONArray(i)
        val time=row.optLong(0,-1); val close=row.optDouble(4,Double.NaN)
        if(time>0 && close.isFinite() && close>0) PricePoint(time,close) else null
    }.distinctBy { it.timestamp }.sortedBy { it.timestamp }
    require(candles.size>=2) { "Nicht genügend Kursdaten / Insufficient market data" }
    // Compute the requested lookback relative to the newest returned candle,
    // not the phone's clock, so offline charts retain their original window.
    val end=Instant.ofEpochSecond(candles.last().timestamp).atZone(ZoneOffset.UTC)
    val cutoff=period.cutoff(end).toEpochSecond()
    val baseline=candles.indexOfLast { it.timestamp <= cutoff }
    val points=candles.drop(baseline.coerceAtLeast(0))
    require(points.size>=2) { "Nicht genügend Kursdaten / Insufficient market data" }
    val price=points.last().close
    return Bitcoin(price,(price/points.first().close-1)*100,points,period.intervalMinutes,baseline<0)
}

private fun matchesKeywords(text: String, keys: String, excludes: String): Boolean {
    val inc = keys.split(",").map { it.trim() }.filter { it.isNotBlank() }
    val exc = excludes.split(",").map { it.trim() }.filter { it.isNotBlank() }
    return (inc.isEmpty() || inc.any { text.contains(it,true) }) && exc.none { text.contains(it,true) }
}
private fun parseDate(s: String): Long? {
    if (s.isBlank()) return null
    return try { Instant.parse(s).toEpochMilli() } catch (_: Exception) {
        try { ZonedDateTime.parse(s,DateTimeFormatter.RFC_1123_DATE_TIME).toInstant().toEpochMilli() }
        catch (_: Exception) { try { OffsetDateTime.parse(s).toInstant().toEpochMilli() } catch (_:Exception) { null } }
    }
}
fun parseFeed(raw: String, f: Feed): List<Article> {
    require(!raw.contains("<!DOCTYPE",true)) { "DOCTYPE nicht erlaubt" }
    val p = Xml.newPullParser()
    p.setInput(raw.reader())
    val result = mutableListOf<Article>()
    var entryDepth = -1
    var fieldDepth = -1
    var field = ""
    var buffer = StringBuilder()
    var title = ""; var link = ""; var desc = ""; var published = ""
    fun finishField() {
        val value = buffer.toString().trim()
        when(field) {
            "title" -> title = value
            "link" -> if (link.isBlank()) link = value
            "description","summary","content","encoded" -> desc += " " + value
            "pubdate","published","updated","date" -> if(published.isBlank()) published = value
        }
        fieldDepth=-1; field=""; buffer=StringBuilder()
    }
    var event = p.eventType
    while (event != XmlPullParser.END_DOCUMENT) {
        when (event) {
            XmlPullParser.START_TAG -> {
                val tag = p.name.substringAfter(':').lowercase(Locale.ROOT)
                if (entryDepth == -1 && tag in listOf("item","entry")) {
                    entryDepth = p.depth; title=""; link=""; desc=""; published=""
                } else if (entryDepth != -1 && p.depth == entryDepth + 1) {
                    if (tag == "link") {
                        val href = p.getAttributeValue(null,"href")
                        val rel = p.getAttributeValue(null,"rel")
                        if (!href.isNullOrBlank() && (rel == null || rel == "alternate")) link=href
                    }
                    if (tag in listOf("title","link","description","summary","content","encoded","pubdate","published","updated","date")) {
                        field=tag; fieldDepth=p.depth; buffer=StringBuilder()
                    }
                }
            }
            XmlPullParser.TEXT, XmlPullParser.CDSECT -> if (fieldDepth != -1 && buffer.length < 20_000) buffer.append(p.text.orEmpty())
            XmlPullParser.END_TAG -> {
                if (p.depth == fieldDepth) finishField()
                if (p.depth == entryDepth) {
                    val cleanTitle = android.text.Html.fromHtml(title,android.text.Html.FROM_HTML_MODE_LEGACY).toString().trim().take(500)
                    val resolved = try { URL(URL(f.url),link).toString() } catch (_:Exception) { "" }
                    if (cleanTitle.isNotBlank() && matchesKeywords(cleanTitle + " " + desc, f.keywords,f.exclude)) {
                        result.add(Article(cleanTitle,if(link.isNotBlank() && validHttps(resolved)) resolved else "",f.name,parseDate(published)))
                    }
                    entryDepth = -1
                    if (result.size >= 100) break
                }
            }
        }
        event = p.next()
    }
    return result
}

fun readCalendars(ctx: Context): List<CalendarEntry> {
    val columns = arrayOf(CalendarContract.Calendars._ID, CalendarContract.Calendars.CALENDAR_DISPLAY_NAME, CalendarContract.Calendars.ACCOUNT_NAME, CalendarContract.Calendars.ACCOUNT_TYPE,CalendarContract.Calendars.CALENDAR_COLOR)
    return ctx.contentResolver.query(CalendarContract.Calendars.CONTENT_URI, columns, null, null, null)?.use { cursor ->
        buildList {
            while(cursor.moveToNext()) add(CalendarEntry(cursor.getLong(0),CalendarKey(cursor.getString(1).orEmpty(),cursor.getString(2).orEmpty(),cursor.getString(3).orEmpty()),if(cursor.isNull(4))null else String.format(Locale.ROOT,"#%06X",cursor.getInt(4) and 0xffffff)))
        }
    }.orEmpty()
}
fun readEvents(ctx: Context, keys: List<CalendarKey>, days: Long = 30): List<Event> {
    if(keys.isEmpty()) return emptyList()
    val calendars = readCalendars(ctx).filter { it.key in keys }.associateBy { it.id }
    if(calendars.isEmpty()) return emptyList()
    val zone=ZoneId.systemDefault()
    val now=LocalDate.now(zone)
    val from=now.atStartOfDay(zone).toInstant().toEpochMilli()-86_400_000
    val to=now.plusDays(days+1).atStartOfDay(zone).toInstant().toEpochMilli()
    val builder=CalendarContract.Instances.CONTENT_URI.buildUpon()
    ContentUris.appendId(builder,from); ContentUris.appendId(builder,to)
    val cols=arrayOf(CalendarContract.Instances.TITLE,CalendarContract.Instances.BEGIN,CalendarContract.Instances.END,CalendarContract.Instances.ALL_DAY,CalendarContract.Instances.CALENDAR_ID)
    return ctx.contentResolver.query(builder.build(),cols,null,null,"begin ASC")?.use { cursor ->
        buildList {
            while(cursor.moveToNext() && size<500) {
                val calendar=calendars[cursor.getLong(4)] ?: continue
                add(Event(cursor.getString(0).orEmpty(),cursor.getLong(1),cursor.getLong(2),cursor.getInt(3)==1,calendar.key,calendar.color))
            }
        }
    }.orEmpty()
}
fun eventDate(e: Event, end: Boolean = false): LocalDate {
    val t=if(end) maxOf(e.start,e.end-1) else e.start
    return Instant.ofEpochMilli(t).atZone(if(e.allDay) ZoneOffset.UTC else ZoneId.systemDefault()).toLocalDate()
}
fun eventOn(e: Event,d: LocalDate) = !d.isBefore(eventDate(e)) && !d.isAfter(eventDate(e,true))
