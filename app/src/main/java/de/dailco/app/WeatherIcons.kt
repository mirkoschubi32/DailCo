package de.dailco.app

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.input.nestedscroll.*
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.*

// Do not pass leftover chart motion to the location pager at the edge.
private object ForecastBoundary : NestedScrollConnection {
    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource) =
        Offset(available.x, 0f)
    override suspend fun onPostFling(consumed: Velocity, available: Velocity) =
        Velocity(available.x, 0f)
}

internal fun Modifier.forecastBoundary() = nestedScroll(ForecastBoundary)

// One clock per location. Read it only in the drawing pass, never in the dashboard.
internal val WeatherPhase = staticCompositionLocalOf<State<Float>> { mutableFloatStateOf(0f) }

@Composable
internal fun WeatherMotion(active: Boolean, content: @Composable ColumnScope.() -> Unit) {
    val clock = remember { Animatable(0f) }
    var trigger by remember { mutableIntStateOf(0) }
    LaunchedEffect(active, trigger) {
        clock.snapTo(0f)
        if (active) clock.animateTo(1f, tween(3000, easing = LinearEasing))
    }
    CompositionLocalProvider(WeatherPhase provides clock.asState()) {
        Column(Modifier.fillMaxWidth().pointerInput(Unit) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                trigger++
            }
        }, verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
    }
}

