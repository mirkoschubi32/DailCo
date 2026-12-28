package de.dailco.app

import java.time.*
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import java.util.Locale

internal data class IcalResult(val events:List<Event>,val incomplete:Boolean)
internal data class CalendarFeedStatus(val name:String,val offline:Boolean=false,val incomplete:Boolean=false,val failed:Boolean=false)
internal data class CalendarResult(val events:List<Event>,val statuses:List<CalendarFeedStatus> = emptyList(),val androidFailed:Boolean=false)

private data class IcalProperty(val name:String,val params:Map<String,String>,val value:String)
private data class IcalTime(val local:LocalDateTime,val zone:ZoneId,val allDay:Boolean){
    fun millis()=local.atZone(zone).toInstant().toEpochMilli()
    fun on(date:LocalDate)=copy(local=date.atTime(local.toLocalTime()))
}
private val dateFormat=DateTimeFormatter.BASIC_ISO_DATE
private val dateTimeFormat=DateTimeFormatter.ofPattern("uuuuMMdd'T'HHmmss")
private fun dateTime(p:IcalProperty,defaultZone:ZoneId):IcalTime {
    val value=p.value.trim()
    if(p.params["VALUE"]=="DATE"||value.matches(Regex("\\d{8}")))
        return IcalTime(LocalDate.parse(value,dateFormat).atStartOfDay(),ZoneOffset.UTC,true)
    val utc=value.endsWith("Z")
    val zone=if(utc)ZoneOffset.UTC else p.params["TZID"]?.let{ZoneId.of(it)} ?: defaultZone
    return IcalTime(LocalDateTime.parse(value.removeSuffix("Z"),dateTimeFormat),zone,false)
}
private fun textValue(value:String):String {
    val sb=StringBuilder();var escape=false
    for(c in value){
        if(escape){sb.append(if(c=='n'||c=='N')' ' else c);escape=false}
        else if(c=='\\')escape=true else sb.append(c)
    }
    if(escape)sb.append('\\')
    return sb.toString().trim().take(500)
}
private fun property(line:String):IcalProperty? {
    var quoted=false;var i=0
    while(i<line.length){if(line[i]=='"')quoted=!quoted
        if(!quoted&&line[i]==':')break
        i++
    }
    if(i==line.length)return null
    val pieces=line.substring(0,i).split(';')
    val name=pieces.first().uppercase(Locale.ROOT)
    val params=pieces.drop(1).mapNotNull{part->val k=part.indexOf('=');if(k<=0)null else part.substring(0,k).uppercase(Locale.ROOT) to part.substring(k+1).trim('"')}.toMap()
    return IcalProperty(name,params,line.substring(i+1))
}
private fun unfold(raw:String):List<String>{
    val lines=ArrayList<StringBuilder>()
    for(line in raw.trimStart('\uFEFF').lineSequence()){
        if(line.startsWith(' ')||line.startsWith('\t')){if(lines.isNotEmpty())lines.last().append(line.drop(1))}
        else lines.add(StringBuilder(line))
    }
    return lines.map{it.toString()}
}
private fun weekday(value:String):DayOfWeek=when(value){
    "MO"->DayOfWeek.MONDAY;"TU"->DayOfWeek.TUESDAY;"WE"->DayOfWeek.WEDNESDAY;"TH"->DayOfWeek.THURSDAY
    "FR"->DayOfWeek.FRIDAY;"SA"->DayOfWeek.SATURDAY;"SU"->DayOfWeek.SUNDAY;else->error("Unsupported weekday")
}
private data class ByDay(val day:DayOfWeek,val ordinal:Int?)
private fun byDay(value:String):ByDay{
    val m=Regex("([+-]?\\d+)?(MO|TU|WE|TH|FR|SA|SU)").matchEntire(value) ?: error("Unsupported BYDAY")
    val n=m.groupValues[1].takeIf{it.isNotBlank()}?.toInt()
    require(n==null||n in -5..5&&n!=0)
    return ByDay(weekday(m.groupValues[2]),n)
}

private data class Series(val frequency:String,val interval:Int,val count:Int?,val until:Long?,
                          val days:List<ByDay>,val monthDays:List<Int>,val months:List<Int>,val weekStart:DayOfWeek)
