package de.dailco.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.UUID

private fun MailFailure.description(s:Settings):String = when(this) {
    MailFailure.LOGIN -> s.tr("Anmeldung fehlgeschlagen. Benutzername oder (App-)Passwort prüfen.","Sign-in failed. Check username or app password.")
    MailFailure.TLS -> s.tr("Sichere TLS-Verbindung fehlgeschlagen. Servername und Zertifikat prüfen.","Secure TLS connection failed. Check hostname and certificate.")
    MailFailure.NETWORK -> s.tr("Posteingang nicht erreichbar. Server, Port und Internetverbindung prüfen.","Inbox unavailable. Check server, port and network.")
    MailFailure.MESSAGE -> s.tr("Diese Nachricht ist nicht mehr verfügbar. Bitte aktualisieren.","This message is no longer available. Please refresh.")
}

private fun date(time:Long?,s:Settings):String = time?.let {
    DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm",s.locale()).withZone(ZoneId.systemDefault()).format(Instant.ofEpochMilli(it))
}.orEmpty()

@Composable
internal fun MailDashboard(
    s:Settings,accounts:List<MailAccount>,storeFailed:Boolean,results:List<InboxResult>,running:Boolean,
    onSettings:()->Unit,onOpen:(MailAccount,MailHeader)->Unit,toggleBusy:Boolean,mutationError:String?,onToggle:(MailAccount,MailHeader)->Unit
) {
    if(storeFailed) {
        Text(s.tr("E-Mail-Konten konnten nicht entschlüsselt werden. Aus Sicherheitsgründen werden keine Konten überschrieben.","Email accounts could not be decrypted. No accounts will be overwritten."),color=MaterialTheme.colorScheme.error)
        return
    }
    if(accounts.isEmpty()) {
        Text(s.tr("Noch kein E-Mail-Konto eingerichtet.","No email account set up."),color=MaterialTheme.colorScheme.onSurfaceVariant)
        TextButton(onClick=onSettings){Text(s.tr("E-Mail-Konto hinzufügen","Add email account"))}
        return
    }
    if(running)LinearProgressIndicator(Modifier.fillMaxWidth())
    mutationError?.let{Text(it,color=MaterialTheme.colorScheme.error,style=MaterialTheme.typography.bodySmall)}
    val listState=rememberLazyListState()
    var expandedAccounts by remember{mutableStateOf(emptySet<String>())}
    Box(Modifier.fillMaxWidth()){
        LazyColumn(state=listState,modifier=Modifier.fillMaxWidth().heightIn(max=s.mailListHeight.dp)
            .padding(end=9.dp).nestedScroll(ShoppingScrollBoundary)){
            accounts.forEachIndexed { index, account ->
                val result=results.firstOrNull{it.accountId==account.id}
                val inbox=result?.inbox
                val expanded=account.id in expandedAccounts
                item(key="mail-account:${account.id}"){
                    Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(4.dp)){
                        if(index>0)HorizontalDivider(Modifier.padding(vertical=4.dp))
                        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
                            Column(Modifier.weight(1f)){
                                Text(account.label,fontWeight=FontWeight.Bold)
                                Text(account.username,style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.onSurfaceVariant,maxLines=1,overflow=TextOverflow.Ellipsis)
                            }
                            inbox?.unread?.let{Text("$it "+s.tr("ungelesen","unread"),style=MaterialTheme.typography.labelMedium,color=MaterialTheme.colorScheme.primary)}
                        }
                        result?.failure?.let{Text(it.description(s),style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.error)}
                        if(inbox?.messages?.isEmpty()==true)Text(s.tr("Posteingang leer.","Inbox empty."))
                    }
                }
                if(inbox!=null){
                    val visible=if(expanded)inbox.messages else inbox.messages.take(3)
                    visible.forEachIndexed{i,h->
                        item(key="mail-message:${account.id}:${h.uidValidity}:${h.uid}:$i"){
                            Column(Modifier.fillMaxWidth()){
                                if(i>0)HorizontalDivider()
                                Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
                                Column(Modifier.weight(1f).clickable{onOpen(account,h)}.padding(vertical=6.dp),verticalArrangement=Arrangement.spacedBy(3.dp)){
                                    Text((if(h.unread)"● " else "")+h.sender.ifBlank{s.tr("Unbekannter Absender","Unknown sender")},
                                        style=MaterialTheme.typography.labelMedium,color=if(h.unread)MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines=1,overflow=TextOverflow.Ellipsis)
                                    Text(h.subject.ifBlank{s.tr("(Kein Betreff)","(No subject)")},fontWeight=if(h.unread)FontWeight.Bold else FontWeight.Normal,maxLines=2,overflow=TextOverflow.Ellipsis)
                                    Text(date(h.date,s),style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                val statusLabel=if(h.unread)s.tr("Ungelesen – als gelesen markieren","Unread – mark as read") else s.tr("Gelesen – als ungelesen markieren","Read – mark as unread")
                                IconButton(enabled=!toggleBusy&&result?.failure==null,onClick={onToggle(account,h)},modifier=Modifier.semantics{contentDescription=statusLabel}){
                                    MailStatusEnvelope(h.unread,!toggleBusy&&result?.failure==null)
                                }
                                }
                            }
                        }
                    }
                    item(key="mail-footer:${account.id}"){
                        Column(Modifier.fillMaxWidth()){
                            if(inbox.messages.size>3)TextButton(onClick={expandedAccounts=if(expanded)expandedAccounts-account.id else expandedAccounts+account.id}){
                                Text(if(expanded)s.tr("Weniger anzeigen","Show less") else s.tr("Alle ${inbox.messages.size} anzeigen","Show all ${inbox.messages.size}"))
                            }
                            Text(s.tr("Stand: ","Updated: ")+date(inbox.updated,s)+(if(result?.failure!=null)s.tr(" · nicht aktuell"," · stale") else ""),
                                style=MaterialTheme.typography.labelSmall,color=if(result?.failure!=null)MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
        TileScrollIndicator(listState)
    }
}

@Composable
private fun MailStatusEnvelope(unread:Boolean,enabled:Boolean){
    val color=(if(unread)MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant).let{if(enabled)it else it.copy(alpha=0.38f)}
    Canvas(Modifier.size(24.dp)){
        val w=size.width;val h=size.height;val stroke=1.6.dp.toPx()
        val left=w*0.1f;val right=w*0.9f
        val top=if(unread)h*0.23f else h*0.43f;val bottom=h*0.84f
        drawRect(color,topLeft=Offset(left,top),size=Size(right-left,bottom-top),style=Stroke(stroke))
        if(unread){
            drawLine(color,Offset(left,top),Offset(w/2,h*0.58f),stroke)
            drawLine(color,Offset(right,top),Offset(w/2,h*0.58f),stroke)
            drawCircle(color,radius=w*0.11f,center=Offset(w*0.85f,h*0.14f))
        }else{
            drawLine(color,Offset(left,top),Offset(w/2,h*0.1f),stroke)
            drawLine(color,Offset(right,top),Offset(w/2,h*0.1f),stroke)
        }
    }
}

@Composable
internal fun MailSettings(
    s:Settings,accounts:List<MailAccount>,storeFailed:Boolean,repo:MailRepository,onSave:(List<MailAccount>)->Boolean
) {
    var edit by remember { mutableStateOf<MailAccount?>(null) }
    var adding by remember { mutableStateOf(false) }
    var remove by remember { mutableStateOf<MailAccount?>(null) }
    if(storeFailed) {
        Text(s.tr("Kontenspeicher nicht lesbar. Keine Änderung möglich.","Account storage unreadable. Changes unavailable."),color=MaterialTheme.colorScheme.error)
        return
    }
    accounts.forEach { a ->
        key(a.id) {
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(a.label,fontWeight=FontWeight.SemiBold)
                    Text(a.username,style=MaterialTheme.typography.bodySmall)
                    Text("${a.host}:${a.port}",style=MaterialTheme.typography.labelSmall)
                }
                TextButton(onClick={edit=a}) { Text(s.tr("Bearbeiten","Edit")) }
                TextButton(onClick={remove=a}) { Text("×",color=MaterialTheme.colorScheme.error) }
            }
        }
    }
    Button(enabled=accounts.size<10,onClick={adding=true}) { Text("+ "+s.tr("Konto hinzufügen","Add account")) }
    if(adding||edit!=null) {
        val existing=edit
        AccountEditor(s,existing,repo,onDismiss={adding=false;edit=null},onSave={a ->
            val newList=if(existing==null) accounts+a else accounts.map{if(it.id==existing.id)a else it}
            if(onSave(newList)){adding=false;edit=null;true}else false
        })
    }
    remove?.let { a ->
        AlertDialog(onDismissRequest={remove=null},title={Text(s.tr("Konto entfernen?","Remove account?"))},
            text={Text(a.label+"\n"+s.tr("Das Konto wird nur aus DailCo entfernt. Die E-Mails auf dem Server bleiben unverändert.","Only removes this account from DailCo. Messages on the server remain unchanged."))},
            confirmButton={TextButton(onClick={if(onSave(accounts.filterNot{it.id==a.id}))remove=null}){Text(s.tr("Entfernen","Remove"))}},
            dismissButton={TextButton(onClick={remove=null}){Text(s.tr("Abbrechen","Cancel"))}})
    }
}

@Composable
private fun AccountEditor(s:Settings,existing:MailAccount?,repo:MailRepository,onDismiss:()->Unit,onSave:(MailAccount)->Boolean) {
    val id=remember{existing?.id ?: UUID.randomUUID().toString()}
    var label by remember { mutableStateOf(existing?.label.orEmpty()) }
    var host by remember { mutableStateOf(existing?.host.orEmpty()) }
    var port by remember { mutableStateOf(existing?.port?.toString() ?: "993") }
    var username by remember { mutableStateOf(existing?.username.orEmpty()) }
    // Never use rememberSaveable for this field; do not show an existing secret.
    var password by remember { mutableStateOf("") }
    var testing by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<String?>(null) }
    var testFailed by remember { mutableStateOf(false) }
    val scope=rememberCoroutineScope()
    val canKeepPassword=existing!=null && host.trim().equals(existing.host,true) &&
        port.toIntOrNull()==existing.port && username.trim()==existing.username
    fun account()=MailAccount(id,label.trim().ifBlank{username.trim().take(80)},host.trim(),port.toIntOrNull() ?: 0,username.trim(),
        password.ifEmpty{if(canKeepPassword)existing?.password.orEmpty() else ""})
    val valid=account().valid()
    AlertDialog(
        onDismissRequest={if(!testing)onDismiss()},
        title={Text(if(existing==null)s.tr("IMAP-Konto hinzufügen","Add IMAP account") else s.tr("IMAP-Konto bearbeiten","Edit IMAP account"))},
        text={Column(Modifier.fillMaxWidth().heightIn(max=450.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)){
            OutlinedTextField(label,{label=it.take(80);result=null},enabled=!testing,label={Text(s.tr("Kontoname (optional)","Account name (optional)"))},singleLine=true,modifier=Modifier.fillMaxWidth())
            OutlinedTextField(host,{host=it.take(253);result=null},enabled=!testing,label={Text(s.tr("IMAP-Server (Hostname)","IMAP server (hostname)"))},placeholder={Text("imap.example.org")},singleLine=true,modifier=Modifier.fillMaxWidth(),keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Uri))
            OutlinedTextField(port,{port=it.filter(Char::isDigit).take(5);result=null},enabled=!testing,label={Text(s.tr("TLS-Port","TLS port"))},singleLine=true,modifier=Modifier.fillMaxWidth(),keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number))
            OutlinedTextField(username,{username=it.take(254);result=null},enabled=!testing,label={Text(s.tr("Benutzername / E-Mail-Adresse","Username / email address"))},singleLine=true,modifier=Modifier.fillMaxWidth())
            OutlinedTextField(password,{password=it.take(1024);result=null},enabled=!testing,label={Text(s.tr("Passwort / App-Passwort","Password / app password"))},singleLine=true,modifier=Modifier.fillMaxWidth(),visualTransformation=PasswordVisualTransformation(),keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Password))
            if(existing!=null)Text(if(canKeepPassword)s.tr("Leer lassen, um das bisherige Passwort zu behalten.","Leave blank to keep the existing password.") else s.tr("Bei geänderten Server- oder Anmeldedaten das Passwort bitte erneut eingeben.","Re-enter the password when server or login details change."),style=MaterialTheme.typography.bodySmall)
            OutlinedButton(enabled=valid&&!testing,onClick={
                val candidate=account()
                testing=true;result=null
                scope.launch {
                    try {
                        val check=withContext(Dispatchers.IO){repo.inbox(candidate)}
                        testFailed=check.failure!=null
                        result=check.failure?.description(s) ?: s.tr("Verbindung erfolgreich.","Connection successful.")
                    } catch(e:CancellationException){throw e}
                    catch(_:Exception){testFailed=true;result=MailFailure.NETWORK.description(s)}
                    finally{testing=false}
                }
            }){Text(s.tr("Verbindung testen","Test connection"))}
            if(testing)LinearProgressIndicator(Modifier.fillMaxWidth())
            result?.let{Text(it,style=MaterialTheme.typography.bodySmall,color=if(testFailed)MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)}
            if(!valid)Text(s.tr("Server, gültigen Port, Benutzername und Passwort eingeben.","Enter server, valid port, username and password."),style=MaterialTheme.typography.bodySmall)
        }},
        confirmButton={TextButton(enabled=valid&&!testing,onClick={if(onSave(account()))password=""}){Text(s.tr("Konto speichern","Save account"))}},
        dismissButton={TextButton(enabled=!testing,onClick=onDismiss){Text(s.tr("Abbrechen","Cancel"))}})
}

