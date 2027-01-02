package de.dailco.app

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.time.*
import java.time.format.DateTimeFormatter
import kotlin.math.*

@Composable
internal fun WeeklyForecast(w: Weather, today: LocalDate, s: Settings) {
    val dates = remember(today) { List(7) { today.plusDays(it.toLong()) } }
    val days = remember(w,today) { dates.map(w::dayOn) }
    var selected by remember(today) { mutableIntStateOf(0) }
    val colors = MaterialTheme.colorScheme
    val dark = colors.surface.luminance() < .4f
    val hot = if (dark) Color(0xFFFFDA55) else Color(0xFFE6AE00)
    val cold = if (dark) Color(0xFF75C8FF) else Color(0xFF1565AD)
    val highs = days.map { it?.high ?: Double.NaN }
    val lows = days.map { it?.low ?: Double.NaN }
    val temps = (highs + lows).filter { it.isFinite() }
    val minimum = temps.minOrNull() ?: 0.0
    val span = max(1.0, (temps.maxOrNull() ?: 0.0) - minimum)
    val maxRain = max(1.0, days.mapNotNull { it?.precipitationMm }.maxOrNull() ?: 0.0)
    val font = LocalDensity.current.fontScale.coerceAtLeast(1f)
    val graph = 116.dp * font
    fun level(v: Double) = if (v.isFinite()) (1 - (v-minimum)/span).toFloat() else .5f
    val label = MaterialTheme.typography.labelMedium
    val date = dates[selected]
    val day = days[selected]
    val weekday = DateTimeFormatter.ofPattern("EEE", s.locale())
    val shortDate = DateTimeFormatter.ofPattern("dd.MM.", s.locale())
    Text(s.tr("Tag 14 Uhr · Nacht 02 Uhr · Ortszeit","Day 14:00 · Night 02:00 · Local time"), style=label)
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val cell = maxOf(66.dp * font, maxWidth / 7)
        Box(Modifier.forecastBoundary().horizontalScroll(rememberScrollState())) {
            Row(Modifier.width(cell * 7).background(colors.onSurface.copy(alpha=.035f))) {
                dates.forEachIndexed { i, d ->
                    val active = i == selected
                    val mm = days[i]?.precipitationMm
                    Column(Modifier.width(cell)
                        .background(if (active) colors.primary.copy(alpha=.14f) else Color.Transparent)
                        .selectable(active, role=Role.Tab) { selected = i }
                        .padding(bottom=8.dp), horizontalAlignment=Alignment.CenterHorizontally) {
                        Spacer(Modifier.fillMaxWidth().height(3.dp).background(if(active) colors.primary else Color.Transparent))
                        Spacer(Modifier.height(6.dp))
                        Text(d.format(weekday),fontWeight=FontWeight.Bold,style=MaterialTheme.typography.labelLarge)
                        Text(d.format(shortDate),style=label)
                        Spacer(Modifier.height(5.dp))
                        val code = w.hourAt(d, LocalTime.of(14,0))?.code ?: -1
                        WeatherIcon(code,true,32.dp,s.tr("Tag","Day")+" · "+weatherDescription(code,s))
                        Box(Modifier.fillMaxWidth().height(graph).drawBehind {
                            val bottom = size.height
                            val mid = size.width/2
                            fun plot(values: List<Double>, color: Color) {
                                if (!values[i].isFinite()) return
                                fun y(k: Int) = bottom * (28 + 60*level(values[k])) / 116
                                // Split each cubic at its midpoint so adjacent cells meet smoothly.
                                for (dir in listOf(-1,1)) {
                                    val k = i + dir
                                    if (k !in values.indices || !values[k].isFinite()) continue
                                    val end = mid + dir*mid
                                    val half = (y(i)+y(k))/2
                                    val path = Path().apply {
                                        moveTo(mid,y(i))
                                        cubicTo(mid+dir*mid*.5f,y(i),end-dir*mid*.25f,(3*y(i)+y(k))/4,end,half)
                                    }
                                    drawPath(path,color,style=Stroke(2.dp.toPx()))
                                    path.lineTo(end,bottom)
                                    path.lineTo(mid,bottom)
                                    path.close()
                                    drawPath(path,Brush.verticalGradient(listOf(color.copy(alpha=.20f),Color.Transparent)))
                                }
                                drawCircle(color,3.dp.toPx(),Offset(mid,y(i)))
                            }
                            plot(highs,hot)
                            plot(lows,cold)
                        }) {
                            listOf(highs[i],lows[i]).forEachIndexed { j, v ->
                                val y = 28.dp*font + 60.dp*font*level(v)
                                if (v.isFinite()) Text(number(v)+"°",style=label,fontWeight=FontWeight.Bold,
                                    modifier=Modifier.align(Alignment.TopCenter).offset(y=y + (if(j==0) -23.dp else 5.dp)*font))
                            }
                        }
                        val night = w.hourAt(d, LocalTime.of(2,0))?.code ?: -1
                        WeatherIcon(night,false,28.dp,s.tr("Nacht","Night")+" · "+weatherDescription(night,s))
                        Spacer(Modifier.height(6.dp))
                        Text(risk(days[i]?.risk ?: -1),style=label)
                        Box(Modifier.height(36.dp).width(18.dp), contentAlignment=Alignment.BottomCenter) {
                            if (mm != null && mm>0) Spacer(Modifier.fillMaxWidth()
                                .height(maxOf(2.dp,32.dp*(mm/maxRain).toFloat())).background(cold))
                        }
                        Text(mm?.let { String.format(s.locale(),"%.1f",it) } ?: "—",style=label)
                    }
                }
            }

        }
    }
    Text(s.tr("Gelb: Höchstwert · Blau: Tiefstwert (°C)","Yellow: high · Blue: low (°C)"),style=label)
    Text(s.tr("Niederschlag · Wahrscheinlichkeit (%) und Menge (mm)","Precipitation · Probability (%) and amount (mm)"),style=label)
    Text(date.format(DateTimeFormatter.ofPattern("EEEE, dd.MM.",s.locale()))+" · "+
        if(day==null) s.tr("Keine Daten","No data") else weatherDescription(day.code,s)+" · "+number(day.low)+" – "+number(day.high)+" °C",
        style=MaterialTheme.typography.bodyMedium,fontWeight=FontWeight.SemiBold)
}
