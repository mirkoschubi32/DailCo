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
            Text(s.tr("Der Zwischenspeicher ermöglicht die Anzeige bereits abgerufener Online-Daten, auch ohne Internet. Löschen ist vor allem bei fehlerhaften oder veralteten Offline-Daten sinnvoll. Nicht mehr benötigte Einträge werden entfernt. Aktive Quellen werden beim Verlassen der Einstellungen neu geladen und belegen wieder Speicherplatz. Ein regelmäßiges Löschen ist nicht erforderlich. Einstellungen, Aufgaben, Notizen, Einkaufslisten, Konten, Adressen, Systemkalender und Abrufzähler bleiben erhalten.",
                "The cache lets you view previously retrieved online data even without a connection. Clearing is useful mainly for outdated or faulty offline data. Unused entries are removed. Active sources reload after leaving settings and occupy storage again. Regular clearing is not necessary. Settings, tasks, notes, shopping lists, accounts, URLs, system calendars and usage counters remain."))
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
    Text(s.tr("Open-Meteo · Abrufstatistik","Open-Meteo · Usage"),fontWeight=FontWeight.SemiBold)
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
    ProjectLink(s.tr("Projektdokumentation","Project documentation"),projectDocumentation(s.language),s.language)
}