@Composable
internal fun MailReader(s:Settings,account:MailAccount,header:MailHeader,repo:MailRepository,onDismiss:()->Unit) {
    var body by remember(account.id,header.uid,header.uidValidity){mutableStateOf<MailText?>(null)}
    var failure by remember(account.id,header.uid,header.uidValidity){mutableStateOf<MailFailure?>(null)}
    LaunchedEffect(account.id,header.uid,header.uidValidity) {
        try{body=withContext(Dispatchers.IO){repo.message(account,header)}}
        catch(e:CancellationException){throw e}
        catch(e:Exception){failure=mailFailure(e)}
    }
    AlertDialog(onDismissRequest=onDismiss,title={Text(header.subject.ifBlank{s.tr("(Kein Betreff)","(No subject)")},maxLines=3,overflow=TextOverflow.Ellipsis)},
        text={Column(Modifier.fillMaxWidth().heightIn(max=460.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(10.dp)){
            Text(account.label,style=MaterialTheme.typography.labelMedium,color=MaterialTheme.colorScheme.primary)
            Text(header.sender,fontWeight=FontWeight.SemiBold)
            Text(date(header.date,s),style=MaterialTheme.typography.labelSmall)
            HorizontalDivider()
            failure?.let{Text(it.description(s),color=MaterialTheme.colorScheme.error)}
            if(body==null&&failure==null)LinearProgressIndicator(Modifier.fillMaxWidth())
            body?.let{message->
                if(message.unavailable)Text(s.tr("Keine unterstützte Textvorschau verfügbar oder Nachricht größer als 2 MB. Bitte in deiner Mail-App öffnen.","No supported text preview or message exceeds 2 MB. Please open it in your mail app."))
                else {
                    SelectionContainer { Text(message.text.ifBlank{s.tr("(Kein Text)","(No text)")}) }
                    if(message.truncated)Text(s.tr("Vorschau gekürzt.","Preview truncated."),style=MaterialTheme.typography.labelSmall)
                }
            }
            InfoButton(s.tr("E-Mail-Vorschau","Email preview"),s.tr("Nur Textvorschau, keine externen Bilder oder Anhänge. Der Gelesen-Status wird nicht geändert.","Text preview only; no external images or attachments. Read status stays unchanged."))
        }},
        confirmButton={TextButton(onClick=onDismiss){Text(s.tr("Schließen","Close"))}})
}