@Composable
internal fun SunHorizonLabel(rising: Boolean, label: String) {
    val phase = WeatherPhase.current
    val horizon = MaterialTheme.colorScheme.onSurface.copy(alpha = .68f)
    val sun = if (rising) Color(0xFFFFCC00) else Color(0xFFFF791A)
    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Canvas(Modifier.size(30.dp)) {
            val progress = FastOutSlowInEasing.transform(phase.value)
            val altitude = if (rising) progress else 1f - progress
            // Leave half the disc visible at sunset, even when motion is disabled.
            val center = Offset(24f, 35f - 16f * altitude)
            scale(size.width / 48f, size.height / 48f, pivot = Offset.Zero) {
                clipRect(0f, 0f, 48f, 35f) {
                    drawCircle(sun, 10f, center)
                    repeat(12) { ray ->
                        rotate(ray * 30f, center) {
                            drawLine(sun, center - Offset(0f, 13.5f),
                                center - Offset(0f, 17f), 3f, StrokeCap.Round)
                        }
                    }
                }
                drawLine(horizon, Offset(3f, 35f), Offset(45f, 35f), 2.5f, StrokeCap.Round)
                drawLine(sun, Offset(15f, 41f), Offset(33f, 41f), 2.5f, StrokeCap.Round)
            }
        }
        androidx.compose.material3.Text(label, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
internal fun WeatherIcon(code: Int, daylight: Boolean, size: Dp, description: String? = null) {
    val phase = WeatherPhase.current
    val dark = MaterialTheme.colorScheme.surface.luminance() < .4f
    val gold = if (dark) Color(0xFFFFD466) else Color(0xFFE99A00)
    val blue = if (dark) Color(0xFF75CFFF) else Color(0xFF1474BE)
    val grey = if (dark) Color(0xFFBDC6CE) else Color(0xFF808D99)
    val ink = MaterialTheme.colorScheme.onSurface
    Canvas(Modifier.size(size).semantics { if (description != null) contentDescription = description }) {
        val t = phase.value
        val wave = sin(t * 2f * PI.toFloat())
        scale(this.size.width / 48f, this.size.height / 48f, pivot = Offset.Zero) {
            fun line(c: Color, x: Float, y: Float, u: Float, v: Float, width: Float = 3f) =
                drawLine(c, Offset(x,y), Offset(u,v), width, StrokeCap.Round)
            if (code in 0..2) {
                val center = if (code == 0) Offset(22f,23f) else Offset(17f,17f)
                if (daylight) {
                    drawCircle(gold, 10f, center)
                    repeat(8) { i ->
                        rotate(i * 45f + t * 45f, center) {
                            line(gold, center.x, center.y-14, center.x, center.y-17)
                        }
                    }
                } else {
                    val moon = Path.combine(PathOperation.Difference,
                        Path().apply { addOval(Rect(center, 15f)) },
                        Path().apply { addOval(Rect(center + Offset(7f,-6f), 13f)) })
                    drawPath(moon, gold)
                    repeat(2) { i ->
                        val x = 30f + 10*i
                        val y = 8f + 9*i
                        val r = 2.6f + wave * (if (i==0) 1 else -1)
                        line(gold,x-r,y,x+r,y,2f)
                        line(gold,x,y-r,x,y+r,2f)
                    }
                }
            }
            when (code) {
                0 -> Unit
                45,48 -> repeat(3) { i ->
                    val x = 7f + wave * (if (i==1) -4 else 4)
                    line(grey,x,14f+i*10,x+34,14f+i*10,4f)
                }
                in 1..3, in 51..67, in 71..77, in 80..82,85,86,in 95..99 -> {
                    val snow = code in 71..77 || code in 85..86
                    if (code >= 95) {
                        val flash = (1f - abs(t-.42f)*12).coerceIn(0f,1f)
                        drawPath(Path().apply {
                            moveTo(23f,23f); lineTo(14f,36f); lineTo(23f,36f)
                            lineTo(19f,47f); lineTo(35f,30f); lineTo(26f,30f); close()
                        }, lerp(gold, Color.White, flash))
                    } else if (code > 3) {
                        repeat(3) { i ->
                            val f = (t * (if (snow) 2 else 4) + i*.33f + .2f) % 1f
                            val y = 28f + f*15
                            val x = 13f + i*11 + if (snow) wave*2 else -f*4
                            val color = blue.copy(alpha = min(1f, (1-f)*5))
                            if (snow) repeat(3) { j ->
                                rotate(60f*j,Offset(x,y)) { line(color,x-3,y,x+3,y,1.8f) }
                            } else line(color,x,y,x-1.6f,y+4.5f,3.4f)
                        }
                    }
                    translate(if (code<=3) wave*3 else 0f, when(code){ 1,2 -> 10f; 3 -> 6f; else -> 0f }) {
                        fun cloud(color: Color, rim: Float = 0f) {
                            drawCircle(color,8f+rim,Offset(12f,19f))
                            drawCircle(color,11f+rim,Offset(23f,14f))
                            drawCircle(color,9f+rim,Offset(35f,18f))
                            drawRect(color,Offset(12f,17f),Size(23f,10f+rim))
                        }
                        val rain = code in 51..67 || code in 80..82
                        if (!rain && !dark) cloud(Color(0xFF92A4B3), 1.6f)
                        cloud(if (rain) grey else Color.White)
                    }
                }
                else -> line(ink,16f,24f,32f,24f)
            }
        }
    }
}

@Composable
internal fun CommuteFace(matches: Boolean, label: String? = null, size: Dp = 38.dp) {
    val fill = if (matches) Color(0xFF65CF86) else Color(0xFFB2B6BA)
    val ink = Color(0xFF202729)
    Canvas(Modifier.size(size).semantics { if (label != null) contentDescription = label }) {
        scale(this.size.width / 40f, this.size.height / 40f, pivot = Offset.Zero) {
            drawCircle(fill, 19f, Offset(20f,20f))
            for (x in listOf(14f,26f)) {
                drawOval(ink, Offset(x-1.8f,11.5f), Size(3.6f,5.5f))
            }
            drawArc(
                color = ink,
                startAngle = if (matches) 15f else 195f,
                sweepAngle = 150f,
                useCenter = false,
                topLeft = Offset(11f, if (matches) 12f else 22f),
                size = Size(18f, 18f)
            )
        }
    }
}

@Composable
internal fun RainProbabilityIcon(label: String) {
    val blue = if (MaterialTheme.colorScheme.surface.luminance() < .4f)
        Color(0xFF75CFFF) else Color(0xFF1474BE)
    val drop = remember {
        Path().apply {
            moveTo(0f, -3.4f)
            cubicTo(-0.5f, -2f, -1.6f, 0f, -1.6f, 1.4f)
            cubicTo(-1.6f, 3.7f, 1.6f, 3.7f, 1.6f, 1.4f)
            cubicTo(1.6f, 0f, 0.5f, -2f, 0f, -3.4f)
            close()
        }
    }
    Canvas(Modifier.size(18.dp).semantics { contentDescription = label }) {
        scale(size.width / 18f, size.height / 18f, pivot = Offset.Zero) {
            rotate(28f, pivot = Offset(9f, 9f)) {
                translate(4f, 8f) { drawPath(drop, blue) }
                translate(9f, 12f) { drawPath(drop, blue) }
                translate(13f, 5f) { drawPath(drop, blue) }
            }
        }
    }
}
