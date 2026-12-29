package de.dailco.app

import android.content.Intent
import android.net.Uri
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext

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