private fun series(p:IcalProperty,start:IcalTime):Series{
    val kv=p.value.split(';').associate{val parts=it.split('=',limit=2);require(parts.size==2);parts[0].uppercase(Locale.ROOT) to parts[1].uppercase(Locale.ROOT)}
    require(kv.keys.all{it in setOf("FREQ","INTERVAL","COUNT","UNTIL","BYDAY","BYMONTHDAY","BYMONTH","WKST")})
    val frequency=kv.getValue("FREQ")
    require(frequency in setOf("DAILY","WEEKLY","MONTHLY","YEARLY"))
    val interval=(kv["INTERVAL"]?.toInt() ?: 1).also{require(it in 1..10000)}
    val count=kv["COUNT"]?.toInt()?.also{require(it>0)}
    val until=kv["UNTIL"]?.let{v->dateTime(IcalProperty("UNTIL",emptyMap(),v),start.zone).millis()}
    require(count==null||until==null)
    val days=kv["BYDAY"]?.split(',')?.map(::byDay).orEmpty()
    val monthDays=kv["BYMONTHDAY"]?.split(',')?.map{it.toInt().also{n->require(n in -31..31&&n!=0)}}.orEmpty()
    val months=kv["BYMONTH"]?.split(',')?.map{it.toInt().also{n->require(n in 1..12)}}.orEmpty()
    // Ordinals within a month are supported; yearly ordinals without BYMONTH need more RFC expansion.
    require(days.none{it.ordinal!=null}||frequency=="MONTHLY"||frequency=="YEARLY"&&months.isNotEmpty())
    require(frequency!="WEEKLY"||monthDays.isEmpty())
    require(frequency!="YEARLY"||months.isNotEmpty()||days.isEmpty()&&monthDays.isEmpty())
    return Series(frequency,interval,count,until,days,monthDays,months,kv["WKST"]?.let(::weekday) ?: DayOfWeek.MONDAY)
}
private fun Series.matches(date:LocalDate,first:LocalDate):Boolean{
    if(months.isNotEmpty()&&date.monthValue !in months)return false
    val step=when(frequency){
        "DAILY"->ChronoUnit.DAYS.between(first,date)
        "WEEKLY"->ChronoUnit.WEEKS.between(first.with(TemporalAdjusters.previousOrSame(weekStart)),date.with(TemporalAdjusters.previousOrSame(weekStart)))
        "MONTHLY"->ChronoUnit.MONTHS.between(YearMonth.from(first),YearMonth.from(date))
        else->(date.year-first.year).toLong()
    }
    if(step%interval!=0L)return false
    if(monthDays.isNotEmpty()&&date.dayOfMonth !in monthDays&&date.dayOfMonth-date.lengthOfMonth()-1 !in monthDays)return false
    if(days.isNotEmpty()&&days.none{d->d.day==date.dayOfWeek&&(d.ordinal==null||
                d.ordinal==(date.dayOfMonth-1)/7+1||d.ordinal==-((date.lengthOfMonth()-date.dayOfMonth)/7+1))})return false
    if(frequency=="WEEKLY"&&days.isEmpty()&&date.dayOfWeek!=first.dayOfWeek)return false
    if(frequency in setOf("MONTHLY","YEARLY")&&days.isEmpty()&&monthDays.isEmpty()&&date.dayOfMonth!=first.dayOfMonth)return false
    if(frequency=="YEARLY"&&months.isEmpty()&&date.month!=first.month)return false
    return true
}

/**
 * Read-only iCalendar snapshots. Supports ordinary VEVENT, all-day dates, IANA time zones,
 * DURATION/DTEND, common bounded DAILY/WEEKLY/MONTHLY/YEARLY rules, EXDATE/RDATE and single
 * recurrence exceptions. Unsupported components/rules are flagged, never silently reported complete.
 */
