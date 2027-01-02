package de.dailco.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
internal fun Welcome(s: Settings, onDecline: (() -> Unit)? = null, close: () -> Unit) {
    val first = onDecline != null
    AlertDialog(
        containerColor = MaterialTheme.colorScheme.surface,
        textContentColor = MaterialTheme.colorScheme.onSurface,
        onDismissRequest = { if (first) onDecline?.invoke() else close() },
        title = { Text(if(first) s.tr("Willkommen bei DailCo", "Welcome to DailCo")
            else s.tr("Datenschutz und Hinweise","Privacy and notices")) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement=Arrangement.spacedBy(10.dp)) {
                Text(s.tr("Deine Daten","Your data"), style=MaterialTheme.typography.titleSmall)
                Text(s.tr("DailCo verarbeitet Listen, Notizen und Gerätekalender auf deinem Gerät. Es gibt keinen DailCo-Server, an den deine Daten gesendet werden, und keine integrierten Werbe- oder Analysedienste.",
                    "DailCo processes lists, notes and device calendars on your device. There is no DailCo server receiving your data and no built-in advertising or analytics."))
                Text(s.tr("Online-Funktionen","Online features"), style=MaterialTheme.typography.titleSmall)
                Text(s.tr("Aktive Module können schon beim Start externe Dienste kontaktieren. Diese sehen deine IP-Adresse. Open-Meteo erhält Suchorte oder Koordinaten, Kraken das Handelspaar. Nachrichten- und Kalenderdienste erhalten die abgerufenen Adressen. Dein Mailserver erhält deine Anmeldung über TLS.",
                    "Enabled modules may contact external services on launch. They see your IP address. Open-Meteo receives place searches or coordinates, Kraken the trading pair. News and calendar services receive requested URLs. Your mail server receives login details over TLS."))
                Text(s.tr("Externe Angaben können veraltet, unvollständig oder fehlerhaft sein. Prüfe wichtige Informationen bei der Quelle.",
                    "External data may be outdated, incomplete or inaccurate. Check important information with the source."))
                Text(s.tr("DailCo ist freie Software unter der GPL-3.0. Diese Hinweise findest du unter Einstellungen → Über die App.",
                    "DailCo is free software licensed under GPL-3.0. Find these notices in Settings → About."))
                if (first) Text(s.tr("Mit „Einverstanden und weiter“ stimmst du der Nutzung der Online-Funktionen deiner aktivierten Module und den beschriebenen Datenübertragungen zu.",
                    "By choosing “Agree and continue”, you agree to use the online features of your enabled modules and to the data transfers described above."), style=MaterialTheme.typography.bodyMedium)
                ProjectLink(s.tr("Datenschutz auf GitHub","Privacy on GitHub"), "$PROJECT_URL/blob/main/PRIVACY.md",s.language)
            }
        },
        dismissButton = {
            if (onDecline != null) TextButton(onClick=onDecline) {
                Text(s.tr("App schließen","Close app"))
            }
        },
        confirmButton = {
            if (first) Button(onClick=close) {
                Text(s.tr("Einverstanden und weiter","Agree and continue"))
            } else TextButton(onClick=close) { Text(s.tr("Schließen","Close")) }
        }
    )
}
