package de.dailco.app

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext

internal const val PROJECT_EMAIL="dailco.project@mail.de"
internal const val PROJECT_URL="https://github.com/mirkoschubi32/DailCo"
internal fun projectDocumentation(language:String)="$PROJECT_URL/blob/main/"+if(language=="de")"README.de.md" else "README.md"

@Composable
internal fun ProjectLink(label:String,url:String,language:String) {
    val context=LocalContext.current
    var failed by remember(url){mutableStateOf(false)}
    TextButton(onClick={
        failed=runCatching{context.startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(url)))}.isFailure
    }){Text("$label ↗")}
    if(failed)Text(if(language=="de")"Kein Browser verfügbar: $url" else "No browser available: $url",style=MaterialTheme.typography.bodySmall)
}

@Composable
internal fun WeatherSource(language:String){
    val context=LocalContext.current
    var failed by remember{mutableStateOf(false)}
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
        Text(if(language=="de")"Wetterdaten von Open-Meteo" else "Weather data by Open-Meteo",
            modifier=Modifier.clickable{failed=runCatching{context.startActivity(Intent(Intent.ACTION_VIEW,Uri.parse("https://open-meteo.com/")))}.isFailure}.padding(vertical=4.dp),
            color=MaterialTheme.colorScheme.primary,style=MaterialTheme.typography.labelSmall)
        Text("CC BY 4.0",modifier=Modifier.clickable{failed=runCatching{context.startActivity(Intent(Intent.ACTION_VIEW,Uri.parse("https://creativecommons.org/licenses/by/4.0/")))}.isFailure}.padding(vertical=4.dp),
            color=MaterialTheme.colorScheme.primary,style=MaterialTheme.typography.labelSmall)
    }
    if(failed)Text(if(language=="de")"Kein Browser verfügbar." else "No browser available.",style=MaterialTheme.typography.labelSmall)
}


@Composable
internal fun KrakenSource(){
    Text("Market Data: Kraken",modifier=Modifier.padding(vertical=4.dp),
        color=MaterialTheme.colorScheme.onSurfaceVariant,style=MaterialTheme.typography.labelSmall)
}
