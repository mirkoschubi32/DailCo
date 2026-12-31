package de.dailco.app

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

@Composable
internal fun PrivacyCard(s: Settings, onClearCache: () -> Unit) {
    var confirm by remember { mutableStateOf(false) }
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
            Text(s.tr("Datenschutz","Privacy"),style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.Bold)
            Text(s.tr("Keine Registrierung, keine integrierte Werbung oder Analyse. Deine Listen, Notizen und Einstellungen bleiben in DailCo auf deinem Gerät. Es gibt keinen DailCo-Vermittlungsserver.",
                "No registration, integrated ads or analytics. Your lists, notes and settings remain on your device in DailCo. There is no DailCo relay server."))
            Text(s.tr("Internet: Wetterdienste erhalten die gewählten Orte, Kraken das Handelspaar. Internetkalender und RSS-Anbieter erhalten ihre eingetragenen Adressen, E-Mail-Anbieter die IMAP-Anmeldung und Abfragen. Diese Dienste sehen auch Verbindungsdaten wie die IP-Adresse.",
                "Internet: weather services receive selected places; Kraken receives the market pair. Calendar and RSS providers receive the configured URLs; email providers receive IMAP credentials and requests. These services also see connection data such as your IP address."))
            Text(s.tr("Verschlüsselung","Encryption"),fontWeight=FontWeight.SemiBold)
            Text(s.tr("Neben dem Android-App-Schutz verschlüsselt DailCo Einstellungen, lokale Listen, gespeicherte Online-Daten und E-Mail-Zugänge mit AES-256-GCM. Android verwaltet die Schlüssel; du musst kein weiteres Passwort eingeben. Die Daten sind während der Nutzung lesbar. Normale JSON-/CSV-Exporte sind unverschlüsselt. Wähle für vertrauliche Sicherungen die Komplettsicherung mit eigenem Passwort.",
                "In addition to Android app isolation, DailCo encrypts settings, local lists, cached online data and email credentials with AES-256-GCM. Android manages the keys; no additional password is needed. Data is readable during use. Regular JSON/CSV exports are unencrypted. Use the full backup with your own password for confidential backups."))
            HorizontalDivider()
            Text(s.tr("Zwischenspeicher","Cache"),fontWeight=FontWeight.SemiBold)
            Text(s.tr("Der Zwischenspeicher ermöglicht die Anzeige bereits abgerufener Online-Daten, auch ohne Internet. Löschen ist vor allem bei fehlerhaften oder veralteten Offline-Daten sinnvoll. Nicht mehr benötigte Einträge werden entfernt. Aktive Quellen werden beim Verlassen der Einstellungen erneut abgefragt und belegen wieder Speicherplatz. Für Wetter gilt weiterhin die Abrufpause; gegebenenfalls ist ein späterer Abruf nötig. Ein regelmäßiges Löschen ist nicht erforderlich. Einstellungen, Aufgaben, Notizen, Einkaufslisten, Konten, Adressen, Systemkalender und Abrufzähler bleiben erhalten.",
                "The cache lets you view previously retrieved online data even without a connection. Clearing is useful mainly for outdated or faulty offline data. Unused entries are removed. Active sources reload after leaving settings and occupy storage again. Weather cooldown still applies; a later refresh may be needed. Regular clearing is not necessary. Settings, tasks, notes, shopping lists, accounts, URLs, system calendars and usage counters remain."))
            OutlinedButton(onClick={confirm=true},modifier=Modifier.fillMaxWidth()){
                Text(s.tr("Zwischenspeicher löschen","Clear cache"))
            }
            ProjectLink(s.tr("Ausführliche Datenschutzinformationen","Detailed privacy information"),"$PROJECT_URL/blob/main/PRIVACY.md",s.language)
            Text(s.tr("ChatGPT unterstützt die Entwicklung; die App selbst überträgt keine Nutzerdaten an ChatGPT.","ChatGPT assists development; the app itself does not send user data to ChatGPT."),
                style=MaterialTheme.typography.bodySmall)
        }
    }
    if(confirm)AlertDialog(onDismissRequest={confirm=false},title={Text(s.tr("Zwischenspeicher löschen?","Clear cache?"))},
        text={Text(s.tr("Die gespeicherten Online-Daten sind bis zum nächsten erfolgreichen Abruf offline nicht verfügbar. Einstellungen und persönliche Listen bleiben erhalten.",
            "Cached online data will be unavailable offline until the next successful retrieval. Settings and personal lists remain."))},
        confirmButton={TextButton(onClick={confirm=false;onClearCache()}){Text(s.tr("Löschen","Clear"))}},
        dismissButton={TextButton(onClick={confirm=false}){Text(s.tr("Abbrechen","Cancel"))}})
}

@Composable
internal fun WeatherRefreshHint(s:Settings) {
    Text(s.tr("Beim Öffnen: Wetterdaten bis 45 Minuten wiederverwenden. Manuell: frühestens nach 15 Minuten je Standort. Automatisch nur bei geöffneter App (Abstand mindestens 30 Minuten).",
        "On open: reuse weather data for up to 45 minutes. Manual: at least 15 minutes between requests per location. Automatic polling only while the app is visible (at least 30 minutes apart)."),
        style=MaterialTheme.typography.bodySmall)
}

