package de.dailco.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import java.util.UUID

@Composable
internal fun CalendarColorDot(hex:String?){
    val color=hex?.takeIf(::validHexColor)?.let{Color(0xFF000000L or it.drop(1).toLong(16))}
        ?: MaterialTheme.colorScheme.primary
    Box(Modifier.size(12.dp).background(color,CircleShape))
}

private data class CalendarPreset(val color:String,val de:String,val en:String)

private val calendarPresets=listOf(
    CalendarPreset("#E53935","Rot","Red"),
    CalendarPreset("#F57C00","Orange","Orange"),
    CalendarPreset("#FBC02D","Gelb","Yellow"),
    CalendarPreset("#43A047","Grün","Green"),
    CalendarPreset("#00897B","Türkis","Teal"),
    CalendarPreset("#568EC2","Blau","Blue"),
    CalendarPreset("#5C6BC0","Indigo","Indigo"),
    CalendarPreset("#8E24AA","Violett","Purple"),
    CalendarPreset("#D81B60","Pink","Pink"),
    CalendarPreset("#795548","Braun","Brown"),
    CalendarPreset("#757575","Grau","Gray")
)

@Composable
private fun CalendarColorPicker(s:Settings,color:String,onChange:(String)->Unit){
    var menu by remember{mutableStateOf(false)}
    var showHex by remember{mutableStateOf(false)}
    val current=calendarPresets.firstOrNull{it.color.equals(color,ignoreCase=true)}
    val name=current?.let{s.tr(it.de,it.en)} ?: s.tr("Eigene Farbe","Custom color")
    Text(s.tr("Kalenderfarbe","Calendar color"),style=MaterialTheme.typography.labelMedium)
    Box(Modifier.fillMaxWidth()){
        OutlinedButton(onClick={menu=true},modifier=Modifier.fillMaxWidth()){
            CalendarColorDot(color)
            Spacer(Modifier.width(10.dp))
            Text(name,modifier=Modifier.weight(1f))
            Text("▾")
        }
        DropdownMenu(expanded=menu,onDismissRequest={menu=false},modifier=Modifier.heightIn(max=320.dp)){
            calendarPresets.forEach{preset->
                DropdownMenuItem(
                    text={Row(verticalAlignment=Alignment.CenterVertically){
                        CalendarColorDot(preset.color)
                        Spacer(Modifier.width(12.dp))
                        Text(s.tr(preset.de,preset.en),modifier=Modifier.weight(1f))
                        if(preset.color.equals(color,ignoreCase=true))Text("✓")
                    }},
                    onClick={onChange(preset.color);showHex=false;menu=false}
                )
            }
            HorizontalDivider()
            DropdownMenuItem(text={Text(s.tr("Eigene Farbe (Hex)","Custom color (hex)"))},
                onClick={showHex=true;menu=false})
        }
    }
    if(showHex){
        OutlinedTextField(color,{onChange(it.take(7))},label={Text(s.tr("Farbe (#RRGGBB)","Colour (#RRGGBB)"))},
            singleLine=true,isError=!validHexColor(color),modifier=Modifier.fillMaxWidth())
    }
}

