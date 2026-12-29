package de.dailco.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
internal fun AppLicenseInfo(s:Settings) {
    val context=LocalContext.current
    var showLicense by remember { mutableStateOf(false) }
    Text(s.tr("Lizenz","Licence"),fontWeight=FontWeight.SemiBold)
    Text("GNU General Public License v3 (GPL-3.0-only)")
    Text(s.tr(
        "Der eigene Projektquellcode, die eigenen Ressourcen und die Projektdokumentation stehen unter der GPL v3. Drittanbieterkomponenten und externe Daten behalten ihre jeweiligen Lizenzen. Die Software wird ohne Gewährleistung nach Maßgabe der Lizenz bereitgestellt.",
        "The original project code, resources and project documentation are licensed under GPL v3. Third-party components and external data retain their respective licences. The software is provided without warranty as set out in the licence."
    ),style=MaterialTheme.typography.bodySmall)
    TextButton(onClick={showLicense=true}) { Text(s.tr("Vollständiger Lizenztext (offline)","Full licence text (offline)")) }
    ProjectLink(s.tr("Lizenz auf GitHub","Licence on GitHub"),"$PROJECT_URL/blob/main/LICENSE",s.language)
    ProjectLink(s.tr("Drittanbieterkomponenten und Lizenzen","Third-party components and licences"),"$PROJECT_URL/blob/main/THIRD_PARTY_NOTICES.md",s.language)
    if(showLicense) {
        val licence=remember(context) {
            runCatching { context.assets.open("licenses/DailCo-GPL-3.0.txt").bufferedReader(Charsets.UTF_8).use { it.readText() } }.getOrNull()
        }
        AlertDialog(
            onDismissRequest={showLicense=false},
            title={Text("GNU GPL v3")},
            text={
                Column(Modifier.fillMaxWidth().heightIn(max=450.dp).verticalScroll(rememberScrollState())) {
                    Text(licence ?: s.tr("Lizenztext konnte nicht geladen werden. Der vollständige Text liegt im Repository in LICENSE.","Licence text could not be loaded. The full text is in LICENSE in the repository."),style=MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton={TextButton(onClick={showLicense=false}) { Text(s.tr("Schließen","Close")) }}
        )
    }
}
