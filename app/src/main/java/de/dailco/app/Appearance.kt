package de.dailco.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.util.Locale

internal fun hexColor(hex:String):Color = Color((0xFF000000L or hex.substring(1).toLong(16)).toInt())

internal fun customColorScheme(palette:CustomPalette):ColorScheme {
    require(palette.readable())
    val bg=hexColor(palette.background)
    val card=hexColor(palette.card)
    val text=hexColor(palette.text)
    val cardText=hexColor(palette.cardText)
    val isDark=relativeLuminance(palette.card)<0.179
    fun readableAccent(vararg candidates:String):Color {
        val hex=candidates.firstOrNull{
            contrastRatio(it,palette.card)>=4.5
        } ?: palette.cardText
        return hexColor(hex)
    }
    fun bestOn(c:Color):Color {
        // Use the same linear RGB luminance calculation for opaque generated colors.
        fun channel(x:Float)= (x.coerceIn(0f,1f)*255+0.5f).toInt()
        val h=String.format(Locale.ROOT,"#%02X%02X%02X",channel(c.red),channel(c.green),channel(c.blue))
        return if(contrastRatio(h,"#FFFFFF")>=contrastRatio(h,"#000000"))Color.White else Color.Black
    }
    val primary=readableAccent("#176B61","#8DD9C5")
    val error=readableAccent("#B3261E","#FFB4AB")
    val variant=card
    val selected=lerp(card,primary,0.16f)
    val outline=lerp(card,cardText,0.48f)
    val base=if(isDark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary=primary,onPrimary=bestOn(primary),primaryContainer=selected,onPrimaryContainer=bestOn(selected),
        secondary=primary,onSecondary=bestOn(primary),secondaryContainer=selected,onSecondaryContainer=bestOn(selected),
        tertiary=primary,onTertiary=bestOn(primary),tertiaryContainer=selected,onTertiaryContainer=bestOn(selected),
        background=bg,onBackground=text,surface=card,onSurface=cardText,surfaceTint=card,
        surfaceVariant=variant,onSurfaceVariant=cardText,outline=outline,outlineVariant=lerp(card,cardText,0.25f),
        error=error,onError=bestOn(error),errorContainer=lerp(card,error,0.12f),onErrorContainer=bestOn(lerp(card,error,0.12f)),
        inverseSurface=cardText,inverseOnSurface=bestOn(cardText),inversePrimary=bestOn(cardText),
        surfaceDim=card,surfaceBright=card,surfaceContainerLowest=card,surfaceContainerLow=card,
        surfaceContainer=card,surfaceContainerHigh=card,surfaceContainerHighest=card
    )
}

@Composable
internal fun AppearanceSettings(s:Settings,onChange:(Settings)->Unit) {
    Text(s.tr("Farbmodus","Color mode"),fontWeight=FontWeight.SemiBold)
    val options=listOf("system" to s.tr("System","System"),"light" to s.tr("Hell","Light"),
        "dark" to s.tr("Dunkel","Dark"),"custom" to s.tr("Eigene Farben","Custom colors"))
    options.chunked(2).forEach { group ->
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
            group.forEach{(value,label)->
                FilterChip(selected=s.theme==value,onClick={onChange(s.copy(theme=value))},
                    label={Text(label)},modifier=Modifier.weight(1f))
            }
        }
    }
    if(s.theme!="custom")return
    val p=s.palette

    ColorField(s,s.tr("Hintergrundfarbe","Background color"),p.background,{p.copy(background=it)}) { onChange(s.copy(palette=it)) }
    ColorField(s,s.tr("Kartenfarbe","Card color"),p.card,{p.copy(card=it)}) { onChange(s.copy(palette=it)) }
    ColorField(s,s.tr("Schriftfarbe Hintergrund","Background text"),p.text,{p.copy(text=it)}) { onChange(s.copy(palette=it)) }
    ColorField(s,s.tr("Schriftfarbe Karten","Card text"),p.cardText,{p.copy(cardText=it)}) { onChange(s.copy(palette=it)) }
    Text(s.tr("Vorschau","Preview"),fontWeight=FontWeight.SemiBold)
    PalettePreview(p,s)
    ContrastWarnings(p,s)
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
        OutlinedButton(onClick={onChange(s.copy(palette=CustomPalette()))},modifier=Modifier.weight(1f)){Text(s.tr("Hell","Light"))}
        OutlinedButton(onClick={onChange(s.copy(palette=CustomPalette.DARK))},modifier=Modifier.weight(1f)){Text(s.tr("Dunkel","Dark"))}
    }
    TextButton(onClick={onChange(s.copy(theme="system",palette=CustomPalette()))}){Text(s.tr("Standard wiederherstellen","Restore defaults"))}
}

