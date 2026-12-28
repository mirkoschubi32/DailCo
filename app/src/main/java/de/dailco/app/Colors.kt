package de.dailco.app

import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

// HSL: hue in degrees, saturation and lightness in percent.
internal data class HslColor(val hue:Float,val saturation:Float,val lightness:Float) {
    fun toHex():String {
        val h=((hue%360f)+360f)%360f/60.0
        val s=saturation.coerceIn(0f,100f)/100.0
        val l=lightness.coerceIn(0f,100f)/100.0
        val c=(1-abs(2*l-1))*s
        val x=c*(1-abs(h%2-1))
        val m=l-c/2
        val (r,g,b)=when {
            h<1 -> Triple(c,x,0.0)
            h<2 -> Triple(x,c,0.0)
            h<3 -> Triple(0.0,c,x)
            h<4 -> Triple(0.0,x,c)
            h<5 -> Triple(x,0.0,c)
            else -> Triple(c,0.0,x)
        }
        fun channel(v:Double)=((v+m)*255).roundToInt().coerceIn(0,255)
        return String.format(Locale.ROOT,"#%02X%02X%02X",channel(r),channel(g),channel(b))
    }
}
internal fun hexToHsl(hex:String):HslColor {
    require(validHexColor(hex))
    val rgb=hex.substring(1).toInt(16)
    val r=(rgb shr 16 and 255)/255.0
    val g=(rgb shr 8 and 255)/255.0
    val b=(rgb and 255)/255.0
    val max=maxOf(r,g,b);val min=minOf(r,g,b);val d=max-min
    val l=(max+min)/2
    if(d==0.0)return HslColor(0f,0f,(l*100).toFloat())
    val s=d/(1-abs(2*l-1))
    val h=when(max){
        r -> ((g-b)/d)%6
        g -> (b-r)/d+2
        else -> (r-g)/d+4
    }
    return HslColor((((h*60)+360)%360).toFloat(),(s*100).toFloat(),(l*100).toFloat())
}
