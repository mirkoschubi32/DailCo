package de.dailco.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.util.UUID
import java.util.Locale

internal data class TileExpansion(val expanded:Boolean,val onChange:(Boolean)->Unit,val summary:String?=null,val language:String="de",val weatherSource:Boolean=false)
internal val LocalTileExpansion=staticCompositionLocalOf<TileExpansion?>{null}

internal fun colorToHex(c:Color):String {
    fun channel(v:Float)=(v.coerceIn(0f,1f)*255+0.5f).toInt()
    return String.format(Locale.ROOT,"#%02X%02X%02X",channel(c.red),channel(c.green),channel(c.blue))
}
internal fun readableText(background:String,preferred:String):String =
    if(contrastRatio(background,preferred)>=4.5)preferred
    else if(contrastRatio(background,"#FFFFFF")>=contrastRatio(background,"#000000"))"#FFFFFF" else "#000000"

@Composable
internal fun DashboardTile(s:Settings,module:Module,onSave:(Settings)->Boolean,summary:String?=null,content:@Composable ()->Unit){
    val base=MaterialTheme.colorScheme
    val custom=s.moduleColors[module]
    val colorScheme=if(custom==null)base else remember(base,custom){
        val bg=colorToHex(base.background)
        val text=readableText(bg,colorToHex(base.onBackground))
        customColorScheme(CustomPalette(bg,custom,text,readableText(custom,colorToHex(base.onSurface))))
    }
    val expansion=TileExpansion(module !in s.collapsedModules,{expanded->
        onSave(s.copy(collapsedModules=if(expanded)s.collapsedModules-module else s.collapsedModules+module))
    },summary,s.language,summary!=null&&module in setOf(Module.WEATHER,Module.COMMUTE))
    MaterialTheme(colorScheme=colorScheme){
        CompositionLocalProvider(LocalTileExpansion provides expansion){content()}
    }
}

@Composable
internal fun ListSearchField(s:Settings,value:String,onChange:(String)->Unit){
    OutlinedTextField(value,{onChange(it.take(250))},modifier=Modifier.fillMaxWidth(),singleLine=true,
        label={Text(s.tr("Suchen","Search"))},leadingIcon={Text("⌕",fontSize=24.sp)},
        trailingIcon={if(value.isNotEmpty())IconButton(onClick={onChange("")},modifier=Modifier.semantics{
            contentDescription=s.tr("Suche löschen","Clear search")
        }){Text("×",fontSize=22.sp)}})
}

@Composable
internal fun NotesDashboard(s:Settings,onChange:(Settings)->Boolean){
    var query by rememberSaveable{mutableStateOf("")}
    var edit by remember{mutableStateOf<Note?>(null)}
    var delete by remember{mutableStateOf<Note?>(null)}
    val filtered=remember(s.notes,query){s.notes.filter{noteMatches(it.text,query)}}
    val state=rememberLazyListState()
    Panel(s.tr("Notizen","Notes"),info=s.tr("Bis zu 200 separate Kurznotizen, je 2500 Zeichen. Die Notizen werden lokal gespeichert und in der vollständigen Sicherung aufgenommen.","Up to 200 separate notes of 2500 characters each. Notes are stored locally and included in the full backup.")){
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.End){
            TextButton(enabled=s.notes.size<MAX_NOTES,onClick={edit=Note(UUID.randomUUID().toString(),"")}){Text(s.tr("+ Notiz","+ Note"))}
        }
        ListSearchField(s,query){query=it;state.requestScrollToItem(0)}
        if(filtered.isEmpty()){
            Text(if(query.isBlank())s.tr("Noch keine Notizen.","No notes yet.") else s.tr("Keine Treffer.","No matches."))
            if(query.isNotBlank())TextButton(enabled=s.notes.size<MAX_NOTES,onClick={edit=Note(UUID.randomUUID().toString(),query.trim().take(MAX_NOTE_LENGTH))}){Text(s.tr("+ Gesuchte Notiz anlegen","+ Add searched note"))}
        }
        else LazyColumn(Modifier.fillMaxWidth().heightIn(max=400.dp).nestedScroll(ShoppingScrollBoundary),state=state,
            verticalArrangement=Arrangement.spacedBy(4.dp)){
            items(filtered,key={it.id}){note->
                Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.Top){
                    Text(note.text,Modifier.weight(1f).padding(vertical=10.dp),maxLines=12,overflow=TextOverflow.Ellipsis)
                    IconButton(onClick={edit=note},modifier=Modifier.semantics{contentDescription=s.tr("Notiz bearbeiten","Edit note")}){Text("✎",fontSize=22.sp)}
                    IconButton(onClick={delete=note},modifier=Modifier.semantics{contentDescription=s.tr("Notiz löschen","Delete note")}){Text("×",color=MaterialTheme.colorScheme.error,fontSize=22.sp)}
                }
                HorizontalDivider()
            }
        }
        if(s.notes.size>=MAX_NOTES)Text(s.tr("Notizlimit erreicht.","Note limit reached."),style=MaterialTheme.typography.labelSmall)
    }
    edit?.let{original->
        var body by remember(original.id){mutableStateOf(original.text)}
        val exists=s.notes.any{it.id==original.id}
        AlertDialog(onDismissRequest={edit=null},title={Text(if(exists)s.tr("Notiz bearbeiten","Edit note") else s.tr("Neue Notiz","New note"))},
            text={
                val focus=remember{FocusRequester()}
                val keyboard=LocalSoftwareKeyboardController.current
                OutlinedTextField(body,{body=it.take(MAX_NOTE_LENGTH)},label={Text(s.tr("Notiz","Note"))},modifier=Modifier.fillMaxWidth().focusRequester(focus),
                    minLines=5,maxLines=12,supportingText={Text("${body.length}/$MAX_NOTE_LENGTH")})
                LaunchedEffect(original.id){delay(150);focus.requestFocus();keyboard?.show()}
            },
            confirmButton={TextButton(enabled=body.isNotBlank(),onClick={
                val updated=original.copy(text=body.trim())
                val list=if(exists)s.notes.map{if(it.id==original.id)updated else it} else s.notes+updated
                if(list.size<=MAX_NOTES&&onChange(s.copy(notes=list))){edit=null;if(!exists)query=""}
            }){Text(s.tr("Speichern","Save"))}},
            dismissButton={TextButton(onClick={edit=null}){Text(s.tr("Abbrechen","Cancel"))}})
    }
    delete?.let{note->
        AlertDialog(onDismissRequest={delete=null},title={Text(s.tr("Notiz löschen?","Delete note?"))},
            text={Text(note.text.take(180))},confirmButton={TextButton(onClick={if(onChange(s.copy(notes=s.notes.filterNot{it.id==note.id})))delete=null}){Text(s.tr("Löschen","Delete"))}},
            dismissButton={TextButton(onClick={delete=null}){Text(s.tr("Abbrechen","Cancel"))}})
    }
}
