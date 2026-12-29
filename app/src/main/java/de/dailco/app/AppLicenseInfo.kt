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
    var showThirdParty by remember { mutableStateOf(false) }
    var selectedThirdParty by remember { mutableStateOf<Pair<String,String>?>(null) }
    val thirdPartyFiles=listOf(
        s.tr("Komponenten und Versionen","Components and versions") to "Third-Party-Index.txt",
        "Apache License 2.0" to "Apache-2.0.txt",
        "Jakarta Mail – LICENSE" to "Jakarta-Mail-LICENSE.md",
        "Jakarta Mail – NOTICE" to "Jakarta-Mail-NOTICE.md",
        "Android Activation – EDL 1.0 / BSD-3-Clause" to "Android-Activation-EDL-1.0.txt",
        s.tr("Urheberrechtshinweise Mail / Activation","Mail / Activation copyright notices") to "Mail-Activation-Copyright.txt",
        "Eclipse Foundation Specification License" to "Eclipse-Specification-License.txt"
    )
    Text(s.tr("Lizenz","Licence"),fontWeight=FontWeight.SemiBold)
    Text("GNU General Public License v3 (GPL-3.0-only)")
    Text(s.tr(
        "Der eigene Projektquellcode, die eigenen Ressourcen und die Projektdokumentation stehen unter der GPL v3. Drittanbieterkomponenten und externe Daten behalten ihre jeweiligen Lizenzen. Die Software wird ohne Gewährleistung nach Maßgabe der Lizenz bereitgestellt.",
        "The original project code, resources and project documentation are licensed under GPL v3. Third-party components and external data retain their respective licences. The software is provided without warranty as set out in the licence."
    ),style=MaterialTheme.typography.bodySmall)
    TextButton(onClick={showLicense=true}) { Text(s.tr("Vollständiger Lizenztext (offline)","Full licence text (offline)")) }
    TextButton(onClick={showThirdParty=true}) { Text(s.tr("Drittanbieter-Lizenzen (offline)","Third-party licences (offline)")) }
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
    if(showThirdParty) {
        val selected=selectedThirdParty
        val licence=remember(context,selected) {
            selected?.let { (_,file) ->
                runCatching { context.assets.open("licenses/$file").bufferedReader(Charsets.UTF_8).use { it.readText() } }.getOrNull()
            }
        }
        AlertDialog(
            onDismissRequest={showThirdParty=false; selectedThirdParty=null},
            title={Text(selected?.first ?: s.tr("Drittanbieter-Lizenzen","Third-party licences"))},
            text={
                key(selected) {
                    Column(Modifier.fillMaxWidth().heightIn(max=450.dp).verticalScroll(rememberScrollState())) {
                        if(selected==null) {
                            thirdPartyFiles.forEach { item ->
                                TextButton(onClick={selectedThirdParty=item}) { Text(item.first) }
                            }
                        } else {
                            Text(licence ?: s.tr("Lizenztext konnte nicht geladen werden.","Licence text could not be loaded."),style=MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            },
            confirmButton={
                TextButton(onClick={
                    if(selected!=null) selectedThirdParty=null else showThirdParty=false
                }) { Text(if(selected!=null) s.tr("Zurück","Back") else s.tr("Schließen","Close")) }
            }
        )
    }
}
