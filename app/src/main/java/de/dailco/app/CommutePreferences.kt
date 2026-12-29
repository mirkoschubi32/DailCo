package de.dailco.app

/** Weather categories for the user's personal commute preference, not a road-safety assessment. */
enum class CommuteWeather(val de:String,val en:String,val icon:String) {
    SUNNY("Sonnig / klar","Sunny / clear","☀"),
    PARTLY_CLOUDY("Teils bewölkt","Partly cloudy","⛅"),
    CLOUDY("Bewölkt","Overcast","☁"),
    FOG("Nebel","Fog","≋"),
    RAIN("Regen / Nieselregen","Rain / drizzle","☔"),
    SNOW("Schnee","Snow","❄"),
    THUNDERSTORM("Gewitter","Thunderstorm","⛈");
    companion object {
        fun fromCode(code:Int):CommuteWeather?=when(code){
            0->SUNNY
            1,2->PARTLY_CLOUDY
            3->CLOUDY
            45,48->FOG
            51,53,55,56,57,61,63,65,66,67,80,81,82->RAIN
            71,73,75,77,85,86->SNOW
            95,96,99->THUNDERSTORM
            else->null
        }
    }
}
const val DEFAULT_COMMUTE_MIN_TEMP=8
const val MIN_COMMUTE_TEMP=-20
const val MAX_COMMUTE_TEMP=40
val DEFAULT_COMMUTE_WEATHER=CommuteWeather.entries.toSet()
enum class CommuteSuitability { MATCH, NO_MATCH, UNKNOWN }

internal fun commuteSuitability(ride:RideForecast,allowed:Set<CommuteWeather>,minTemp:Int,offline:Boolean=false):CommuteSuitability {
    if(offline||!ride.complete||ride.departure==null||ride.conditionHours.size!=ride.intervalEnds.size+1)
        return CommuteSuitability.UNKNOWN
    if(ride.conditionHours.any{!it.temp.isFinite()||CommuteWeather.fromCode(it.code)==null})
        return CommuteSuitability.UNKNOWN
    return if(ride.conditionHours.all{it.temp>minTemp&&(CommuteWeather.fromCode(it.code)?.let{type->type in allowed}==true)})
        CommuteSuitability.MATCH else CommuteSuitability.NO_MATCH
}