@Composable
internal fun WeatherQuotaCard(s:Settings,repo:DataRepository){
    var snapshot by remember(repo){mutableStateOf<QuotaSnapshot?>(null)}
    var unavailable by remember(repo){mutableStateOf(false)}
    LaunchedEffect(repo){
        while(true){
            val result=withContext(Dispatchers.IO){runCatching{repo.weatherQuota()}}
            snapshot=result.getOrNull()
            unavailable=result.isFailure
            delay(2_000L)
        }
    }
    Text(s.tr("Open-Meteo · Lokale Abrufstatistik","Open-Meteo · Local usage"),fontWeight=FontWeight.SemiBold)
    Text(s.tr("Versuchte HTTP-Anfragen (einschließlich Fehlern) auf diesem Gerät.","Attempted HTTP requests (including failures) on this device."),style=MaterialTheme.typography.bodySmall)
    val labels=listOf(s.tr("Letzte Minute","Last minute"),s.tr("Letzte Stunde","Last hour"),s.tr("Letzte 24 Std.","Last 24 hours"))
    val data=snapshot
    if(unavailable)Text(s.tr("Zähler nicht verfügbar.","Counters unavailable."),color=MaterialTheme.colorScheme.error)
    else if(data==null)Text(s.tr("Zähler werden geladen…","Loading counters…"))
    else {
        for((i,count) in data.counts.withIndex()){
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){
                Text(labels[i],style=MaterialTheme.typography.bodyMedium)
                Text(count.attempts.toString(),fontWeight=FontWeight.SemiBold)
            }
        }
    }
    HorizontalDivider()
    Text(s.tr("Open-Meteo · Serverinformationen","Open-Meteo · Server information"),fontWeight=FontWeight.SemiBold)
    val missing=s.tr("Nicht übermittelt","Not provided")
    val response=data?.response
    val dateFormatter=DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM)
        .withLocale(if(s.language=="de") Locale.GERMANY else Locale.ENGLISH)
        .withZone(ZoneId.systemDefault())
    fun date(value:Long?)=value?.let { dateFormatter.format(Instant.ofEpochMilli(it)) } ?: missing
    if(response==null)Text(s.tr("Noch keine gespeicherte Serverantwort.","No saved server response yet."),style=MaterialTheme.typography.bodySmall)
    else {
        val endpoint=when(response.endpoint){
            MeteoEndpoint.FORECAST -> s.tr("Wetter","Forecast")
            MeteoEndpoint.GEOCODING -> s.tr("Ortssuche","Location search")
        }
        Text("$endpoint · HTTP ${response.status} · ${date(response.time)}",style=MaterialTheme.typography.bodySmall)
    }
    QuotaHeaderRow("X-RateLimit-Limit",s.tr("Geltendes Abruflimit","Applicable request limit"),response?.limit ?: missing)
    QuotaHeaderRow("X-RateLimit-Remaining",s.tr("Verbleibendes Kontingent","Remaining allowance"),response?.remaining ?: missing)
    QuotaHeaderRow("X-RateLimit-Reset",s.tr("Zeitpunkt der Rücksetzung","Reset time"),date(response?.resetAt))
    QuotaHeaderRow("Retry-After",s.tr("Wartezeit nach einer Ablehnung","Wait time after rejection"),
        response?.let { info -> info.retryAt?.let { deadline ->
            val seconds=((deadline-info.time).coerceAtLeast(0L)+999L)/1000L
            "$seconds s · "+date(deadline)
        } } ?: missing)
    response?.windowSeconds?.let { window ->
        QuotaHeaderRow("X-RateLimit-Window",s.tr("Zeitfenster","Time window"),"$window s")
    }
    data?.blockedUntil?.takeIf{it>0L}?.let { until ->
        Text(s.tr("Lokale Abrufpause bis: ","Local request pause until: ")+
            (if(until>253402300799999L)s.tr("Zeitpunkt außerhalb des Anzeigebereichs","Time outside display range") else date(until)),
            style=MaterialTheme.typography.bodySmall)
    }
    Text(s.tr("Die Serverwerte stammen aus der letzten Antwort und können fehlen. Sie sind keine verlässliche Anzeige des Gesamtkontingents aller DailCo-Installationen. Die Anzeige löst keine zusätzliche Anfrage aus.",
        "Server values come from the last response and may be absent. They do not reliably represent the combined allowance of all DailCo installations. Displaying them makes no extra request."),
        style=MaterialTheme.typography.bodySmall)
    ProjectLink(s.tr("Projektdokumentation","Project documentation"),projectDocumentation(s.language),s.language)
}

@Composable
private fun QuotaHeaderRow(header:String,label:String,value:String){
    Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(2.dp)){
        Text(header,style=MaterialTheme.typography.bodySmall,fontWeight=FontWeight.SemiBold)
        Text(label,style=MaterialTheme.typography.bodySmall)
        Text(value,style=MaterialTheme.typography.bodyMedium,fontWeight=FontWeight.SemiBold)
    }
}