@Composable
private fun PalettePreview(p:CustomPalette,s:Settings) {
    Column(Modifier.fillMaxWidth().background(hexColor(p.background),RoundedCornerShape(12.dp)).padding(12.dp),
        verticalArrangement=Arrangement.spacedBy(8.dp)){
        Text(s.tr("Guten Morgen!","Good morning!"),color=hexColor(p.text),style=MaterialTheme.typography.titleLarge,fontWeight=FontWeight.Bold)
        Column(Modifier.fillMaxWidth().background(hexColor(p.card),RoundedCornerShape(8.dp)).padding(12.dp)){
            Text(s.tr("Wetter","Weather"),color=hexColor(p.cardText),fontWeight=FontWeight.SemiBold)
            Text("⛅  8 °C",color=hexColor(p.cardText),style=MaterialTheme.typography.titleLarge)
            Text(s.tr("Beispieltext","Sample text"),color=hexColor(p.cardText),style=MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun ContrastWarnings(p:CustomPalette,s:Settings) {
    if(!p.backgroundReadable())Text(s.tr("Schrift auf dem Hintergrund: Kontrast zu gering.","Background text: contrast too low."),style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.error)
    if(!p.cardReadable())Text(s.tr("Schrift auf den Karten: Kontrast zu gering.","Card text: contrast too low."),style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.error)
}

@Composable
private fun ColorField(s:Settings,label:String,value:String,update:(String)->CustomPalette,onChange:(CustomPalette)->Unit) {
    var open by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
        Box(Modifier.size(36.dp).background(hexColor(value),RoundedCornerShape(8.dp))
            .border(1.dp,MaterialTheme.colorScheme.outline,RoundedCornerShape(8.dp)))
        Text(label,Modifier.weight(1f),fontWeight=FontWeight.Medium)
        TextButton(onClick={open=true}){Text(s.tr("Ändern","Change"))}
    }
    if(open)ColorDialog(s,label,value,update,onDismiss={open=false},onSelect={onChange(it);open=false})
}

@Composable
private fun ColorDialog(s:Settings,label:String,value:String,update:(String)->CustomPalette,onDismiss:()->Unit,onSelect:(CustomPalette)->Unit) {
    var hsl by remember(value){mutableStateOf(hexToHsl(value))}
    val preview=update(hsl.toHex())
    fun color(h:Float,sat:Float,light:Float)=hexColor(HslColor(h,sat,light).toHex())
    AlertDialog(onDismissRequest=onDismiss,title={Text(label)},text={
        Column(Modifier.fillMaxWidth().heightIn(max=450.dp).verticalScroll(rememberScrollState()),
            verticalArrangement=Arrangement.spacedBy(4.dp)){
            ColorBar(s.tr("Farbton","Hue"),hsl.hue,360f,"°",
                (0..6).map{color(it*60f,100f,50f)}){hsl=hsl.copy(hue=it)}
            ColorBar(s.tr("Sättigung","Saturation"),hsl.saturation,100f," %",
                listOf(color(hsl.hue,0f,hsl.lightness),color(hsl.hue,100f,hsl.lightness))){hsl=hsl.copy(saturation=it)}
            ColorBar(s.tr("Helligkeit","Lightness"),hsl.lightness,100f," %",
                listOf(Color.Black,color(hsl.hue,hsl.saturation,50f),Color.White)){hsl=hsl.copy(lightness=it)}
            Box(Modifier.fillMaxWidth().height(32.dp).background(hexColor(hsl.toHex()),RoundedCornerShape(8.dp))
                .border(1.dp,MaterialTheme.colorScheme.outline,RoundedCornerShape(8.dp)))
            PalettePreview(preview,s)
            ContrastWarnings(preview,s)
        }
    },confirmButton={TextButton(onClick={onSelect(preview)}){Text(s.tr("Übernehmen","Apply"))}},
        dismissButton={TextButton(onClick=onDismiss){Text(s.tr("Abbrechen","Cancel"))}})
}

@Composable
private fun ColorBar(label:String,value:Float,max:Float,suffix:String,colors:List<Color>,onChange:(Float)->Unit) {
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){
        Text(label,style=MaterialTheme.typography.bodyMedium)
        Text("${value.toInt()}$suffix",style=MaterialTheme.typography.labelMedium)
    }
    Box(Modifier.fillMaxWidth().height(46.dp)){
        Box(Modifier.fillMaxWidth().padding(horizontal=10.dp).height(16.dp).align(Alignment.Center)
            .background(Brush.horizontalGradient(colors),RoundedCornerShape(8.dp))
            .border(1.dp,MaterialTheme.colorScheme.outline,RoundedCornerShape(8.dp)))
        Slider(value=value,onValueChange=onChange,valueRange=0f..max,modifier=Modifier.fillMaxWidth().align(Alignment.Center).semantics{contentDescription=label},
            colors=SliderDefaults.colors(thumbColor=MaterialTheme.colorScheme.onSurface,
                activeTrackColor=Color.Transparent,inactiveTrackColor=Color.Transparent,
                activeTickColor=Color.Transparent,inactiveTickColor=Color.Transparent))
    }
}

@Composable
internal fun ModuleColorSettings(s:Settings,onChange:(Settings)->Unit){
    val scheme=MaterialTheme.colorScheme
    val baseBg=colorToHex(scheme.background)
    val baseText=readableText(baseBg,colorToHex(scheme.onBackground))
    val defaultCard=colorToHex(scheme.surface)
    val defaultText=colorToHex(scheme.onSurface)
    Text(s.tr("Einzelne Kartenfarben","Individual card colors"),fontWeight=FontWeight.Bold)
    s.dashboardModules.forEach{config->
        key(config.module){
            val module=config.module
            var open by remember{mutableStateOf(false)}
            val color=s.moduleColors[module] ?: defaultCard
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)){
                Box(Modifier.size(30.dp).background(hexColor(color),RoundedCornerShape(6.dp)).border(1.dp,scheme.outline,RoundedCornerShape(6.dp)))
                Text(s.tr(module.de,module.en),Modifier.weight(1f))
                if(module in s.moduleColors)TextButton(onClick={onChange(s.copy(moduleColors=s.moduleColors-module))}){Text("↺")}
                TextButton(onClick={open=true}){Text(s.tr("Ändern","Change"))}
            }
            if(open)ColorDialog(s,s.tr(module.de,module.en),color,{hex->
                CustomPalette(baseBg,hex,baseText,readableText(hex,defaultText))
            },onDismiss={open=false},onSelect={p->onChange(s.copy(moduleColors=s.moduleColors+(module to p.card)));open=false})
        }
    }
    if(s.moduleColors.isNotEmpty())TextButton(onClick={onChange(s.copy(moduleColors=emptyMap()))}){Text(s.tr("Alle Kartenfarben zurücksetzen","Reset all card colors"))}
}