@Composable
internal fun InternetCalendarSettings(s:Settings,onChange:(Settings)->Unit){
    var editing by remember{mutableStateOf<CalendarSubscription?>(null)}
    Text(s.tr("Internetkalender (iCal)","Internet calendars (iCal)"),fontWeight=FontWeight.SemiBold)
    Text(s.tr("Kalender über eine HTTPS- oder webcal-Adresse abonnieren. Die App ruft Termine direkt ab; Änderungen sind nach dem nächsten Abruf sichtbar. Abonnements sind schreibgeschützt.",
        "Subscribe via HTTPS or webcal. Events are retrieved directly; changes appear after the next refresh. Subscriptions are read-only."),style=MaterialTheme.typography.bodySmall)
    s.calendarSubscriptions.forEach{item->
        key(item.id){
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
                CalendarColorDot(item.color);Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)){
                    Text(item.name,fontWeight=FontWeight.Medium)
                    Text(s.tr("iCal-Abonnement","iCal subscription"),style=MaterialTheme.typography.labelSmall)
                }
                Switch(item.enabled,{value->onChange(s.copy(calendarSubscriptions=s.calendarSubscriptions.map{if(it.id==item.id)it.copy(enabled=value)else it}))})
                TextButton(onClick={editing=item}){Text("✎")}
                TextButton(onClick={onChange(s.copy(calendarSubscriptions=s.calendarSubscriptions.filterNot{it.id==item.id}))}){Text("×")}
            }
        }
    }
    Button(enabled=s.calendarSubscriptions.size<MAX_CALENDAR_SUBSCRIPTIONS,onClick={editing=CalendarSubscription(UUID.randomUUID().toString(),"","")}){Text(s.tr("+ Internetkalender","+ Internet calendar"))}
    Text(s.tr("Private Kalenderlinks können Zugangsschlüssel enthalten. Sie werden nur in der verschlüsselten Komplettsicherung exportiert. Bei normalen JSON-Sicherungen bleiben bestehende Abonnements auf diesem Gerät unverändert.",
        "Private calendar links may contain access tokens. They are exported only in encrypted full backups. Ordinary JSON restores keep existing subscriptions on this device."),style=MaterialTheme.typography.bodySmall)
    editing?.let{original->
        var name by remember(original.id){mutableStateOf(original.name)}
        var url by remember(original.id){mutableStateOf(original.url)}
        var color by remember(original.id){mutableStateOf(original.color)}
        var showUrl by remember(original.id){mutableStateOf(false)}
        val normalized=normalizeCalendarUrl(url)
        val valid=name.trim().isNotBlank()&&validHttps(normalized)&&validHexColor(color)&&s.calendarSubscriptions.none{it.id!=original.id&&it.url==normalized}
        AlertDialog(onDismissRequest={editing=null},title={Text(s.tr("Internetkalender","Internet calendar"))},
            text={Column(Modifier.heightIn(max=480.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)){
                OutlinedTextField(name,{name=it.take(100)},label={Text(s.tr("Name","Name"))},singleLine=true,modifier=Modifier.fillMaxWidth())
                OutlinedTextField(url,{url=it.take(2048)},label={Text(s.tr("Private iCal-Adresse","Private iCal address"))},singleLine=true,
                    modifier=Modifier.fillMaxWidth(),visualTransformation=if(showUrl)VisualTransformation.None else PasswordVisualTransformation(),
                    isError=url.isNotBlank()&&(!validHttps(normalized)||s.calendarSubscriptions.any{it.id!=original.id&&it.url==normalized}))
                TextButton(onClick={showUrl=!showUrl}){Text(if(showUrl)s.tr("Adresse verbergen","Hide address") else s.tr("Adresse anzeigen","Show address"))}
                CalendarColorPicker(s,color){color=it}
                Text(s.tr("Nur HTTPS-Verbindungen. Keine Anmeldung in der App nötig, wenn der Link bereits Zugriff erlaubt.","HTTPS only. No app login needed if the link itself grants access."),style=MaterialTheme.typography.bodySmall)
            }},
            confirmButton={TextButton(enabled=valid,onClick={
                val updated=original.copy(name=name.trim(),url=normalized,color=color.uppercase(java.util.Locale.ROOT))
                val list=if(s.calendarSubscriptions.any{it.id==original.id})s.calendarSubscriptions.map{if(it.id==original.id)updated else it}else s.calendarSubscriptions+updated
                if(list.size<=MAX_CALENDAR_SUBSCRIPTIONS){onChange(s.copy(calendarSubscriptions=list));editing=null}
            }){Text(s.tr("Übernehmen","Apply"))}},
            dismissButton={TextButton(onClick={editing=null}){Text(s.tr("Abbrechen","Cancel"))}})
    }
}