internal fun parseInternetCalendar(raw:String,source:CalendarSubscription,from:LocalDate,to:LocalDate,localZone:ZoneId):IcalResult{
    require(raw.length<=2_000_000&&to>=from)
    val lines=unfold(raw)
    require(lines.firstOrNull{it.isNotBlank()}?.equals("BEGIN:VCALENDAR",true)==true &&
        lines.lastOrNull{it.isNotBlank()}?.equals("END:VCALENDAR",true)==true){"Invalid iCalendar document"}
    val blocks=ArrayList<List<IcalProperty>>();var active:MutableList<IcalProperty>?=null;var depth=0
    for(line in lines){
        if(line.equals("BEGIN:VEVENT",true)){require(active==null);active=ArrayList();depth=0}
        else if(active!=null){
            when {
                line.equals("END:VEVENT",true)&&depth==0->{blocks.add(requireNotNull(active));active=null;require(blocks.size<=20000)}
                line.startsWith("BEGIN:",true)->depth++
                line.startsWith("END:",true)->depth--
                depth==0->property(line)?.let{active?.add(it)}
            }
        }
    }
    require(active==null)
    var incomplete=false
    var scanBudget=300_000
    val result=ArrayList<Event>()
    val exceptions=mutableSetOf<Pair<String,Long>>()
    // Exceptions are expanded separately; cancelled occurrences suppress their original slot.
    for(block in blocks){
        val recurrence=block.firstOrNull{it.name=="RECURRENCE-ID"} ?: continue
        try{
            val uid=block.firstOrNull{it.name=="UID"}?.value ?: error("Missing UID")
            if(recurrence.params.containsKey("RANGE"))incomplete=true
            exceptions.add(uid to dateTime(recurrence,localZone).millis())
        }catch(_:Exception){incomplete=true}
    }
    for(block in blocks){
        try{
            fun get(n:String)=block.firstOrNull{it.name==n}
            if(get("STATUS")?.value.equals("CANCELLED",true))continue
            val start=dateTime(get("DTSTART") ?: error("Missing DTSTART"),localZone)
            val end=get("DTEND")?.let{dateTime(it,start.zone)}
            val explicitDuration=get("DURATION")?.value?.let{v->
                if(v.matches(Regex("P\\d+W")))Duration.ofDays(v.drop(1).dropLast(1).toLong()*7)
                else Duration.parse(v)
            }
            val duration=if(end!=null)Duration.ofMillis(end.millis()-start.millis()) else explicitDuration
                ?: if(start.allDay)Duration.ofDays(1) else Duration.ZERO
            require(!duration.isNegative&&duration<=Duration.ofDays(3660))
            val uid=get("UID")?.value ?: ""
            val isException=get("RECURRENCE-ID")!=null
            val excluded=block.filter{it.name=="EXDATE"}.flatMap{p->p.value.split(',').map{v->dateTime(p.copy(value=v),start.zone).millis()}}.toSet()
            val title=textValue(get("SUMMARY")?.value.orEmpty()).ifBlank{source.name}
            val occurrences=linkedSetOf(start)
            val rule=get("RRULE")
            if(rule!=null&&!isException){
                try{
                    val r=series(rule,start)
                    var date=start.local.toLocalDate()
                    val last=to.plusDays(2)
                    // Dates before the display window need not be materialized, but COUNT still starts at DTSTART.
                    if(r.count==null){val firstNeeded=from.minusDays(duration.toDays()+2)
                        if(firstNeeded>date)date=firstNeeded
                    }
                    var counted=0
                    while(date<=last){
                        require(--scanBudget>=0){"Recurrence expansion limit"}
                        val next=start.on(date)
                        if(r.until!=null&&next.millis()>r.until)break
                        if(date==start.local.toLocalDate()||r.matches(date,start.local.toLocalDate())){
                            counted++
                            if(r.count!=null&&counted>r.count)break
                            if(date>=from.minusDays(duration.toDays()+2))occurrences.add(next)
                        }
                        date=date.plusDays(1)
                    }
                }catch(_:Exception){incomplete=true}
            }
            for(p in block.filter{it.name=="RDATE"})for(v in p.value.split(',')){
                try{occurrences.add(dateTime(p.copy(value=v),start.zone))}catch(_:Exception){incomplete=true}
            }
            for(o in occurrences){
                val t=o.millis()
                if(t in excluded||!isException&&(uid to t) in exceptions)continue
                val ev=Event(title,t,t+duration.toMillis(),o.allDay,source.key(),source.color)
                if(!eventDate(ev,true).isBefore(from)&&!eventDate(ev).isAfter(to))result.add(ev)
                if(result.size>5000){incomplete=true;break}
            }
            if(result.size>5000)break
        }catch(_:Exception){incomplete=true}
    }
    return IcalResult(result.distinct().sortedBy{it.start}.take(5000),incomplete)
}
