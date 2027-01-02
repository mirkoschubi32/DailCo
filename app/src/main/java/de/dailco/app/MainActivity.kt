package de.dailco.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.CalendarContract
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.luminance
import androidx.core.view.WindowCompat
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import kotlin.coroutines.coroutineContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import kotlinx.coroutines.withContext
import java.time.*
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.text.NumberFormat
import kotlin.math.roundToInt
import java.io.ByteArrayOutputStream

internal fun Settings.tr(de: String,en: String) = if(language=="de") de else en
internal fun Settings.locale() = if(language=="de") Locale.GERMANY else Locale.UK
private fun Settings.moduleName(m: Module) = tr(m.de,m.en)
private val teal=Color(0xFF176B61)
private val lightColors=lightColorScheme(primary=teal,onPrimary=Color.White,primaryContainer=Color(0xFFC9E9DF),onPrimaryContainer=Color(0xFF103A34),background=Color(0xFFF4F7F5),surface=Color(0xFFFFFFFF),surfaceVariant=Color(0xFFE7EEEA),onSurfaceVariant=Color(0xFF40554D))
private val darkColors=darkColorScheme(primary=Color(0xFF8DD9C5),onPrimary=Color(0xFF00382D),primaryContainer=Color(0xFF19574A),onPrimaryContainer=Color(0xFFD4F7EB),background=Color(0xFF101B19),surface=Color(0xFF192825),surfaceVariant=Color(0xFF293C37),onSurfaceVariant=Color(0xFFB8CEC6))
private enum class SettingsSection(val de:String,val en:String) {
    GENERAL("Allgemein","General"),
    APPEARANCE("Darstellung","Appearance"),
    REFRESH("Aktualisierung","Refresh"),
    DASHBOARD("Dashboard","Dashboard"),
    WEATHER("Wetter & Pendeln","Weather & commute"),
    CALENDAR("Kalender","Calendars"),
    LISTS("Listen","Lists"),
    BITCOIN("Bitcoin","Bitcoin"),
    NEWS("Nachrichten","News"),
    MAIL("E-Mail","Email"),
    BACKUP("Datensicherung","Backup"),
    ABOUT("Über die App","About")
}
private data class Load<T>(val data: T?=null,val running:Boolean=false,val error:String?=null)

class MainActivity: ComponentActivity() {
    private var resumeCount by mutableIntStateOf(0)
    private var foreground by mutableStateOf(false)
    override fun onStart() { super.onStart(); foreground=true }
    override fun onStop() { foreground=false; super.onStop() }
    override fun onResume() { super.onResume(); resumeCount++ }
    override fun onCreate(savedInstanceState:Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val store=SettingsStore(this)
        val mailStore=MailAccountStore(this)
        val mailRepo=MailRepository()
        val startup=runCatching {
            val initial=store.read()
            val repo=DataRepository(this)
            repo.configureSources(initial)
            initial to repo
        }
        setContent {
            val ready=startup.getOrNull()
            if (ready != null) {
                val prefs = remember { getSharedPreferences("onboarding", MODE_PRIVATE) }
                val approvalKey = "onlineFeaturesAcceptedV1"
                var accepted by remember { mutableStateOf(prefs.getBoolean(approvalKey, false)) }
                if (accepted) DailCo(store,ready.second,mailStore,mailRepo,resumeCount,foreground,ready.first)
                else {
                    val initial = ready.first
                    val dark = when(initial.theme) { "dark" -> true; "light" -> false; else -> isSystemInDarkTheme() }
                    MaterialTheme(colorScheme=if(dark) darkColors else lightColors) {
                        Welcome(initial, onDecline = { finish() }) {
                            prefs.edit().putBoolean(approvalKey, true).apply()
                            accepted = true
                        }
                    }
                }
            }
            else MaterialTheme(colorScheme=if(isSystemInDarkTheme())darkColors else lightColors){
                Surface(Modifier.fillMaxSize()){
                    Column(Modifier.systemBarsPadding().padding(24.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
                        Text("DailCo",style=MaterialTheme.typography.headlineMedium)
                        Text("Der geschützte Speicher konnte nicht geöffnet werden. Die App setzt die Einstellungen bei diesem Fehler nicht auf Standardwerte zurück. Bitte nicht deinstallieren oder App-Daten löschen. / Protected storage could not be opened. The app does not reset settings to defaults on this error. Do not uninstall or clear app data.")
                        Button(onClick={recreate()}){Text("Erneut versuchen / Retry")}
                    }
                }
            }
        }
    }
}

@Composable
private fun DailCo(store:SettingsStore,repo:DataRepository,mailStore:MailAccountStore,mailRepo:MailRepository,resumeCount:Int,foreground:Boolean,initialSettings:Settings) {
    val context=LocalContext.current
    var settings by remember { mutableStateOf(initialSettings) }
    var editing by remember { mutableStateOf(false) }
    var cachePaused by remember { mutableStateOf(false) }
    var cacheBusy by remember { mutableStateOf(false) }
    var plainExport by remember { mutableStateOf<Pair<BackupKind,BackupFormat>?>(null) }
    LaunchedEffect(editing,cachePaused){
        if(!editing&&cachePaused){repo.resumeCache();cachePaused=false}
    }
    var section by remember { mutableStateOf<SettingsSection?>(null) }
    var draft by remember { mutableStateOf(settings) }
    var notice by remember { mutableStateOf<String?>(null) }
    var pendingImport by remember { mutableStateOf<Settings?>(null) }
    var exportPasswordDialog by remember{mutableStateOf(false)}
    var encryptedInput by remember{mutableStateOf<String?>(null)}
    var encryptedOutput by remember{mutableStateOf<String?>(null)}
    var fullImport by remember{mutableStateOf<FullBackup?>(null)}
    var cryptoBusy by remember{mutableStateOf(false)}
    var pendingListImport by remember { mutableStateOf<ListImport?>(null) }
    var backupKindName by rememberSaveable { mutableStateOf(BackupKind.ALL.name) }
    var backupFormatName by rememberSaveable { mutableStateOf(BackupFormat.JSON.name) }
    var todoQuery by rememberSaveable{mutableStateOf("")}
    var todoDialog by remember { mutableStateOf<Todo?>(null) }
    val snackbar=remember { SnackbarHostState() }
    var refresh by remember { mutableIntStateOf(0) }
    var weatherManualRefresh by remember { mutableIntStateOf(0) }
    var handledWeatherRefresh by remember { mutableIntStateOf(0) }
    var handledWeather2Refresh by remember { mutableIntStateOf(0) }
    var calendarPermission by remember { mutableStateOf(context.checkSelfPermission(Manifest.permission.READ_CALENDAR)==PackageManager.PERMISSION_GRANTED) }
    val scope=rememberCoroutineScope()
    val initialAccounts=remember { runCatching { mailStore.read() } }
    var accounts by remember { mutableStateOf(initialAccounts.getOrDefault(emptyList())) }
    val mailStoreFailed=initialAccounts.isFailure
    var selectedArticle by remember { mutableStateOf<Article?>(null) }
    var selectedMail by remember { mutableStateOf<Pair<MailAccount,MailHeader>?>(null) }
    var now by remember { mutableStateOf(ZonedDateTime.now()) }
    LaunchedEffect(foreground,resumeCount) {
        if(!foreground) return@LaunchedEffect
        while(true) {
            now=ZonedDateTime.now()
            delay(60_000L-Math.floorMod(System.currentTimeMillis(),60_000L))
        }
    }
    fun saveAccounts(newAccounts:List<MailAccount>): Boolean {
        return try {
            check(!mailStoreFailed)
            mailStore.write(newAccounts)
            accounts=newAccounts
            true
        } catch (_:Exception) {
            notice=settings.tr("E-Mail-Konten konnten nicht sicher gespeichert werden.","Could not securely save email accounts.")
            false
        }
    }
    LaunchedEffect(resumeCount) {
        calendarPermission=context.checkSelfPermission(Manifest.permission.READ_CALENDAR)==PackageManager.PERMISSION_GRANTED
    }
    val requestCalendar=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { calendarPermission=it; refresh++ }
    fun save(s:Settings):Boolean {
        try {
            store.write(s)
        } catch (_:Exception) {
            notice=settings.tr("Einstellungen konnten nicht sicher gespeichert werden.","Could not securely save settings.")
            return false
        }
        settings=s
        try { repo.configureSources(s) }
        catch(_:Exception){notice=s.tr("Einstellungen gespeichert. Zwischenspeicher konnte nicht vollständig bereinigt werden.","Settings saved. Cache cleanup was incomplete.")}
        return true
    }
    fun deleteTodo(todo:Todo):Boolean {
        val index=settings.todos.indexOfFirst{it.id==todo.id}
        if(index<0)return false
        if(!save(settings.copy(todos=settings.todos.filterNot{it.id==todo.id})))return false
        scope.launch{
            val result=snackbar.showSnackbar(settings.tr("Aufgabe gelöscht","Task deleted"),settings.tr("Rückgängig","Undo"),withDismissAction=true,duration=SnackbarDuration.Long)
            if(result==SnackbarResult.ActionPerformed&&settings.todos.none{it.id==todo.id}&&settings.todos.size<200){
                val items=settings.todos.toMutableList().apply{add(index.coerceAtMost(size),todo)}
                save(settings.copy(todos=items))
            }
        }
        return true
    }
    fun writePayload(uri:Uri?,snapshot:String?) {
        if(uri==null||snapshot==null)return
        scope.launch {
            try {
                withContext(Dispatchers.IO){
                    val out=context.contentResolver.openOutputStream(uri,"wt") ?: error("Datei nicht geöffnet")
                    out.use{it.write(snapshot.toByteArray(Charsets.UTF_8))}
                }
                notice=settings.tr("Sicherung gespeichert.","Backup saved.")
            }catch(e:CancellationException){throw e}
            catch(_:Exception){notice=settings.tr("Export fehlgeschlagen.","Export failed.")}
        }
    }
    fun writeBackup(uri:Uri?,format:BackupFormat) {
        if(uri!=null){
            val kind=BackupKind.valueOf(backupKindName)
            val snapshot=if(format==BackupFormat.CSV)exportCsv(settings,kind) else exportList(settings,kind)
            writePayload(uri,snapshot)
        }
    }
    val exportEncrypted=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")){uri->
        val payload=encryptedOutput;encryptedOutput=null;writePayload(uri,payload)
    }
    val exportJson=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri -> writeBackup(uri,BackupFormat.JSON) }
    val exportCsvFile=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri -> writeBackup(uri,BackupFormat.CSV) }
    fun launchPlainExport(kind:BackupKind,format:BackupFormat){
        backupKindName=kind.name
        val name=when(kind){BackupKind.ALL->"DailCo_Backup";BackupKind.SHOPPING->"DailCo_Einkaufsliste";BackupKind.TODO->"DailCo_Todo";BackupKind.NEWS->"DailCo_Nachrichtenquellen"}
        val filename="${name}_${LocalDate.now()}.${format.extension}"
        if(format==BackupFormat.CSV)exportCsvFile.launch(filename) else exportJson.launch(filename)
    }
    val import=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if(uri!=null) scope.launch {
            val legacyTodos=settings.todos
            val legacyShopping=settings.shopping
            val legacyShoppingExpanded=settings.shoppingExpanded
            val legacyCategories=settings.shoppingCategories
            val legacyAlphabetical=settings.shoppingAlphabetical
            val kind=BackupKind.valueOf(backupKindName)
            val format=BackupFormat.valueOf(backupFormatName)
            val current=settings
            try {
                val data=withContext(Dispatchers.IO) {
                    val stream=context.contentResolver.openInputStream(uri) ?: error("Datei nicht geöffnet")
                    stream.use { input ->
                        val result=ByteArrayOutputStream(); val b=ByteArray(8192)
                        while(true) { val n=input.read(b); if(n<0) break; require(result.size()+n<=MAX_BACKUP_BYTES) { "Backup zu groß" }; result.write(b,0,n) }
                        if(format==BackupFormat.CSV){
                            try {
                                Charsets.UTF_8.newDecoder()
                                    .onMalformedInput(java.nio.charset.CodingErrorAction.REPORT)
                                    .onUnmappableCharacter(java.nio.charset.CodingErrorAction.REPORT)
                                    .decode(java.nio.ByteBuffer.wrap(result.toByteArray())).toString().trimStart('\uFEFF')
                            } catch(e:java.nio.charset.CharacterCodingException) {
                                throw IllegalArgumentException("CSV bitte als UTF-8 speichern / Save CSV as UTF-8",e)
                            }
                        } else result.toString("UTF-8").trimStart('\uFEFF')
                    }
                }
                if(format==BackupFormat.ENCRYPTED)encryptedInput=data
                else if(kind==BackupKind.ALL)pendingImport=withContext(Dispatchers.IO){
                    Settings.decode(data,legacyTodos,legacyShopping,legacyShoppingExpanded,legacyCategories,legacyAlphabetical,current.notes,current.calendarSubscriptions)
                } else pendingListImport=withContext(Dispatchers.IO){
                    if(format==BackupFormat.CSV)decodeCsv(data,kind,current) else decodeList(data,kind)
                }
            } catch(e:CancellationException){throw e}
            catch(_:Exception) { notice=settings.tr("Ungültige Sicherung. Bestehende Einstellungen bleiben erhalten.","Invalid backup. Existing settings remain unchanged.") }
        }
    }
    val appearance=if(editing)draft else settings
    val systemDark=isSystemInDarkTheme()
    val dark=when(appearance.theme) { "dark" -> true; "light" -> false; else -> systemDark }
    val colorScheme=if(appearance.theme=="custom" && appearance.palette.readable())customColorScheme(appearance.palette)
        else if(dark)darkColors else lightColors
    SideEffect {
        (context as? ComponentActivity)?.let{activity->
            val controller=WindowCompat.getInsetsController(activity.window,activity.window.decorView)
            val lightBackground=colorScheme.background.luminance()>0.179f
            controller.isAppearanceLightStatusBars=lightBackground
            controller.isAppearanceLightNavigationBars=lightBackground
        }
    }
    val s=settings
    val enabled: (Module)->Boolean = {m->s.modules.any{it.module==m && it.enabled}}
    var weather by remember(s.location) { mutableStateOf(Load<Cached<Weather>>()) }
    var weather2 by remember(s.secondLocation) { mutableStateOf(Load<Cached<Weather>>()) }
    var commuteOffset by remember(s.location) { mutableIntStateOf(0) }
    var btc by remember(s.currency,s.bitcoinPeriod) { mutableStateOf(Load<Cached<Bitcoin>>()) }
    var news by remember(s.feeds) { mutableStateOf(Load<Cached<News>>()) }
    var events by remember(s.selectedAndroidCalendars,s.calendarSubscriptions,calendarPermission) { mutableStateOf(Load<CalendarResult>()) }
    var weatherPage by rememberSaveable { mutableIntStateOf(0) }
    LaunchedEffect(s.location,s.secondLocation){
        if(s.secondLocation==null)weatherPage=0
        else if(s.location==null)weatherPage=1
    }
    val cacheOnline=foreground&&!cachePaused
    val weatherActive=enabled(Module.WEATHER)||enabled(Module.COMMUTE)
    val bitcoinActive=enabled(Module.BITCOIN)
    val newsActive=enabled(Module.NEWS)
    val calendarActive=enabled(Module.CALENDAR)
    val mailActive=enabled(Module.MAIL)
    var mail by remember(accounts) { mutableStateOf(Load<List<InboxResult>>()) }
    var mailMutation by remember{mutableStateOf(false)}
    var mailMutationError by remember{mutableStateOf<String?>(null)}
    LaunchedEffect(s.location,s.secondLocation,weatherActive,refresh,weatherManualRefresh,cacheOnline,s.intervals.weather) {
        var mode=if(weatherManualRefresh!=handledWeatherRefresh) WeatherRefreshMode.MANUAL else WeatherRefreshMode.ON_OPEN
        handledWeatherRefresh=weatherManualRefresh
        val interval=effectiveWeatherRefreshMinutes(s.intervals.weather)
        val loc=s.location
        if(!cacheOnline||!weatherActive||loc==null) return@LaunchedEffect
        do {
            weather=weather.copy(running=true,error=null)
            try { weather=Load(withContext(Dispatchers.IO){repo.weather(loc,mode,interval)}) }
            catch(e:CancellationException){throw e}
            catch(e:Exception){weather=weather.copy(running=false,error=e.localizedMessage ?: "Network error")}
            mode=WeatherRefreshMode.PERIODIC
        } while(waitForRefresh(interval))
    }
    val secondWeatherActive=enabled(Module.WEATHER)
    LaunchedEffect(s.secondLocation,s.location,secondWeatherActive,refresh,weatherManualRefresh,cacheOnline,s.intervals.weather) {
        var mode=if(weatherManualRefresh!=handledWeather2Refresh) WeatherRefreshMode.MANUAL else WeatherRefreshMode.ON_OPEN
        handledWeather2Refresh=weatherManualRefresh
        val interval=effectiveWeatherRefreshMinutes(s.intervals.weather)
        val loc=s.secondLocation
        if(!cacheOnline||!secondWeatherActive||loc==null)return@LaunchedEffect
        do {
            weather2=weather2.copy(running=true,error=null)
            try{weather2=Load(withContext(Dispatchers.IO){repo.weather(loc,mode,interval)})}
            catch(e:CancellationException){throw e}
            catch(e:Exception){weather2=weather2.copy(running=false,error=e.localizedMessage ?: "Network error")}
            mode=WeatherRefreshMode.PERIODIC
        } while(waitForRefresh(interval))
    }
    LaunchedEffect(s.currency,s.bitcoinPeriod,bitcoinActive,refresh,cacheOnline,s.intervals.bitcoin) {
        if(!cacheOnline||!bitcoinActive) return@LaunchedEffect
        do {
            btc=btc.copy(running=true,error=null)
            try {btc=Load(withContext(Dispatchers.IO){repo.bitcoin(s.currency,s.bitcoinPeriod)})}
            catch(e:CancellationException){throw e}
            catch(e:Exception){btc=btc.copy(running=false,error=e.localizedMessage ?: "Network error")}
        } while(waitForRefresh(s.intervals.bitcoin))
    }
    LaunchedEffect(s.feeds,newsActive,refresh,cacheOnline,s.intervals.news) {
        if(!cacheOnline||!newsActive||s.feeds.isEmpty())return@LaunchedEffect
        do {
            news=news.copy(running=true,error=null)
            try{news=Load(withContext(Dispatchers.IO){repo.news(s.feeds)})}
            catch(e:CancellationException){throw e}
            catch(e:Exception){news=news.copy(running=false,error=e.localizedMessage ?: "Network error")}
        } while(waitForRefresh(s.intervals.news))
    }
    LaunchedEffect(s.selectedAndroidCalendars,s.calendarSubscriptions,calendarPermission,calendarActive,refresh,resumeCount,cacheOnline,s.intervals.calendar,now.toLocalDate()) {
        val subscriptions=s.calendarSubscriptions.filter{it.enabled}
        if(!cacheOnline||!calendarActive||(!calendarPermission&&subscriptions.isEmpty()))return@LaunchedEffect
        do {
            events=events.copy(running=true,error=null)
            val zone=ZoneId.systemDefault()
            val today=LocalDate.now(zone)
            val regular=withContext(Dispatchers.IO){
                if(!calendarPermission)emptyList<Event>() to false else
                    try{readEvents(context,s.selectedAndroidCalendars) to false}
                    catch(e:CancellationException){throw e}
                    catch(_:Exception){emptyList<Event>() to true}
            }
            val feeds=coroutineScope{
                subscriptions.map{sub->async(Dispatchers.IO){
                    try{
                        val result=repo.calendar(sub,today,today.plusDays(29),zone)
                        result.data.events to CalendarFeedStatus(sub.name,result.offline,result.data.incomplete)
                    }catch(e:CancellationException){throw e}
                    catch(_:Exception){emptyList<Event>() to CalendarFeedStatus(sub.name,failed=true)}
                }}.awaitAll()
            }
            coroutineContext.ensureActive()
            events=Load(CalendarResult((regular.first+feeds.flatMap{it.first}).distinct().sortedBy{it.start},feeds.map{it.second},regular.second))
        } while(waitForRefresh(s.intervals.calendar))
    }
    LaunchedEffect(accounts,mailActive,refresh,foreground,s.intervals.mail,mailMutation) {
        if(!foreground||!mailActive||accounts.isEmpty()||mailStoreFailed||mailMutation)return@LaunchedEffect
        do {
            mail=mail.copy(running=true,error=null)
            val previous=mail.data.orEmpty().associateBy{it.accountId}
            val results=coroutineScope {
                accounts.map { account -> async(Dispatchers.IO) { mailRepo.inbox(account) } }.awaitAll()
            }
            coroutineContext.ensureActive()
            mail=Load(results.map { result ->
                if(result.failure!=null) result.copy(inbox=previous[result.accountId]?.inbox) else result
            })
        } while(waitForRefresh(s.intervals.mail))
    }
    fun openSettings(target:SettingsSection?=null){draft=settings;section=target;editing=true}
    BackHandler(editing){
        if(draft==settings)editing=false else notice=s.tr("Ungespeicherte Änderungen. Speichern oder „Verwerfen“ wählen.","Unsaved changes. Save or choose Discard.")
    }
    MaterialTheme(colorScheme=colorScheme) {
        Surface(modifier=Modifier.fillMaxSize(),color=MaterialTheme.colorScheme.background,contentColor=MaterialTheme.colorScheme.onBackground) {
            Column(Modifier.fillMaxSize().systemBarsPadding().imePadding()) {
                Row(Modifier.fillMaxWidth().padding(horizontal=16.dp,vertical=10.dp),verticalAlignment=Alignment.CenterVertically) {
                    Compass(44.dp)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text("DailCo",style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.Bold)
                        Text(if(editing)s.tr("Einstellungen","Settings") else s.tr("Dein täglicher Kompass","Your daily compass"),style=MaterialTheme.typography.labelMedium,color=MaterialTheme.colorScheme.onBackground)
                    }
                    if(editing) TextButton(onClick={draft=settings;editing=false},colors=backgroundButtonColors()) { Text(s.tr("Verwerfen","Discard")) }
                    else TextButton(onClick={openSettings()},colors=backgroundButtonColors()){Text("⚙ "+s.tr("Einstellungen","Settings"))}
                }
                HorizontalDivider()
                if(editing) {
                    SettingsScreen(draft,{draft=it},repo,calendarPermission,{requestCalendar.launch(Manifest.permission.READ_CALENDAR)},
                        section=section,onSection={section=it},
                        accounts=accounts,mailStoreFailed=mailStoreFailed,mailRepo=mailRepo,onSaveAccounts={saveAccounts(it)},
                        onClearCache={
                            cachePaused=true
                            // Repository blocks all pre-clear writers, including requests still in flight.
                            weather=Load();weather2=Load();btc=Load();news=Load();events=Load()
                            cacheBusy=true
                            scope.launch {
                                try {
                                    withContext(Dispatchers.IO){repo.pauseAndClearCache()}
                                    weather=Load();weather2=Load();btc=Load();news=Load();events=Load()
                                    notice=s.tr("Gespeicherte Online-Daten wurden entfernt. Einstellungen, Konten und Listen bleiben erhalten. Aktive Quellen werden bei Bedarf wieder geladen.","Saved online data was removed. Settings, accounts and lists are retained. Active sources will be retrieved again as needed.")
                                } catch(e:CancellationException){throw e}
                                catch(_:Exception){
                                    notice=s.tr("Zwischenspeicher konnte nicht sicher gelöscht werden. Bitte erneut versuchen.","Could not safely clear the cache. Please retry.")
                                } finally {cacheBusy=false}
                            }
                        },
                        onSave={
                            if(!validTime(draft.commuteThere)||!validTime(draft.commuteBack)) { section=SettingsSection.WEATHER;notice=s.tr("Uhrzeit im Format HH:MM eingeben.","Enter time as HH:MM.") }
                            else if(!validCommuteDuration(draft.commuteThereMinutes)||!validCommuteDuration(draft.commuteBackMinutes)) { section=SettingsSection.WEATHER;notice=s.tr("Fahrtdauer: 1 bis 180 Minuten eingeben.","Enter a ride duration from 1 to 180 minutes.") }
                            else if(draft.theme=="custom"&&!draft.palette.readable()){
                                section=SettingsSection.APPEARANCE
                                notice=s.tr("Bitte einen ausreichend hohen Schriftkontrast wählen.","Please choose sufficient text contrast.")
                            }
                            else if(save(draft)) editing=false
                        },
                        onExport={kind,format->
                            if(draft!=settings) notice=s.tr("Bitte zuerst die Änderungen speichern.","Please save your changes first.")
                            else if(format==BackupFormat.ENCRYPTED){
                                if(mailStoreFailed)notice=s.tr("E-Mail-Konten sind nicht lesbar. Keine Komplettsicherung möglich.","Email accounts cannot be read. Full backup unavailable.")
                                else exportPasswordDialog=true
                            }
                            else if(kind==BackupKind.ALL||kind==BackupKind.NEWS)plainExport=kind to format
                            else launchPlainExport(kind,format)
                        },
                        onImport={kind,format->
                            if(kind!=BackupKind.ALL&&draft!=settings)notice=s.tr("Bitte zuerst die Änderungen speichern.","Please save your changes first.")
                            else {
                                backupKindName=kind.name
                                backupFormatName=format.name
                                val types=if(format==BackupFormat.CSV)arrayOf("text/csv","text/comma-separated-values","application/csv","text/plain","application/vnd.ms-excel","application/octet-stream")
                                    else if(format==BackupFormat.ENCRYPTED)arrayOf("*/*")
                                    else arrayOf("application/json","text/plain","application/octet-stream")
                                import.launch(types)
                            }
                        })

                } else {
                    val today=now.toLocalDate()
                    val dashboardScroll=rememberScrollState()
                    Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(dashboardScroll).padding(horizontal=16.dp,vertical=16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
                        Text(today.format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy",s.locale())),style=MaterialTheme.typography.labelLarge,color=MaterialTheme.colorScheme.onBackground)
                        val greeting=greeting(now.hour,s.language)
                        Text(if(s.userName.isBlank()) "$greeting!" else "$greeting, ${s.userName}!", style=MaterialTheme.typography.headlineMedium,fontWeight=FontWeight.Bold)
                        val isRunning=(weatherActive&&s.location!=null&&weather.running)||(secondWeatherActive&&s.secondLocation!=null&&weather2.running)||(bitcoinActive&&btc.running)||(newsActive&&s.feeds.isNotEmpty()&&news.running)||(calendarActive&&events.running)||(mailActive&&accounts.isNotEmpty()&&mail.running)
                        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                            Text(s.tr("Dein Tag auf einen Blick","Your day at a glance"),Modifier.weight(1f),style=MaterialTheme.typography.bodyMedium,color=MaterialTheme.colorScheme.onBackground)
                            TextButton(enabled=!isRunning,onClick={weatherManualRefresh++;refresh++},colors=backgroundButtonColors()) { Text(if(isRunning)s.tr("Lädt…","Loading…") else "↻ "+s.tr("Aktualisieren","Refresh")) }
                        }
                        if(s.dashboardModules.none{it.enabled}) Panel(s.tr("Keine Module aktiv","No modules enabled")){ TextButton(onClick={openSettings(SettingsSection.DASHBOARD)}) { Text(s.tr("Module auswählen","Choose modules")) } }
                        for(config in s.dashboardModules.filter{it.enabled}) key(config.module) {
                            val summary=when(config.module){
                                Module.WEATHER -> (if(s.secondLocation!=null&&(s.location==null||weatherPage==1))weather2 else weather).data?.let{data->
                                    "${symbol(data.data.code,data.data.isDayAt(data.data.observedAt ?: now.withZoneSameInstant(data.data.zone).toLocalDateTime()))} ${number(data.data.now)} °C · "+weatherDescription(data.data.code,s)+if(data.offline)" · "+s.tr("offline","offline") else ""
                                }
                                Module.COMMUTE -> weather.data?.data?.let{w->
                                    val date=w.localDate(now.toInstant()).plusDays(commuteOffset.toLong())
                                    if(validTime(s.commuteThere)&&validCommuteDuration(s.commuteThereMinutes))w.rideForecast(date,LocalTime.parse(s.commuteThere),s.commuteThereMinutes).let{ride->
                                        "${s.commuteMode.icon} ${risk(ride.maxRain)} "+s.tr("Regen","rain")
                                    }else null
                                }
                                Module.CALENDAR -> events.data?.events?.count{eventDate(it,true)>=today&&eventDate(it)<today.plusDays(s.calendarDays.toLong())}?.let{"$it "+s.tr("Termine","events")}
                                Module.WASTE -> null
                                Module.BITCOIN -> btc.data?.data?.let{b->NumberFormat.getCurrencyInstance(s.locale()).apply{currency=java.util.Currency.getInstance(s.currency)}.format(b.price)}
                                Module.NEWS -> news.data?.data?.articles?.size?.let{"$it "+s.tr("Meldungen","articles")}
                                Module.TODO -> "${s.todos.count{!it.completed}} "+s.tr("offen","open")
                                Module.MAIL -> mail.data?.let{rows->
                                    val counts=rows.mapNotNull{it.inbox?.unread}
                                    if(counts.isEmpty())null else "${if(counts.size<accounts.size)"≥" else ""}${counts.sum()} "+s.tr("ungelesen","unread")+if(rows.any{it.failure!=null})" · "+s.tr("teilw. offline","partly offline") else ""
                                }
                                Module.SHOPPING -> "${s.shopping.count{it.prioritized}} "+s.tr("markiert","marked")
                                Module.NOTES -> "${s.notes.size} "+s.tr("Notizen","notes")
                            }
                            DashboardTile(s,config.module,{save(it)},summary=summary) { when(config.module) {
                            Module.WEATHER -> Panel(s.moduleName(Module.WEATHER),info=s.tr("Wetterdaten: Open-Meteo (CC BY 4.0); von DailCo aufbereitet. Regen: höchster Stundenwert im jeweiligen Zeitraum, keine aufsummierte Wahrscheinlichkeit. Stundenwerte gelten für die vorausgehende Stunde. Zwei Orte können durch Wischen gewechselt werden. Details und Datenquellen in der Projektdokumentation.","Weather data: Open-Meteo (CC BY 4.0); processed by DailCo. Rain: highest hourly probability in the period, not cumulative probability. Hourly values apply to the preceding hour. Swipe to switch between two locations. See the project documentation for details and data sources.")) {
                                val onWeekly:(Boolean)->Unit={save(settings.copy(showWeeklyForecast=it))}
                                val onHourly:(Boolean)->Unit={save(settings.copy(showHourlyForecast=it))}
                                val onSettings:()->Unit={openSettings(SettingsSection.WEATHER)}
                                if(s.secondLocation==null)WeatherCardContent(s,s.location,weather,now,onWeekly,onHourly,onSettings)
                                else if(s.location==null)WeatherCardContent(s,s.secondLocation,weather2,now,onWeekly,onHourly,onSettings)
                                else {
                                    val pager=rememberPagerState(initialPage=weatherPage.coerceIn(0,1),pageCount={2})
                                    LaunchedEffect(pager.currentPage){weatherPage=pager.currentPage}
                                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
                                        listOf(s.location,s.secondLocation).forEachIndexed{i,loc->
                                            FilterChip(selected=pager.currentPage==i,onClick={scope.launch{pager.animateScrollToPage(i)}},
                                                modifier=Modifier.weight(1f),label={Text(loc?.name?.substringBefore(',') ?: s.tr("Ort 1","Location 1"),maxLines=1,overflow=androidx.compose.ui.text.style.TextOverflow.Ellipsis)})
                                        }
                                    }
                                    HorizontalPager(state=pager,verticalAlignment=Alignment.Top,modifier=Modifier.fillMaxWidth()){page->
                                        Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(8.dp)){
                                            WeatherCardContent(s,if(page==0)s.location else s.secondLocation,if(page==0)weather else weather2,now,onWeekly,onHourly,onSettings,pager.currentPage==page)
                                        }
                                    }
                                }
                            }
                            Module.COMMUTE -> Panel(s.moduleName(Module.COMMUTE),info=s.tr("Regen: höchster Stundenwert über die Fahrtzeit (keine aufsummierte Wahrscheinlichkeit). Temperatur und Wind in der Anzeige beziehen sich auf die Abfahrtsstunde. Der Smiley bewertet die gewünschten Wetterarten und die Temperatur an der Abfahrtsstunde und den berührten Stundenwerten. Regenwahrscheinlichkeit ist eine separate Angabe; unbekannte oder nicht aktuelle Daten ergeben kein positives Symbol. Keine Strecken- oder Sicherheitsprognose.","Rain: maximum hourly probability during the ride (not cumulative). Displayed temperature and wind are for departure. The smiley checks preferred weather types and temperature at departure and overlapping hourly data points. Rain probability is a separate value; unknown or stale data never receive a positive symbol. Not a route or road-safety forecast.")) {
                                if(s.location==null) EmptyAction(s.tr("Bitte zuerst Standort 1 für das Pendlerwetter wählen.","Choose location 1 for commute weather first."),s.tr("Ort auswählen","Select location")){openSettings(SettingsSection.WEATHER)}
                                else{
                                    Status(weather,s)
                                    weather.data?.let{data->
                                        val w=data.data
                                        val weatherToday=w.localDate(now.toInstant())
                                        val forecastDay=weatherToday.plusDays(commuteOffset.toLong())
                                        WeatherMotion(active = true) {
                                            CommuteDayPicker(s,commuteOffset){commuteOffset=it}
                                            Text(forecastDay.format(DateTimeFormatter.ofPattern("EEEE, dd.MM.yyyy",s.locale())),style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.SemiBold)
                                            for((index,trip) in listOf(
                                                Triple(s.tr("Hinfahrt","Outbound"),s.commuteThere,s.commuteThereMinutes),
                                                Triple(s.tr("Rückfahrt","Return"),s.commuteBack,s.commuteBackMinutes)).withIndex()) {
                                                val (label,time,minutes)=trip
                                                if(index>0)HorizontalDivider(Modifier.padding(vertical=3.dp))
                                                val ride=w.rideForecast(forecastDay,LocalTime.parse(time),minutes)
                                                val hour=ride.departure
                                                val clock=DateTimeFormatter.ofPattern("HH:mm")
                                                val end=ride.end.format(clock)+if(ride.end.toLocalDate()!=forecastDay)" (+1)" else ""
                                                Row(verticalAlignment=Alignment.CenterVertically) {
                                                    Text(s.commuteMode.icon,fontSize=24.sp);Spacer(Modifier.width(10.dp))
                                                    Column(Modifier.weight(1f)) {
                                                        Text("$label · $time–$end",fontWeight=FontWeight.SemiBold)
                                                        Row(verticalAlignment=Alignment.CenterVertically, horizontalArrangement=Arrangement.spacedBy(4.dp)) {
                                                            WeatherIcon(ride.code, w.isDayAt(ride.start), 26.dp, weatherDescription(ride.code,s))
                                                            Text("${number(hour?.temp ?: Double.NaN)} °C · ${number(hour?.wind ?: Double.NaN)} km/h")
                                                        }
                                                        Text(s.tr("Regen ","Rain ")+risk(ride.maxRain),
                                                            color=if(ride.maxRain>=50)MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface)
                                                        if(!ride.complete) Text(s.tr("Vorhersage für Fahrtzeitraum unvollständig","Incomplete forecast for ride"),style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.error)
                                                    }
                                                    Spacer(Modifier.width(6.dp))
                                                    CommuteStatusIcon(s,commuteSuitability(ride,s.allowedCommuteWeather,s.commuteMinTemp,data.offline))
                                                }
                                            }
                                        }
                                        DataStamp(data,s,"Open-Meteo")
                                    }
                                }
                            }
                            Module.CALENDAR -> {
                                val hasSubscriptions=s.calendarSubscriptions.any{it.enabled}
                                val rows=events.data?.events.orEmpty().filter{eventDate(it,true)>=today && eventDate(it)<today.plusDays(s.calendarDays.toLong())}
                                Panel(s.moduleName(Module.CALENDAR),info=s.tr("Android-Systemkalender (auch lokale Kalender ohne Google-Konto, z. B. mit Etar) und schreibgeschützte Internetkalender. Das Kalendersymbol kennzeichnet einen Ganztagstermin. Weitere Hinweise zu iCalendar und Datenschutz in der Projektdokumentation.","Android system calendars (including offline calendars without a Google account, e.g. Etar) and read-only internet calendars. The calendar symbol indicates an all-day appointment. See the project documentation for iCalendar and privacy details.")){
                                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){
                                        TextButton(onClick={
                                            try { context.startActivity(Intent(Intent.ACTION_INSERT,CalendarContract.Events.CONTENT_URI).putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME,System.currentTimeMillis()).putExtra(CalendarContract.EXTRA_EVENT_END_TIME,System.currentTimeMillis()+3600000L)) }
                                            catch(_:Exception){notice=s.tr("Keine Kalender-App für neue Termine verfügbar.","No calendar app available to create events.")}
                                        }){Text(s.tr("+ Termin","+ Event"))}
                                        TextButton(onClick={openSettings(SettingsSection.CALENDAR)}){Text(s.tr("Kalender","Calendars")+" ⚙")}
                                    }
                                    if(!calendarPermission&&s.selectedAndroidCalendars.isNotEmpty())
                                        EmptyAction(s.tr("Android-Kalenderzugriff fehlt.","Android calendar access is missing."),s.tr("Zugriff erlauben","Grant access")){requestCalendar.launch(Manifest.permission.READ_CALENDAR)}
                                    if(!hasSubscriptions&&s.selectedAndroidCalendars.isEmpty())
                                        EmptyAction(s.tr("Noch keine Kalender ausgewählt.","No calendars selected yet."),s.tr("Kalender hinzufügen","Add calendars")){openSettings(SettingsSection.CALENDAR)}
                                    Status(events,s)
                                    events.data?.let{result->
                                        if(result.androidFailed)Text(s.tr("Android-Kalender nicht erreichbar.","Android calendars unavailable."),color=MaterialTheme.colorScheme.error)
                                        result.statuses.filter{it.failed||it.offline||it.incomplete}.forEach{status->
                                            val message=when{status.failed->s.tr("Abruf fehlgeschlagen","Update failed");status.offline->s.tr("Zwischenspeicher (offline)","Cached (offline)");else->s.tr("Nicht alle Kalenderregeln unterstützt","Some calendar rules unsupported")}
                                            Text(status.name+": "+message+if(status.offline&&status.incomplete)s.tr(" · unvollständig"," · incomplete")else "",style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.error)
                                        }
                                        if(rows.isEmpty())Text(s.tr("Keine verfügbaren Termine im gewählten Zeitraum.","No available events in the selected period."))
                                        rows.take(50).forEach{EventLine(it,s)}
                                        if(rows.size>50)Text(s.tr("Weitere Termine vorhanden.","More events available."),style=MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                            Module.WASTE -> Unit // Legacy ID only; shown in the unified Calendar instead.
                            Module.BITCOIN -> Panel("Bitcoin · BTC/${s.currency}",info=s.tr("Öffentliche Kraken-Kursdaten. Je Zeitraum wird eine passende Kerzenauflösung gewählt. Max. und Min. beziehen sich auf die angezeigten Schlusskurse.","Public Kraken market data. Candle resolution depends on the selected period. High and low refer to displayed closing prices.")){
                                val fmt=NumberFormat.getCurrencyInstance(s.locale());fmt.currency=java.util.Currency.getInstance(s.currency)
                                Status(btc,s)
                                btc.data?.let{data->
                                    val b=data.data
                                    Text(fmt.format(b.price),style=MaterialTheme.typography.headlineMedium,fontWeight=FontWeight.Bold)
                                    Text(String.format(s.locale(),"%+.2f %%",b.change)+" · "+s.tr("ca. ","approx. ")+s.tr(s.bitcoinPeriod.de,s.bitcoinPeriod.en),color=if(b.change>=0)MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
                                    if(b.partial)Text(s.tr("Nur ein Teil des Zeitraums ist verfügbar.","Only part of this period is available."),style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.error)
                                    BitcoinChart(b,s,fmt)
                                    DataStamp(data,s,"Market Data: Kraken")
                                }
                                BitcoinPeriodPicker(s) { period -> save(settings.copy(bitcoinPeriod=period)) }
                            }
                            Module.TODO -> Panel(s.moduleName(Module.TODO),info=s.tr("Aufgaben werden lokal gespeichert. Beim Löschen kann die letzte Aktion kurz rückgängig gemacht werden. Suchfunktion, Scrollverhalten und Datensicherung sind in den Einstellungen verfügbar.","Tasks are stored locally. The most recent deletion can briefly be undone. Search, scrolling preferences and backups are available in settings.")) {
                                Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                                    Text("${s.todos.count{!it.completed}} "+s.tr("offen","open")+" · ${s.todos.count{it.completed}} "+s.tr("erledigt","done"),Modifier.weight(1f),style=MaterialTheme.typography.bodyMedium,color=MaterialTheme.colorScheme.onSurfaceVariant)
                                    TextButton(enabled=s.todos.size<200,onClick={todoDialog=Todo(java.util.UUID.randomUUID().toString(),"")}) { Text("+ "+s.tr("Aufgabe","Task")) }
                                }
                                if(s.todos.isEmpty()) Text(s.tr("Noch keine Aufgaben.","No tasks yet."),color=MaterialTheme.colorScheme.onSurfaceVariant)
                                val listState=rememberLazyListState()
                                ListSearchField(s,todoQuery){todoQuery=it;listState.requestScrollToItem(0)}
                                val sorted=s.todos.filter{noteMatches(it.title,todoQuery)}.sortedBy{it.completed}
                                if(todoQuery.isNotBlank()&&sorted.isEmpty()){
                                    Text(s.tr("Keine Treffer.","No matches."))
                                    TextButton(enabled=s.todos.size<200,onClick={todoDialog=Todo(java.util.UUID.randomUUID().toString(),todoQuery.trim().take(200))}){Text(s.tr("+ Gesuchte Aufgabe anlegen","+ Add searched task"))}
                                }
                                if(sorted.isNotEmpty())LazyColumn(Modifier.fillMaxWidth().heightIn(max=360.dp).nestedScroll(ShoppingScrollBoundary),state=listState) {
                                    items(sorted,key={it.id}) { todo ->
                                        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                                            Checkbox(checked=todo.completed,onCheckedChange={done->
                                                val idx=listState.firstVisibleItemIndex;val offset=listState.firstVisibleItemScrollOffset
                                                if(save(settings.copy(todos=settings.todos.map{if(it.id==todo.id)it.copy(completed=done) else it})))
                                                    listState.requestScrollToItem(if(s.todoAutoScroll)0 else idx,if(s.todoAutoScroll)0 else offset)
                                            })
                                            Text(todo.title,Modifier.weight(1f),textDecoration=if(todo.completed)TextDecoration.LineThrough else TextDecoration.None,color=if(todo.completed)MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface)
                                            IconButton(onClick={todoDialog=todo},modifier=Modifier.semantics{contentDescription=s.tr("Aufgabe bearbeiten","Edit task")}){Text("✎",fontSize=22.sp)}
                                            val deleteLabel=s.tr("Aufgabe löschen","Delete task")
                                            IconButton(onClick={deleteTodo(todo)},modifier=Modifier.semantics { contentDescription=deleteLabel }) {
                                                Text("×",fontSize=22.sp,color=MaterialTheme.colorScheme.error)
                                            }
                                        }
                                        HorizontalDivider()
                                    }
                                }
                            }
                            Module.NOTES -> NotesDashboard(s){save(it)}
                            Module.SHOPPING -> ShoppingDashboard(s){save(it)}
                            Module.MAIL -> Panel(s.moduleName(Module.MAIL),info=s.tr("IMAP/TLS: Öffnen einer Nachricht ändert den Lesestatus nicht. Nur das Symbol setzt ausdrücklich gelesen oder ungelesen auf dem Server. Kein Löschen, Verschieben oder Versenden. Die Nachrichtenliste scrollt unabhängig vom Dashboard. Die Höhe ist unter Einstellungen → E-Mail einstellbar. Zugangsdaten und Datenschutz sind in der Projektdokumentation beschrieben.","IMAP/TLS: opening a message does not change read status. Only the status icon explicitly marks it read or unread on the server. No deleting, moving or sending. Messages scroll independently from the dashboard. Height can be set under Settings → Email. See the project documentation for credentials and privacy.")) {
                                MailDashboard(s,accounts,mailStoreFailed,mail.data.orEmpty(),mail.running||mailMutation,
                                    onSettings={openSettings(SettingsSection.MAIL)},onOpen={a,h->selectedMail=a to h},
                                    toggleBusy=mailMutation||mail.running,mutationError=mailMutationError,
                                    onToggle={a,h->
                                        if(!mailMutation&&!mail.running){
                                            mailMutation=true;mailMutationError=null
                                            scope.launch {
                                                try{
                                                    val result=withContext(Dispatchers.IO){mailRepo.setRead(a,h,h.unread)}
                                                    mail=mail.copy(data=mail.data.orEmpty().map{row->
                                                        if(row.accountId==a.id)row.copy(inbox=row.inbox?.let{applyMailStatus(it,result)}) else row
                                                    })
                                                }catch(e:CancellationException){throw e}
                                                catch(_:Exception){mailMutationError=settings.tr("Lesestatus nicht bestätigt. Bitte Serverstatus nach Aktualisierung prüfen.","Read status was not confirmed. Please check the server status after refresh.")}
                                                finally{mailMutation=false}
                                            }
                                        }
                                    })
                            }
                            Module.NEWS -> {
                                val rows=news.data?.data?.articles.orEmpty()
                                if(Module.NEWS in s.collapsedModules||!s.hideEmpty||rows.isNotEmpty()||news.data==null||s.feeds.isEmpty()||news.data?.offline==true) Panel(s.moduleName(Module.NEWS),info=s.tr("RSS-/Atom-Nachrichten lassen sich nach Anbieter oder Datum sortieren und separat scrollen. Beim Öffnen wird ein Textlesemodus von der Website versucht; der Browserlink bleibt immer verfügbar. Unter Einstellungen → Nachrichten lassen sich Höhe und Quellen konfigurieren sowie Quellen als JSON oder CSV sichern und importieren.","RSS/Atom news can be grouped by provider or sorted by date and scrolls independently. Opening an article attempts a text-only reader from the site; the browser link is always available. Configure height and sources or import/export sources as JSON or CSV under Settings → News.")){
                                    if(s.feeds.isEmpty()) EmptyAction(s.tr("Füge deine RSS- oder Atom-Quellen hinzu.","Add your RSS or Atom feeds."),s.tr("Feeds hinzufügen","Add feeds")){openSettings(SettingsSection.NEWS)}
                                    else {
                                        Status(news,s)
                                        news.data?.let{data->
                                            if(data.data.failedFeeds>0) Text(s.tr("Nicht alle Quellen aktuell: ","Not all sources current: ")+data.data.failedFeeds+"/"+data.data.totalFeeds,color=MaterialTheme.colorScheme.error)
                                            if(rows.isEmpty())Text(s.tr("Keine passenden Beiträge.","No matching articles."))
                                            if(rows.isNotEmpty())ChoiceRow(listOf("provider" to s.tr("Anbieter","Provider"),"newest" to s.tr("Neueste","Newest")),if(s.newsNewestFirst)"newest" else "provider"){save(settings.copy(newsNewestFirst=it=="newest"))}
                                            if(rows.isNotEmpty())NewsList(s,rows){a->selectedArticle=a}
                                            DataStamp(data,s,"RSS / Atom")
                                        }
                                    }
                                }
                            }
                        }; Unit } }
                        Text("DailCo ${BuildConfig.VERSION_NAME}",style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.onBackground)
                    }
                }
                SnackbarHost(snackbar)
            }
        }
        selectedArticle?.let{article->NewsReader(s,article){selectedArticle=null}}
        selectedMail?.let{(account,header)->MailReader(s,account,header,mailRepo){selectedMail=null}}
        todoDialog?.let{todo->
            TodoEditor(todo,s,exists=s.todos.any{it.id==todo.id},onDismiss={todoDialog=null},
                onConfirm={edited->
                    val existing=settings.todos.any{it.id==edited.id}
                    val items=if(existing)settings.todos.map{if(it.id==edited.id)edited else it} else settings.todos+edited
                    if(items.size<=200 && save(settings.copy(todos=items))){todoDialog=null;if(!existing)todoQuery=""}
                },onDelete={if(deleteTodo(todo))todoDialog=null})
        }
        if(exportPasswordDialog)BackupPasswordDialog(s,true,{exportPasswordDialog=false}){password->
            exportPasswordDialog=false
            val snapshot=settings;val mailSnapshot=accounts
            cryptoBusy=true
            scope.launch{
                try{
                    encryptedOutput=withContext(Dispatchers.IO){encryptFullBackup(snapshot,mailSnapshot,password)}
                    exportEncrypted.launch("DailCo_Komplettsicherung_${LocalDate.now()}.dailco")
                }catch(e:CancellationException){throw e}
                catch(_:Exception){encryptedOutput=null;notice=s.tr("Verschlüsselung fehlgeschlagen. Keine Sicherung geschrieben.","Encryption failed. No backup written.")}
                finally{password.fill('\u0000');cryptoBusy=false}
            }
        }
        encryptedInput?.let{raw->
            BackupPasswordDialog(s,false,{encryptedInput=null}){password->
                encryptedInput=null;cryptoBusy=true
                scope.launch{
                    try{fullImport=withContext(Dispatchers.IO){decryptFullBackup(raw,password)}}
                    catch(e:CancellationException){throw e}
                    catch(_:Exception){notice=s.tr("Falsches Passwort oder beschädigte Sicherung. Bestehende Daten bleiben unverändert.","Wrong password or damaged backup. Existing data remains unchanged.")}
                    finally{password.fill('\u0000');cryptoBusy=false}
                }
            }
        }
        if(cacheBusy)AlertDialog(onDismissRequest={},title={Text(s.tr("Zwischenspeicher wird gelöscht…","Clearing cache…"))},
            text={LinearProgressIndicator(Modifier.fillMaxWidth())},confirmButton={})
        if(cryptoBusy)AlertDialog(onDismissRequest={},title={Text(s.tr("Sicherung wird verarbeitet…","Processing backup…"))},
            text={LinearProgressIndicator(Modifier.fillMaxWidth())},confirmButton={})
        fullImport?.let{full->
            AlertDialog(onDismissRequest={fullImport=null},title={Text(s.tr("Komplettsicherung wiederherstellen?","Restore full backup?"))},
                text={Text(s.tr("Alle aktuellen Einstellungen, Listen und Notizen sowie E-Mail-Konten werden ersetzt. Die Sicherung enthält ${full.accounts.size} E-Mail-Konten. E-Mails selbst und externe Kalenderdaten sind nicht enthalten.","All current settings, lists, notes and email accounts will be replaced. The backup contains ${full.accounts.size} email accounts. Messages and external calendar data are not included.")+if(mailStoreFailed)s.tr("\nE-Mail-Speicher nicht lesbar. Wiederherstellung gesperrt.","\nEmail store unavailable. Restore disabled.") else "")},
                confirmButton={TextButton(enabled=!mailStoreFailed,onClick={
                    val previousAccounts=accounts
                    if(saveAccounts(full.accounts)){
                        if(save(full.settings)){draft=full.settings;editing=false;refresh++;notice=s.tr("Komplettsicherung wiederhergestellt.","Full backup restored.")}
                        else if(!saveAccounts(previousAccounts))notice=s.tr("Wiederherstellung unvollständig. Bitte E-Mail-Konten und Einstellungen prüfen.","Restore incomplete. Check email accounts and settings.")
                    }
                    fullImport=null
                }){Text(s.tr("Wiederherstellen","Restore"))}},
                dismissButton={TextButton(onClick={fullImport=null}){Text(s.tr("Abbrechen","Cancel"))}})
        }
        plainExport?.let{(kind,format)->
            AlertDialog(onDismissRequest={plainExport=null},title={Text(s.tr("Unverschlüsselte Sicherung?","Unencrypted backup?"))},
                text={Text(s.tr("Die Datei ist frei lesbar und kann persönliche Daten sowie RSS-Adressen mit geheimen Zugriffsschlüsseln enthalten. Für vertrauliche Daten ist die passwortverschlüsselte Komplettsicherung empfohlen. Datei nicht öffentlich teilen.","The file is readable without a password and may contain personal data and RSS URLs with secret access tokens. Use the password-encrypted full backup for confidential data. Do not share the file publicly."))},
                confirmButton={TextButton(onClick={plainExport=null;launchPlainExport(kind,format)}){Text(s.tr("Exportieren","Export"))}},
                dismissButton={TextButton(onClick={plainExport=null}){Text(s.tr("Abbrechen","Cancel"))}})
        }
        notice?.let{msg->AlertDialog(onDismissRequest={notice=null},title={Text("DailCo")},text={Text(msg)},confirmButton={TextButton(onClick={notice=null}){Text("OK")}})}
        pendingListImport?.let{backup->
            val listName=when(backup.kind){BackupKind.SHOPPING->s.tr("Einkaufsliste","Shopping list");BackupKind.TODO->s.tr("To-do-Liste","To-do list");BackupKind.NEWS->s.tr("Nachrichtenquellen","News sources");BackupKind.ALL->s.tr("Einstellungen","Settings")}
            AlertDialog(onDismissRequest={pendingListImport=null},title={Text(s.tr("$listName importieren?","Import $listName?"))},
                text={Text(if(backup.kind==BackupKind.NEWS)s.tr("Die bisherigen Nachrichtenquellen werden durch ${backup.count} Quellen ersetzt. Andere Einstellungen bleiben erhalten.\nBitte nur vertrauenswürdige Quellen importieren.","The existing news sources will be replaced by ${backup.count} sources. Other settings remain unchanged.\nOnly import trusted sources.") else s.tr("Die bestehende Liste wird durch ${backup.count} Einträge ersetzt. Alle anderen Einstellungen und die andere Liste bleiben erhalten.","The existing list will be replaced by ${backup.count} entries. All other settings and the other list remain unchanged."))},
                confirmButton={TextButton(onClick={
                    val updated=backup.applyTo(settings)
                    if(save(updated)){draft=updated;pendingListImport=null;notice=if(backup.kind==BackupKind.NEWS)s.tr("Nachrichtenquellen importiert.","News sources imported.") else s.tr("Liste importiert.","List imported.")}
                }){Text(s.tr("Importieren","Import"))}},
                dismissButton={TextButton(onClick={pendingListImport=null}){Text(s.tr("Abbrechen","Cancel"))}})
        }
        pendingImport?.let{backup->
            AlertDialog(onDismissRequest={pendingImport=null},title={Text(s.tr("Sicherung importieren?","Restore backup?"))},
                text={Text(s.tr("Die aktuellen Einstellungen werden ersetzt. ","Current settings will be replaced. ")+"${backup.modules.count{it.enabled}} "+s.tr("aktive Module, ","enabled modules, ")+"${backup.feeds.size} RSS/Atom, ${backup.todos.size} "+s.tr("Aufgaben, ","tasks, ")+"${backup.shopping.size} "+s.tr("Einkaufsartikel.","shopping items.")+" "+s.tr("Kalenderberechtigungen und externe Konten ggf. erneut einrichten.","Calendar permissions and external accounts may need to be restored."))},
                confirmButton={TextButton(onClick={if(save(backup)){draft=backup;editing=false;refresh++;notice=s.tr("Sicherung wiederhergestellt.","Backup restored.")};pendingImport=null}){Text(s.tr("Wiederherstellen","Restore"))}},
                dismissButton={TextButton(onClick={pendingImport=null}){Text(s.tr("Abbrechen","Cancel"))}})
        }
    }
}

@Composable private fun backgroundButtonColors()=ButtonDefaults.textButtonColors(contentColor=MaterialTheme.colorScheme.onBackground,disabledContentColor=MaterialTheme.colorScheme.onBackground.copy(alpha=0.65f))

@Composable private fun Compass(size:androidx.compose.ui.unit.Dp) {
    val primary=MaterialTheme.colorScheme.primary
    Canvas(Modifier.size(size)) {
        val r=this.size.minDimension/2
        drawCircle(primary,radius=r)
        drawCircle(Color(0xFFEAF7F0),radius=r*0.76f,style=Stroke(r*0.055f))
        val cx=center.x;val cy=center.y
        val p=Path().apply {moveTo(cx+r*0.36f,cy-r*0.58f);lineTo(cx+r*0.18f,cy+r*0.18f);lineTo(cx-r*0.36f,cy+r*0.58f);lineTo(cx-r*0.18f,cy-r*0.18f);close()}
        drawPath(p,Color(0xFFFFCF70))
        drawCircle(primary,radius=r*0.08f)
    }
}
@Composable internal fun InfoButton(title:String,message:String) {
    var open by remember{mutableStateOf(false)}
    IconButton(onClick={open=true},modifier=Modifier.size(40.dp).semantics{contentDescription=title+" – Info"}){
        Text("ⓘ",fontSize=22.sp,color=MaterialTheme.colorScheme.primary)
    }
    if(open)AlertDialog(onDismissRequest={open=false},title={Text(title)},
        text={Column(Modifier.heightIn(max=400.dp).verticalScroll(rememberScrollState())){
            Text(message)
        }},
        confirmButton={TextButton(onClick={open=false}){Text("OK")}})
}
@Composable internal fun Panel(title:String,info:String?=null,content:@Composable ColumnScope.()->Unit) {
    val expansion=LocalTileExpansion.current
    Card(colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surface,contentColor=MaterialTheme.colorScheme.onSurface),modifier=Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
                if(expansion!=null&&!expansion.expanded&&expansion.summary!=null){
                    Row(Modifier.weight(1f),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
                        Text(title,Modifier.weight(1f,fill=false),style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.Bold)
                        Text(expansion.summary,Modifier.weight(1f),style=MaterialTheme.typography.labelMedium,maxLines=2,overflow=androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                    }
                } else Text(title,modifier=Modifier.weight(1f),style=MaterialTheme.typography.titleLarge,fontWeight=FontWeight.Bold)
                if(info!=null)InfoButton(title,info)
                if(expansion!=null)Switch(checked=expansion.expanded,onCheckedChange=expansion.onChange,modifier=Modifier.semantics{contentDescription=title})
            }
            if(expansion?.expanded!=false)content()
        }
    }
}
@Composable private fun EmptyAction(text:String,action:String,onClick:()->Unit) {Text(text,color=MaterialTheme.colorScheme.onSurfaceVariant);TextButton(onClick=onClick){Text(action)}}
@Composable private fun <T> Status(load:Load<T>,s:Settings) {
    if(load.running){LinearProgressIndicator(Modifier.fillMaxWidth())}
    load.error?.let{Text(s.tr("Abruf fehlgeschlagen: ","Unable to update: ")+it,style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.error)}
}
@Composable private fun <T> DataStamp(data:Cached<T>,s:Settings,source:String){
    val stamp=Instant.ofEpochMilli(data.updated).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("dd.MM. HH:mm",s.locale()))
    if(source=="Open-Meteo")WeatherSource(s.language)
    if(source=="Market Data: Kraken")KrakenSource()
    Text((if(source=="Open-Meteo"||source=="Market Data: Kraken")stamp else "$source · $stamp")+if(data.offline)" · "+s.tr("Zwischenspeicher / teilweise offline","Cached / partly offline") else "",style=MaterialTheme.typography.labelSmall,color=if(data.offline)MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
}
internal fun risk(i:Int)=if(i<0)"—" else "$i %"
internal fun number(v:Double)=if(v.isFinite())v.roundToInt().toString() else "—"
internal fun symbol(c:Int,isDay:Boolean=true)=when(c){0->if(isDay)"☀" else "🌙✨";1,2->if(isDay)"⛅" else "🌙☁";3->"☁";45,48->"≋";in 51..67,in 80..82->"🌧";in 71..77,85,86->"❄";in 95..99->"⛈";else->"·"}
internal fun weatherDescription(c:Int,s:Settings)=when(c){-1->s.tr("Keine Daten","No data");0->s.tr("Sonnig","Clear");1,2->s.tr("Teils bewölkt","Partly cloudy");3->s.tr("Bewölkt","Overcast");45,48->s.tr("Nebel","Fog");in 51..67,in 80..82->s.tr("Regen","Rain");in 71..77,85,86->s.tr("Schnee","Snow");in 95..99->s.tr("Gewitter","Thunderstorm");else->s.tr("Wetter","Weather")}
@Composable private fun EventLine(e:Event,s:Settings) {
    val date=eventDate(e)
    val today=LocalDate.now()
    val whenText=when(date){today->s.tr("Heute","Today");today.plusDays(1)->s.tr("Morgen","Tomorrow");else->date.format(DateTimeFormatter.ofPattern("EEE, dd.MM.",s.locale()))}
    val clock=if(e.allDay)"📅" else Instant.ofEpochMilli(e.start).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("HH:mm"))
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
        CalendarColorDot(e.color)
        Column(Modifier.weight(1f)){
            val access=if(e.allDay)Modifier.semantics{contentDescription="$whenText · ${s.tr("Ganztägig","All day")} · ${e.title}"} else Modifier
            Text("$whenText · $clock · ${e.title}",modifier=access,fontWeight=FontWeight.Medium)
            Text(e.calendar.name,style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
@Composable private fun BitcoinPeriodPicker(s:Settings,select:(BitcoinPeriod)->Unit) {
    Text(s.tr("Zeitraum","Period"),style=MaterialTheme.typography.labelMedium,color=MaterialTheme.colorScheme.onSurfaceVariant)
    BitcoinPeriod.entries.chunked(3).forEach { group ->
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
            group.forEach { period ->
                FilterChip(selected=s.bitcoinPeriod==period,onClick={select(period)},label={Text(s.tr(period.de,period.en))},modifier=Modifier.weight(1f))
            }
        }
    }
}

@Composable private fun BitcoinChart(b:Bitcoin,s:Settings,fmt:NumberFormat) {
    val color=if(b.change>=0)MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
    val grid=MaterialTheme.colorScheme.outlineVariant
    val points=b.points
    val min=points.minOf { it.close }; val max=points.maxOf { it.close }
    var selected by remember(points){mutableStateOf<PricePoint?>(null)}
    val axis=NumberFormat.getNumberInstance(s.locale()).apply{maximumFractionDigits=0}
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
        Column(Modifier.height(136.dp).padding(top=2.dp,bottom=2.dp,end=6.dp),verticalArrangement=Arrangement.SpaceBetween){
            Text(axis.format(max),style=MaterialTheme.typography.labelSmall)
            Text(axis.format((max+min)/2),style=MaterialTheme.typography.labelSmall)
            Text(axis.format(min),style=MaterialTheme.typography.labelSmall)
        }
        Canvas(Modifier.weight(1f).height(136.dp).pointerInput(points){
            detectTapGestures{pos->
                if(points.isNotEmpty()){
                    val padding=5.dp.toPx()
                    val domain=(points.last().timestamp-points.first().timestamp).coerceAtLeast(1L).toDouble()
                    val fraction=((pos.x-padding)/(size.width-2*padding).coerceAtLeast(1f)).coerceIn(0f,1f)
                    selected=points.minByOrNull{kotlin.math.abs((it.timestamp-points.first().timestamp)/domain-fraction)}
                }
            }
        }) {
            if(points.size>1) {
                val padding=5.dp.toPx()
                val domain=(points.last().timestamp-points.first().timestamp).coerceAtLeast(1L).toDouble()
                val scale=(max-min).coerceAtLeast(0.01)
                fun position(v:PricePoint):Offset {
                    val x=padding+((v.timestamp-points.first().timestamp)/domain).toFloat()*(size.width-2*padding)
                    val y=if(max==min)size.height/2 else size.height-padding-((v.close-min)/scale*(size.height-2*padding)).toFloat()
                    return Offset(x,y)
                }
                val path=Path()
                for(f in listOf(0f,0.5f,1f)){val y=padding+f*(size.height-2*padding);drawLine(grid,Offset(0f,y),Offset(size.width,y),strokeWidth=1.dp.toPx())}
                points.forEachIndexed{i,v->
                    val pos=position(v)
                    if(i==0)path.moveTo(pos.x,pos.y) else path.lineTo(pos.x,pos.y)
                }
                drawPath(path,color,style=Stroke(2.dp.toPx()))
                drawCircle(color,3.dp.toPx(),position(points.last()))
                selected?.let{p->
                    val pos=position(p)
                    drawLine(grid,Offset(pos.x,0f),Offset(pos.x,size.height),strokeWidth=2.dp.toPx())
                    drawCircle(color,5.dp.toPx(),pos)
                }
            }
        }
    }
    selected?.let{p->Text(Instant.ofEpochSecond(p.timestamp).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm"))+" · "+fmt.format(p.close),fontWeight=FontWeight.SemiBold)}
    val pattern=if(s.bitcoinPeriod==BitcoinPeriod.DAY || s.bitcoinPeriod==BitcoinPeriod.THREE_DAYS)"dd.MM. HH:mm" else "dd.MM.yy"
    val formatter=DateTimeFormatter.ofPattern(pattern,s.locale()).withZone(ZoneId.systemDefault())
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
        Text(formatter.format(Instant.ofEpochSecond(points.first().timestamp)),style=MaterialTheme.typography.labelSmall)
        Text(formatter.format(Instant.ofEpochSecond(points.last().timestamp)),style=MaterialTheme.typography.labelSmall)
    }
    Text(s.tr("Kursintervall: ","Candle interval: ")+when(b.intervalMinutes){1440->s.tr("1 Tag","1 day");240->s.tr("4 Stunden","4 hours");60->s.tr("1 Stunde","1 hour");else->"${b.intervalMinutes} min"},style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable private fun TodoEditor(
    todo:Todo,s:Settings,exists:Boolean,onDismiss:()->Unit,
    onConfirm:(Todo)->Unit,onDelete:()->Unit
) {
    var title by remember(todo.id){mutableStateOf(todo.title)}
    AlertDialog(onDismissRequest=onDismiss,
        title={Text(if(exists)s.tr("Aufgabe bearbeiten","Edit task") else s.tr("Neue Aufgabe","New task"))},
        text={Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
            OutlinedTextField(value=title,onValueChange={title=it.take(200)},label={Text(s.tr("Aufgabe","Task"))},modifier=Modifier.fillMaxWidth(),minLines=1,maxLines=3)
            if(exists)TextButton(onClick=onDelete){Text(s.tr("Aufgabe löschen","Delete task"),color=MaterialTheme.colorScheme.error)}
        }},
        confirmButton={TextButton(enabled=title.isNotBlank(),onClick={onConfirm(todo.copy(title=title.trim()))}){Text(s.tr("Speichern","Save"))}},
        dismissButton={TextButton(onClick=onDismiss){Text(s.tr("Abbrechen","Cancel"))}})
}

@Composable
private fun SettingsScreen(
    s:Settings,onChange:(Settings)->Unit,repo:DataRepository,calendarPermission:Boolean,
    requestCalendar:()->Unit,
    section:SettingsSection?,onSection:(SettingsSection?)->Unit,
    accounts:List<MailAccount>,mailStoreFailed:Boolean,mailRepo:MailRepository,onSaveAccounts:(List<MailAccount>)->Boolean,
    onClearCache:()->Unit,onSave:()->Unit,onExport:(BackupKind,BackupFormat)->Unit,onImport:(BackupKind,BackupFormat)->Unit
) {
    val context=LocalContext.current
    val scope=rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var places by remember { mutableStateOf(Load<List<Location>>()) }
    var calendars by remember(calendarPermission) { mutableStateOf(Load<List<CalendarEntry>>()) }
    var newFeed by remember { mutableStateOf(Feed("","")) }
    var editingFeed by remember { mutableStateOf<Int?>(null) }
    var feedError by remember { mutableStateOf("") }
    LaunchedEffect(calendarPermission,section) {
        if(calendarPermission && section==SettingsSection.CALENDAR) {
            calendars=Load(running=true)
            try {calendars=Load(withContext(Dispatchers.IO){readCalendars(context)})}
            catch(e:CancellationException){throw e}
            catch(e:Exception){calendars=Load(error=e.localizedMessage ?: "Calendar error")}
        }
    }
    val pendingFeed=editingFeed!=null || newFeed.url.isNotBlank() || newFeed.name.isNotBlank() ||
        newFeed.keywords.isNotBlank() || newFeed.exclude.isNotBlank()
    var leaveFeed by remember { mutableStateOf(false) }
    fun backToSections(){
        if(section==SettingsSection.NEWS && pendingFeed)leaveFeed=true
        else onSection(null)
    }
    BackHandler(enabled=section!=null){backToSections()}
    if(leaveFeed)AlertDialog(onDismissRequest={leaveFeed=false},
        title={Text(s.tr("Feed-Entwurf verwerfen?","Discard feed draft?"))},
        text={Text(s.tr("Nicht übernommene Änderungen am Feed gehen verloren. Andere Einstellungen bleiben erhalten.","Unapplied feed edits will be lost. Other settings are kept."))},
        confirmButton={TextButton(onClick={newFeed=Feed("","");editingFeed=null;feedError="";leaveFeed=false;onSection(null)}){Text(s.tr("Verwerfen","Discard"))}},
        dismissButton={TextButton(onClick={leaveFeed=false}){Text(s.tr("Weiter bearbeiten","Keep editing"))}})
    Column(Modifier.fillMaxSize()) {
        if(section!=null)Row(Modifier.fillMaxWidth().padding(horizontal=8.dp),verticalAlignment=Alignment.CenterVertically){
            TextButton(onClick={backToSections()},colors=backgroundButtonColors()){Text(s.tr("← Kategorien","← Categories"))}
        }
        val sectionScroll=remember(section){androidx.compose.foundation.ScrollState(0)}
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(sectionScroll).padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
            if(section==null){
                Text(s.tr("Einstellungen","Settings"),style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.Bold)
                SettingsSection.entries.chunked(2).forEach{group->
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp)){
                        group.forEach{item->
                            OutlinedCard(onClick={onSection(item)},modifier=Modifier.weight(1f).heightIn(min=76.dp),colors=CardDefaults.outlinedCardColors(containerColor=MaterialTheme.colorScheme.surface,contentColor=MaterialTheme.colorScheme.onSurface)){
                                Row(Modifier.fillMaxWidth().padding(12.dp),verticalAlignment=Alignment.CenterVertically){
                                    Text(s.tr(item.de,item.en),Modifier.weight(1f),fontWeight=FontWeight.SemiBold,style=MaterialTheme.typography.titleSmall)
                                    Text("›",color=MaterialTheme.colorScheme.primary,fontSize=22.sp)
                                }
                            }
                        }
                    }
                }
            }
            if(section==SettingsSection.GENERAL)Panel(s.tr("Allgemein","General")){
                OutlinedTextField(s.userName,{onChange(s.copy(userName=it.take(60)))},label={Text(s.tr("Vorname (optional)","First name (optional)"))},modifier=Modifier.fillMaxWidth(),singleLine=true)
                Text(s.tr("Sprache","Language"),fontWeight=FontWeight.SemiBold)
                ChoiceRow(listOf("de" to "Deutsch","en" to "English"),s.language){onChange(s.copy(language=it))}
                CheckRow(s.tr("Leere Module ausblenden","Hide empty modules"),s.hideEmpty){onChange(s.copy(hideEmpty=it))}
            }
            if(section==SettingsSection.APPEARANCE)Panel(s.tr("Darstellung","Appearance"),info=s.tr("Vier Farben mit Farbton, Sättigung und Helligkeit frei einstellen. Hintergrund- und Kartenschrift werden separat auf ausreichenden Kontrast geprüft.","Choose four colors using hue, saturation and lightness. Text contrast on the background and cards is checked separately.")){
                AppearanceSettings(s,onChange)
                HorizontalDivider()
                ModuleColorSettings(s,onChange)
            }
            if(section==SettingsSection.REFRESH)Panel(s.tr("Aktualisierungsintervalle","Refresh intervals"),info=s.tr("Automatischer Abruf nur bei geöffneter App. Beim Start und über Aktualisieren werden die Daten auch unabhängig vom Intervall geladen; beim Wetter gilt die Abrufpause.","Automatic polling only while the app is visible. Opening the app and tapping Refresh also update the data; weather cooldown applies.")){


                IntervalPicker(s,s.tr("Wetter und Pendeln","Weather and commute"),s.intervals.weather,weatherRefreshOptions){onChange(s.copy(intervals=s.intervals.copy(weather=it)))}
                WeatherRefreshHint(s)
                IntervalPicker(s,s.tr("Kalender","Calendars"),s.intervals.calendar){onChange(s.copy(intervals=s.intervals.copy(calendar=it)))}
                IntervalPicker(s,"Bitcoin",s.intervals.bitcoin){onChange(s.copy(intervals=s.intervals.copy(bitcoin=it)))}
                IntervalPicker(s,s.tr("Nachrichten","News"),s.intervals.news){onChange(s.copy(intervals=s.intervals.copy(news=it)))}
                IntervalPicker(s,"E-Mail",s.intervals.mail){onChange(s.copy(intervals=s.intervals.copy(mail=it)))}
            }
            if(section==SettingsSection.DASHBOARD)Panel(s.tr("Dashboard","Dashboard"),info=s.tr("Module aktivieren und mit den Pfeilen sortieren.","Enable modules and reorder with the arrows.")){


                val visible=s.dashboardModules
                visible.forEachIndexed{i,c->
                    Row(verticalAlignment=Alignment.CenterVertically){
                        Checkbox(checked=c.enabled,onCheckedChange={v->onChange(s.copy(modules=s.modules.map{if(it.module==c.module)it.copy(enabled=v) else it}))})
                        Text(s.moduleName(c.module),Modifier.weight(1f))
                        TextButton(enabled=i>0,onClick={onChange(s.copy(modules=move(visible,i,i-1)+s.modules.filter{it.module==Module.WASTE}))}){Text("↑",fontSize=20.sp)}
                        TextButton(enabled=i<visible.lastIndex,onClick={onChange(s.copy(modules=move(visible,i,i+1)+s.modules.filter{it.module==Module.WASTE}))}){Text("↓",fontSize=20.sp)}
                    }
                }
            }
            if(section==SettingsSection.LISTS)Panel(s.tr("Listen","Lists")){
                CheckRow(s.tr("To-do: automatisch nach oben scrollen","To-do: automatically scroll to top"),s.todoAutoScroll){onChange(s.copy(todoAutoScroll=it))}
                CheckRow(s.tr("Einkauf: automatisch nach oben scrollen","Shopping: automatically scroll to top"),s.shoppingAutoScroll){onChange(s.copy(shoppingAutoScroll=it))}
                CheckRow(s.tr("Neue Einkaufsartikel standardmäßig markieren","Mark new shopping items by default"),s.shoppingMarkNewItems){onChange(s.copy(shoppingMarkNewItems=it))}
                ListHeightControl(s,s.tr("Höhe der Einkaufsliste","Shopping list height"),s.shoppingListHeight){onChange(s.copy(shoppingListHeight=it))}
                Text(s.tr("Die ausgewählte Höhe begrenzt den scrollbaren Listenbereich. To-do-Aufgaben werden direkt gelöscht; die letzte Aktion kann kurz rückgängig gemacht werden.",
                    "The selected height limits the scrollable list. Tasks are deleted directly; the most recent action can briefly be undone."),style=MaterialTheme.typography.bodySmall)
            }
            if(section==SettingsSection.WEATHER)Panel(s.tr("Wetter und Pendeln","Weather and commute"),info=s.tr("Open-Meteo erhält Ortssuchanfragen und ausgewählte Ortskoordinaten, nicht den GPS-Standort. Verbindungsdaten wie die IP-Adresse können beim Anbieter anfallen.", "Open-Meteo receives place search queries and selected coordinates, not GPS location. Connection metadata such as the IP address may reach the provider.")){
                var choosingSecond by remember{mutableStateOf(false)}
                ChoiceRow(listOf("1" to s.tr("Standort 1","Location 1"),"2" to s.tr("Standort 2","Location 2")),if(choosingSecond)"2" else "1"){
                    choosingSecond=it=="2";query="";places=Load()
                }
                Text((if(choosingSecond)s.secondLocation else s.location)?.name ?: s.tr("Kein Standort gewählt","No location selected"),fontWeight=FontWeight.SemiBold)
                OutlinedTextField(query,{query=it;places=Load()},label={Text(s.tr("Stadt oder Ort","Town or city"))},modifier=Modifier.fillMaxWidth(),singleLine=true)
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=Alignment.CenterVertically){
                    Button(modifier=Modifier.weight(1f),contentPadding=PaddingValues(horizontal=8.dp,vertical=8.dp),
                        enabled=query.trim().length>=2&&!places.running,onClick={
                            val q=query.trim();val target=choosingSecond;places=Load(running=true)
                            scope.launch {
                                try {
                                    val result=withContext(Dispatchers.IO){repo.searchPlaces(q)}
                                    if(query.trim()==q&&choosingSecond==target)places=Load(result)
                                }catch(e:CancellationException){throw e}
                                catch(e:Exception){if(query.trim()==q&&choosingSecond==target)places=Load(error=e.localizedMessage ?: "Network error")}
                            }
                        }){Text(s.tr("Ort suchen","Search location"),textAlign=TextAlign.Center)}
                    OutlinedButton(modifier=Modifier.weight(1f),contentPadding=PaddingValues(horizontal=8.dp,vertical=8.dp),
                        enabled=(if(choosingSecond)s.secondLocation else s.location)!=null,onClick={
                            onChange(s.withWeatherLocation(choosingSecond,null));query="";places=Load()
                        }){Text(s.tr("Standort löschen","Remove location"),textAlign=TextAlign.Center)}
                }
                Status(places,s)
                places.data?.let { list ->
                    if(list.isEmpty())Text(s.tr("Kein Ort gefunden.","No locations found."))
                    list.forEach{loc->
                        TextButton(onClick={onChange(s.withWeatherLocation(choosingSecond,loc));places=Load();query=""}){Text(loc.name)}
                    }
                }
                HorizontalDivider()
                ProjectLink(s.tr("Wetterdaten von Open-Meteo","Weather data by Open-Meteo"),"https://open-meteo.com/",s.language)
                ProjectLink(s.tr("Ortsdaten: GeoNames über Open-Meteo (CC BY 4.0)","Location data: GeoNames via Open-Meteo (CC BY 4.0)"),"https://www.geonames.org/",s.language)
                ProjectLink("CC BY 4.0","https://creativecommons.org/licenses/by/4.0/",s.language)
                HorizontalDivider()
                Row(verticalAlignment=Alignment.CenterVertically){
                    Text(s.tr("Pendlerwetter","Commute weather"),Modifier.weight(1f),fontWeight=FontWeight.SemiBold)
                    InfoButton(s.tr("Pendlerwetter","Commute weather"),s.tr("Die Pendlerprognose verwendet immer Standort 1.","Commute forecast always uses location 1."))
                }
                CommuteMode.entries.chunked(2).forEach{modes->
                    Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){
                        modes.forEach{mode->FilterChip(selected=s.commuteMode==mode,onClick={onChange(s.copy(commuteMode=mode))},label={Text(mode.icon+" "+s.tr(mode.de,mode.en))},modifier=Modifier.weight(1f))}
                    }
                }
                OutlinedTextField(s.commuteThere,{onChange(s.copy(commuteThere=it.take(5)))},label={Text(s.tr("Hinfahrt (HH:MM)","Outbound (HH:MM)"))},modifier=Modifier.fillMaxWidth(),singleLine=true,isError=!validTime(s.commuteThere))
                DurationField(s,s.tr("Fahrtdauer Hinfahrt (min)","Outbound duration (min)"),s.commuteThereMinutes){onChange(s.copy(commuteThereMinutes=it))}
                OutlinedTextField(s.commuteBack,{onChange(s.copy(commuteBack=it.take(5)))},label={Text(s.tr("Rückfahrt (HH:MM)","Return (HH:MM)"))},modifier=Modifier.fillMaxWidth(),singleLine=true,isError=!validTime(s.commuteBack))
                DurationField(s,s.tr("Fahrtdauer Rückfahrt (min)","Return duration (min)"),s.commuteBackMinutes){onChange(s.copy(commuteBackMinutes=it))}
                HorizontalDivider()
                Text(s.tr("Wunschbedingungen für den Fahrt-Smiley","Preferred conditions for the ride smiley"),fontWeight=FontWeight.SemiBold)
                Text(s.tr("Erlaubte Wetterarten auswählen. Alle Wetterwerte im Fahrtzeitraum müssen den Wunschbedingungen entsprechen. Die Regenwahrscheinlichkeit wird zusätzlich angezeigt.","Select allowed weather types. All hourly values during the ride must meet these preferences. Rain probability is shown separately."),style=MaterialTheme.typography.bodySmall)
                CommuteWeather.entries.forEach{type->
                    CheckRow(s.tr(type.de,type.en),type in s.allowedCommuteWeather,weather=type){checked->
                        onChange(s.copy(allowedCommuteWeather=if(checked)s.allowedCommuteWeather+type else s.allowedCommuteWeather-type))
                    }
                }
                Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
                    Text(s.tr("Temperatur über","Temperature above")+" ${s.commuteMinTemp} °C",Modifier.weight(1f),fontWeight=FontWeight.SemiBold)
                    OutlinedButton(enabled=s.commuteMinTemp>MIN_COMMUTE_TEMP,onClick={onChange(s.copy(commuteMinTemp=s.commuteMinTemp-1))}){Text("−")}
                    Spacer(Modifier.width(6.dp))
                    OutlinedButton(enabled=s.commuteMinTemp<MAX_COMMUTE_TEMP,onClick={onChange(s.copy(commuteMinTemp=s.commuteMinTemp+1))}){Text("+")}
                }
                Slider(value=s.commuteMinTemp.toFloat(),onValueChange={onChange(s.copy(commuteMinTemp=it.roundToInt().coerceIn(MIN_COMMUTE_TEMP,MAX_COMMUTE_TEMP)))},
                    valueRange=MIN_COMMUTE_TEMP.toFloat()..MAX_COMMUTE_TEMP.toFloat(),steps=MAX_COMMUTE_TEMP-MIN_COMMUTE_TEMP-1)
                Row(verticalAlignment=Alignment.CenterVertically, horizontalArrangement=Arrangement.spacedBy(5.dp)) {
                    CommuteFace(matches=true, size=18.dp)
                    Text(s.tr("passend","matches"),style=MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.width(6.dp))
                    CommuteFace(matches=false, size=18.dp)
                    Text(s.tr("nicht passend","does not match"),style=MaterialTheme.typography.bodySmall)
                }
                Text(s.tr("? Daten fehlen oder sind veraltet. Das Symbol bewertet persönliche Wetterwünsche, nicht die Verkehrssicherheit.","? Missing or stale data. The symbol rates personal weather preferences, not road safety."),style=MaterialTheme.typography.bodySmall)
                HorizontalDivider()
                CheckRow(s.tr("7-Tage-Vorhersage anzeigen","Show 7-day forecast"),s.showWeeklyForecast){onChange(s.copy(showWeeklyForecast=it))}
                CheckRow(s.tr("36-Stunden-Verlauf anzeigen","Show 36-hour forecast"),s.showHourlyForecast){onChange(s.copy(showHourlyForecast=it))}
                HorizontalDivider()
                IntervalPicker(s,s.tr("Wetteraktualisierung","Weather refresh"),s.intervals.weather,weatherRefreshOptions){onChange(s.copy(intervals=s.intervals.copy(weather=it)))}
                WeatherRefreshHint(s)
                WeatherQuotaCard(s,repo)


            }
            if(section==SettingsSection.CALENDAR)Panel(s.tr("Kalenderquellen","Calendar sources")){
                Text(s.tr("Android-Systemkalender","Android system calendars"),fontWeight=FontWeight.SemiBold)
                if(!calendarPermission)EmptyAction(s.tr("Optional: Lesezugriff für Kalender auf diesem Gerät.","Optional: read access to calendars on this device."),s.tr("Zugriff erlauben","Grant access"),requestCalendar)
                else {
                    Status(calendars,s)
                    calendars.data?.distinctBy{it.key}?.forEach { entry ->
                        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)){
                            CalendarColorDot(entry.color)
                            Checkbox(checked=entry.key in s.selectedAndroidCalendars,onCheckedChange={v->onChange(s.withAndroidCalendars(toggle(s.selectedAndroidCalendars,entry.key,v)))})
                            Column(Modifier.weight(1f)){Text(entry.key.name); Text(entry.key.account,style=MaterialTheme.typography.labelSmall)}
                        }
                    }
                    if(calendars.data?.isEmpty()==true)Text(s.tr("Keine Kalender auf dem Gerät gefunden.","No calendars found on this device."))
                    calendars.data?.let{list->
                        val missing=s.selectedAndroidCalendars.filterNot{key->list.any{it.key==key}}
                        if(missing.isNotEmpty()){
                            Text(s.tr("Gesicherte Kalender nicht gefunden. Bitte neu zuordnen:","Saved calendars not found. Please reselect:"),color=MaterialTheme.colorScheme.error)
                            missing.forEach{key->
                                Row(verticalAlignment=Alignment.CenterVertically){
                                    Text(key.name,Modifier.weight(1f))
                                    TextButton(onClick={onChange(s.withAndroidCalendars(s.selectedAndroidCalendars-key))}){Text(s.tr("Entfernen","Remove"))}
                                }
                            }
                        }
                    }
                }
                HorizontalDivider()
                InternetCalendarSettings(s,onChange)
                HorizontalDivider()
                Text(s.tr("Kalender-Vorschau","Calendar preview"),fontWeight=FontWeight.SemiBold)
                var dayMenu by remember{mutableStateOf(false)}
                Box{
                    OutlinedButton(onClick={dayMenu=true},modifier=Modifier.fillMaxWidth()){
                        Text(if(s.calendarDays==1)s.tr("Nur heute","Today only") else "${s.calendarDays} "+s.tr("Tage","days"));Text(" ▾")
                    }
                    DropdownMenu(expanded=dayMenu,onDismissRequest={dayMenu=false}){
                        calendarDayOptions.forEach{n->DropdownMenuItem(text={Text(if(n==1)s.tr("Nur heute","Today only") else "$n "+s.tr("Tage","days"))},onClick={dayMenu=false;onChange(s.copy(calendarDays=n))})}
                    }
                }
            }
            if(section==SettingsSection.BITCOIN)Panel("Bitcoin",info=s.tr("Kraken: öffentlicher Kursabruf; kein Konto, kein Handel.","Kraken: public market data; no account or trading.")){
                ChoiceRow(listOf("EUR" to "EUR","USD" to "USD"),s.currency){onChange(s.copy(currency=it))}
                BitcoinPeriodPicker(s){onChange(s.copy(bitcoinPeriod=it))}
                ProjectLink("Market Data: Kraken","https://www.kraken.com/",s.language)
            }
            if(section==SettingsSection.NEWS)Panel(s.tr("Nachrichtenquellen","News sources"),info=s.tr("RSS/Atom: HTTPS-Adresse und optional Schlagwörter eingeben. Mehrere Wörter durch Kommas trennen (ODER). Die maximale Artikelzahl gilt für jeden Feed einzeln.","Enter an HTTPS RSS/Atom URL and optional comma-separated keywords (OR). The maximum applies separately to each feed.")){


                s.feeds.forEachIndexed{idx,f->
                    if(idx>0)HorizontalDivider()
                    Row(verticalAlignment=Alignment.CenterVertically){
                        Column(Modifier.weight(1f)){
                            Text(f.name,fontWeight=FontWeight.SemiBold)
                            Text(f.url,style=MaterialTheme.typography.bodySmall)
                            if(f.keywords.isNotBlank())Text("+ "+f.keywords,style=MaterialTheme.typography.labelSmall)
                            if(f.exclude.isNotBlank())Text("− "+f.exclude,style=MaterialTheme.typography.labelSmall)
                        }
                        TextButton(onClick={newFeed=f;editingFeed=idx;feedError=""}){Text(s.tr("Bearbeiten","Edit"))}
                        TextButton(onClick={onChange(s.copy(feeds=s.feeds.filterIndexed{i,_->i!=idx}));newFeed=Feed("","");editingFeed=null}){Text("×")}
                    }
                    FeedLimitPicker(s,f.limit,enabled=editingFeed==null) { limit ->
                        onChange(s.copy(feeds=s.feeds.mapIndexed{i,feed->if(i==idx)feed.copy(limit=limit) else feed}))
                    }
                }
                HorizontalDivider()
                Text(if(editingFeed==null)s.tr("Neue Quelle","New source") else s.tr("Quelle bearbeiten","Edit source"),fontWeight=FontWeight.SemiBold)
                OutlinedTextField(newFeed.name,{newFeed=newFeed.copy(name=it.take(100))},label={Text(s.tr("Name","Name"))},modifier=Modifier.fillMaxWidth(),singleLine=true)
                OutlinedTextField(newFeed.url,{newFeed=newFeed.copy(url=it.take(2048));feedError=""},label={Text("https://…")},modifier=Modifier.fillMaxWidth(),singleLine=true)
                OutlinedTextField(newFeed.keywords,{newFeed=newFeed.copy(keywords=it.take(500))},label={Text(s.tr("Suchbegriffe (optional)","Keywords (optional)"))},modifier=Modifier.fillMaxWidth())
                OutlinedTextField(newFeed.exclude,{newFeed=newFeed.copy(exclude=it.take(500))},label={Text(s.tr("Ausschließen (optional)","Exclude (optional)"))},modifier=Modifier.fillMaxWidth())
                FeedLimitPicker(s,newFeed.limit){limit->newFeed=newFeed.copy(limit=limit)}
                if(feedError.isNotBlank())Text(feedError,color=MaterialTheme.colorScheme.error)
                Button(onClick={
                    val url=newFeed.url.trim()
                    if(!validHttps(url))feedError=s.tr("Gültige HTTPS-Adresse erforderlich.","A valid HTTPS URL is required.")
                    else if(s.feeds.size>=MAX_FEEDS && editingFeed==null)feedError=s.tr("Maximal 25 Quellen.","Maximum 25 sources.")
                    else {
                        val saved=newFeed.copy(name=newFeed.name.trim().ifBlank{Uri.parse(url).host ?: "RSS"},url=url)
                        val selected=editingFeed
                        val feeds=if(selected==null) s.feeds+saved else s.feeds.mapIndexed{i,f->if(i==selected)saved else f}
                        onChange(s.copy(feeds=feeds))
                        newFeed=Feed("","");editingFeed=null;feedError=""
                    }
                }) {Text(if(editingFeed==null)s.tr("Feed hinzufügen","Add feed") else s.tr("Änderung übernehmen","Apply change"))}
                if(pendingFeed)TextButton(onClick={newFeed=Feed("","");editingFeed=null;feedError=""}){Text(s.tr("Bearbeiten abbrechen","Cancel edit"))}
                HorizontalDivider()
                ListHeightControl(s,s.tr("Höhe der Nachrichtenliste","News list height"),s.newsListHeight){onChange(s.copy(newsListHeight=it))}
                HorizontalDivider()
                Text(s.tr("Abonnements importieren / exportieren","Import / export subscriptions"),fontWeight=FontWeight.SemiBold)
                Text(s.tr("JSON und CSV enthalten Namen, URLs, Suchbegriffe, Ausschlussbegriffe und Artikelanzahl. Import ersetzt nach Bestätigung nur die bisherigen Nachrichtenquellen. Die Datei ist unverschlüsselt; private Feed-Adressen können Zugangsschlüssel enthalten. Änderungen vor Import/Export speichern.","JSON and CSV include names, URLs, keywords, exclusions and article limits. Confirm import to replace only existing news sources. The file is unencrypted; private feed URLs may contain access tokens. Save changes before importing or exporting."),style=MaterialTheme.typography.bodySmall)
                ListBackupControls(s,BackupKind.NEWS,onExport,onImport,enabled=!pendingFeed)
            }
            if(section==SettingsSection.MAIL)Panel(s.tr("E-Mail-Konten (IMAP)","Email accounts (IMAP)"),info=s.tr(
                "Bis zu 10 Konten. Nur IMAP mit TLS (meist Port 993). Konten werden sofort separat verschlüsselt gespeichert. Manche Anbieter benötigen ein App-Passwort. OAuth2, Versand und unverschlüsselte Verbindungen werden nicht unterstützt.",
                "Up to 10 accounts. IMAP over TLS only (usually port 993). Accounts are encrypted separately when saved. Some providers require an app password. OAuth2, sending email and unencrypted connections are not supported.")){
                MailSettings(s,accounts,mailStoreFailed,mailRepo,onSaveAccounts)
                HorizontalDivider()
                ListHeightControl(s,s.tr("Höhe der E-Mail-Liste","Email list height"),s.mailListHeight){onChange(s.copy(mailListHeight=it))}
            }
            if(section==SettingsSection.ABOUT)Panel(s.tr("Über die App","About")){
                var showNotices by remember { mutableStateOf(false) }
                TextButton(onClick={showNotices=true}) { Text(s.tr("Datenschutz und Hinweise","Privacy and notices")) }
                if(showNotices) Welcome(s) { showNotices=false }
                Text("DailCo ${BuildConfig.VERSION_NAME}",style=MaterialTheme.typography.titleLarge,fontWeight=FontWeight.Bold)
                Text(s.tr(ABOUT_DESCRIPTION_DE,ABOUT_DESCRIPTION_EN))
                PrivacyCard(s,onClearCache)
                HorizontalDivider()
                AppLicenseInfo(s)
                HorizontalDivider()
                Text(s.tr("Projektkontakt","Project contact"),fontWeight=FontWeight.SemiBold)
                Text(PROJECT_EMAIL)
                Text(s.tr("Projekt auf GitHub","Project on GitHub"),fontWeight=FontWeight.SemiBold)
                ProjectLink(s.tr("Quellcode und Repository","Source and repository"),PROJECT_URL,s.language)
                ProjectLink(s.tr("Projektdokumentation","Project documentation"),projectDocumentation(s.language),s.language)
                ProjectLink(s.tr("Versionshistorie (Changelog)","Version history (changelog)"),"$PROJECT_URL/blob/main/CHANGELOG.md",s.language)
                ProjectLink(s.tr("Rückmeldungen und Fehlerberichte","Feedback and bug reports"),"$PROJECT_URL/issues",s.language)
                Text(s.tr("Bitte keine persönlichen Daten oder Zugangsdaten in Fehlermeldungen veröffentlichen.","Do not publish personal information or credentials in issue reports."),style=MaterialTheme.typography.bodySmall)
                HorizontalDivider()
                Text(s.tr("Versionsänderungen","Changelog"),fontWeight=FontWeight.SemiBold)
                Text("0.9.6",fontWeight=FontWeight.SemiBold)
                Text(s.tr("Kategorienavigation und Suche in der Einkaufsliste, animierte Wettersymbole, Tageswechsel im Stundenverlauf, neue Wochenansicht, Pendlerbewertung und Startdialog.","Shopping category navigation and search, animated weather icons, hourly date changes, a new weekly chart, commute ratings and a welcome dialog."))
                Text("0.9.5",fontWeight=FontWeight.SemiBold)
                Text(s.tr("Wetter-Zwischenspeicher, Abrufpause, manuelle Grundeinstellung und Serverinformationen zu Open-Meteo-Abrufen.","Weather cache, request cooldown, manual refresh default and Open-Meteo response metadata."))
                Text("0.9.4",fontWeight=FontWeight.SemiBold)
                Text(s.tr("Datenschutz, geschützter lokaler Speicher, Cache-Verwaltung, Abrufstatistik, Wetterstandorte löschen und neue Einkaufsartikel direkt markieren.","Privacy, encrypted local storage, cache management, usage statistics, removing weather locations and marking new shopping items."))
                Text("0.9.3",fontWeight=FontWeight.SemiBold)
                Text(s.tr("Einkaufsmengen, Anlegen aus der Suche, Nacht-Wettersymbole, Nachrichten-Lesemodus, E-Mail-Lesestatus und Quellenangaben.","Shopping quantities, create from search, night weather icons, news reader, email read status and source attribution."))
                Text("0.9.2",fontWeight=FontWeight.SemiBold)
                Text(s.tr("Projektlizenz GPL v3, offline lesbarer Lizenztext und Dokumentation der Drittanbieterkomponenten.","GPL v3 project licence, offline licence text and documentation of third-party components."))
                Text("0.9.1",fontWeight=FontWeight.SemiBold)
                Text(s.tr("GitHub-Projektinformationen; Nachrichtenquellen als CSV/JSON; Fahrt-Smiley mit persönlichen Wetterbedingungen; einstellbare Nachrichten- und E-Mail-Listen; übersichtlichere Kalender- und Pendleranzeige.","GitHub project information; CSV/JSON news subscriptions; commute smiley with personal weather preferences; adjustable news and email lists; clearer calendar and commute displays."))
                Text("0.9.0",fontWeight=FontWeight.SemiBold)
                Text(s.tr("Universelle Kalenderquellen, direkter iCal-Abruf, kompakte Kachelzusammenfassungen, einstellbares Scrollen und Einkaufslistenhöhe, direktes Löschen von Aufgaben, 36-Stunden-Wetter und ausführliche App-Informationen.",
                    "Universal calendar sources, direct iCal retrieval, compact tile summaries, configurable scrolling and shopping list height, direct task deletion, 36-hour weather and extended app information."))
                Text("0.8.0",fontWeight=FontWeight.SemiBold)
                Text(s.tr("Kachelfarben und Schalter, Suche in Listen, Notizen, zweiter Wetterort, Tagesverlauf und Resttagesrisiko, Pendler-Symbole, Nachrichten mit Datum und Sortierung, Bitcoin-Graph mit Werten, Kalendertermine, verschlüsselte Komplettsicherung.","Tile colors and toggles, list search, notes, second weather location, hourly forecast and remaining-day precipitation, commute icons, news dates and sorting, Bitcoin chart values, calendar event creation, encrypted full backup."))
                HorizontalDivider()
                Text("0.7.1 · "+s.tr("CSV-Import und -Export für Listen.","CSV import and export for lists."))
                Text("0.7.0 · "+s.tr("Einkaufskategorien, Sortierung, separate Sicherungen, Kalendervorschau.","Shopping categories, sorting, separate backups, calendar preview."))
                Text("0.6.0 · "+s.tr("Eigene Farben, Einkaufsliste, Pendler-Fahrtdauer.","Custom colors, shopping list, commute duration."))
            }
            if(section==SettingsSection.BACKUP)Panel(s.tr("Datensicherung","Backup"),info=s.tr("Eine versionierte JSON-Datei sichert Dashboard-Einstellungen, RSS-Listen inklusive Artikellimits, Kalenderzuordnungen, Aktualisierungsintervalle, Farben, To-do- und Einkaufsliste sowie Notizen. Persönliche Daten geschützt aufbewahren. E-Mail-Konten, Passwörter, E-Mails, externe Kalenderdaten und Android-Berechtigungen sind nicht enthalten. Private iCal-Abonnementlinks sind nur in der verschlüsselten Komplettsicherung enthalten. E-Mail-Konten und vorhandene iCal-Abonnements bleiben beim normalen JSON-Import unverändert.","A versioned JSON file stores dashboard settings, feeds including article limits, calendar mappings, refresh intervals, colors, tasks, shopping list and notes. Keep it private. Email accounts, passwords, messages, external calendar data and Android permissions are not included. Private iCal subscription URLs are included only in encrypted full backups. Email accounts and existing iCal subscriptions are unchanged on ordinary JSON import.")){


                OutlinedButton(onClick={onExport(BackupKind.ALL,BackupFormat.JSON)},modifier=Modifier.fillMaxWidth()){Text(s.tr("Einstellungen exportieren","Export settings"))}
                OutlinedButton(onClick={onImport(BackupKind.ALL,BackupFormat.JSON)},modifier=Modifier.fillMaxWidth()){Text(s.tr("Sicherung importieren","Import backup"))}
                HorizontalDivider()
                Row(verticalAlignment=Alignment.CenterVertically){
                    Text(s.tr("Verschlüsselte Komplettsicherung","Encrypted full backup"),Modifier.weight(1f),fontWeight=FontWeight.SemiBold)
                    InfoButton(s.tr("Komplettsicherung","Full backup"),s.tr("Enthält Einstellungen, Listen, Notizen und IMAP-Konten samt Passwörtern. AES-256-GCM; eigenes Sicherungspasswort erforderlich. E-Mails und externe Kalenderdaten werden nicht gesichert. Normale JSON-Dateien enthalten keine IMAP-Zugangsdaten oder privaten iCal-Links; RSS-Adressen können Zugriffsschlüssel enthalten.","Includes settings, lists, notes and IMAP accounts with passwords. AES-256-GCM; separate backup password required. Messages and external calendar data are excluded. Regular JSON excludes IMAP credentials and private iCal links; RSS URLs may contain access tokens."))
                }
                OutlinedButton(onClick={onExport(BackupKind.ALL,BackupFormat.ENCRYPTED)},modifier=Modifier.fillMaxWidth()){Text(s.tr("Komplettsicherung exportieren","Export full backup"))}
                OutlinedButton(onClick={onImport(BackupKind.ALL,BackupFormat.ENCRYPTED)},modifier=Modifier.fillMaxWidth()){Text(s.tr("Komplettsicherung importieren","Import full backup"))}

                HorizontalDivider()
                Row(verticalAlignment=Alignment.CenterVertically){
                    Text(s.tr("Einkaufsliste","Shopping list"),Modifier.weight(1f),fontWeight=FontWeight.SemiBold)
                    InfoButton(s.tr("Einkaufsliste","Shopping list"),s.tr(
                        "CSV: in LibreOffice Calc öffnen, UTF-8 und Semikolon wählen, Artikel- und Kategorie-Spalten als Text importieren, Formeln nicht auswerten. Kopfzeile beibehalten, Priorität Ja/Nein. Neue Kategorien werden angelegt; vorhandene Kategorien und A–Z bleiben erhalten. JSON sichert zusätzlich leere Kategorien und Sortierung für ein anderes Gerät. Beide Formate ersetzen nur die Einträge dieser Liste nach Bestätigung.",
                        "CSV: open in LibreOffice Calc, select UTF-8 and semicolon, import item and category columns as text, do not evaluate formulas. Keep the header and use Yes/No for priority. New categories are created; existing categories and A–Z are retained. JSON also backs up empty categories and sorting for another device. Both formats replace this list's entries only, after confirmation."))
                }
                ListBackupControls(s,BackupKind.SHOPPING,onExport,onImport)
                HorizontalDivider()
                Text(s.tr("To-do-Liste","To-do list"),fontWeight=FontWeight.SemiBold)
                ListBackupControls(s,BackupKind.TODO,onExport,onImport)
            }
        }
        Surface(color=MaterialTheme.colorScheme.surface,shadowElevation=4.dp){
            Button(onClick=onSave,enabled=!pendingFeed,modifier=Modifier.fillMaxWidth().padding(16.dp)){Text(s.tr("Speichern und zurück","Save and return"))}
        }
    }
}
@Composable private fun ListBackupControls(s:Settings,kind:BackupKind,onExport:(BackupKind,BackupFormat)->Unit,onImport:(BackupKind,BackupFormat)->Unit,enabled:Boolean=true) {
    for(format in listOf(BackupFormat.CSV,BackupFormat.JSON)){
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
            OutlinedButton(enabled=enabled,onClick={onExport(kind,format)},modifier=Modifier.weight(1f)){Text(format.name+" "+s.tr("exportieren","export"))}
            OutlinedButton(enabled=enabled,onClick={onImport(kind,format)},modifier=Modifier.weight(1f)){Text(format.name+" "+s.tr("importieren","import"))}
        }
    }
}
@Composable private fun ListHeightControl(s:Settings,label:String,height:Int,onChange:(Int)->Unit) {
    Text("$label · $height dp",fontWeight=FontWeight.SemiBold)
    Slider(value=shoppingHeightOptions.indexOf(height).coerceAtLeast(0).toFloat(),
        onValueChange={onChange(shoppingHeightOptions[it.roundToInt().coerceIn(shoppingHeightOptions.indices)])},
        valueRange=0f..shoppingHeightOptions.lastIndex.toFloat(),steps=shoppingHeightOptions.size-2)
    Text(s.tr("Maximale Höhe des unabhängig scrollbaren Bereichs.","Maximum height of the independently scrollable area."),style=MaterialTheme.typography.bodySmall)
}

@Composable private fun CommuteStatusIcon(s:Settings,status:CommuteSuitability){
    val label=when(status){
        CommuteSuitability.MATCH->s.tr("Wetter entspricht den Wunschbedingungen","Weather matches preferred conditions")
        CommuteSuitability.NO_MATCH->s.tr("Wetter entspricht nicht den Wunschbedingungen","Weather does not match preferred conditions")
        CommuteSuitability.UNKNOWN->s.tr("Bewertung nicht verfügbar","Rating unavailable")
    }
    if (status == CommuteSuitability.UNKNOWN) {
        Text("?",fontSize=30.sp,modifier=Modifier.semantics{contentDescription=label},color=MaterialTheme.colorScheme.onSurfaceVariant)
    } else {
        CommuteFace(status == CommuteSuitability.MATCH, label)
    }
}

@Composable private fun DurationField(s:Settings,label:String,minutes:Int,onChange:(Int)->Unit) {
    OutlinedTextField(if(minutes==0)"" else minutes.toString(),
        {raw->onChange(raw.filter{it in '0'..'9'}.take(3).toIntOrNull() ?: 0)},
        label={Text(label)},singleLine=true,modifier=Modifier.fillMaxWidth(),
        keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number),
        supportingText={Text(s.tr("1–180 Minuten","1–180 minutes"))},isError=!validCommuteDuration(minutes))
}
@Composable private fun CheckRow(label:String,checked:Boolean,weather:CommuteWeather?=null,onChange:(Boolean)->Unit) {
    Row(verticalAlignment=Alignment.CenterVertically,modifier=Modifier.fillMaxWidth()){
        Checkbox(checked=checked,onCheckedChange=onChange)
        if (weather != null) {
            WeatherIcon(weather.iconCode, daylight = true, size = 21.dp)
            Spacer(Modifier.width(6.dp))
        }
        Text(label,Modifier.weight(1f),style=MaterialTheme.typography.bodyMedium)
    }
}
@Composable private fun ChoiceRow(options:List<Pair<String,String>>,current:String,select:(String)->Unit) {
    Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
        options.forEach{(key,label)->FilterChip(selected=current==key,onClick={select(key)},label={Text(label)})}
    }
}
private fun <T> move(list:List<T>,from:Int,to:Int):List<T> = list.toMutableList().apply{val item=removeAt(from);add(to,item)}
private fun <T> toggle(list:List<T>,value:T,enabled:Boolean):List<T> = if(enabled)(list+value).distinct() else list-value

private suspend fun waitForRefresh(minutes:Int):Boolean {
    if(minutes==0)return false
    delay(minutes*60_000L)
    return true
}

@Composable
private fun IntervalPicker(s:Settings,label:String,minutes:Int,options:List<Int> = refreshOptions,onSelect:(Int)->Unit) {
    var expanded by remember { mutableStateOf(false) }
    fun display(n:Int)=if(n==0)s.tr("Beim Öffnen / manuell","On open / manual") else if(n>=60) s.tr("${n/60} Std.","${n/60} h") else "$n min"
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
        Text(label,Modifier.weight(1f),style=MaterialTheme.typography.bodyMedium)
        Box {
            OutlinedButton(onClick={expanded=true}) { Text(display(minutes)+" ▾") }
            DropdownMenu(expanded=expanded,onDismissRequest={expanded=false}) {
                options.forEach { n ->
                    DropdownMenuItem(text={Text(display(n))},onClick={expanded=false;onSelect(n)})
                }
            }
        }
    }
}

@Composable
private fun FeedLimitPicker(s:Settings,limit:Int,enabled:Boolean=true,onSelect:(Int)->Unit) {
    var expanded by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
        Text(s.tr("Max. Nachrichten","Max. articles"),Modifier.weight(1f),style=MaterialTheme.typography.bodyMedium)
        Box {
            OutlinedButton(enabled=enabled,onClick={expanded=true}){Text("$limit ▾")}
            DropdownMenu(expanded=expanded,onDismissRequest={expanded=false},modifier=Modifier.heightIn(max=300.dp)) {
                (1..MAX_FEED_LIMIT).forEach { n ->
                    DropdownMenuItem(text={Text(n.toString())},onClick={expanded=false;onSelect(n)})
                }
            }
        }
    }
}

@Composable
private fun CommuteDayPicker(s:Settings,offset:Int,onSelect:(Int)->Unit) {
    val labels=listOf(s.tr("Heute","Today"),s.tr("Morgen","Tomorrow"),s.tr("Übermorgen","In 2 days"),s.tr("In 3 Tagen","In 3 days"))
    for(row in 0..1) {
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            for(i in (row*2)..(row*2+1)) {
                FilterChip(selected=offset==i,onClick={onSelect(i)},label={Text(labels[i])},modifier=Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun WeatherCardContent(s:Settings,location:Location?,forecast:Load<Cached<Weather>>,now:ZonedDateTime,
                               onWeekly:(Boolean)->Unit,onHourly:(Boolean)->Unit,onSettings:()->Unit,active:Boolean=true){
    if(location==null){
        EmptyAction(s.tr("Noch kein Wetterstandort gewählt.","No weather location selected."),s.tr("Ort auswählen","Select location"),onSettings)
        return
    }
    WeatherMotion(active && forecast.data != null) {
        Text(location.name,style=MaterialTheme.typography.labelLarge)
        Status(forecast,s)
        forecast.data?.let{data->
            val w=data.data
            val today=w.localDate(now.toInstant())
            val d=w.dayOn(today)
            val remaining=w.remainingRain(now.toInstant())
            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                WeatherIcon(w.code,w.isDayAt(w.observedAt ?: now.withZoneSameInstant(w.zone).toLocalDateTime()),48.dp,weatherDescription(w.code,s))
                Text("${number(w.now)} °C",style=MaterialTheme.typography.displaySmall,fontWeight=FontWeight.SemiBold)
            }
            Text(weatherDescription(w.code,s)+(if(d!=null)" · ${number(d.low)} – ${number(d.high)} °C" else ""))
            Text(s.tr("Regen","Rain")+" "+risk(remaining.maxRain)+if(!remaining.complete)s.tr(" (unvollständig)"," (incomplete)") else "")
            Text(s.tr("Wind","Wind")+" ${number(w.wind)} km/h")
            HorizontalDivider()
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(12.dp)){
                Column(Modifier.weight(1f)){
                    SunHorizonLabel(rising = true, label = s.tr("Sonnenaufgang", "Sunrise"))
                    Text(d?.sunrise?.format(DateTimeFormatter.ofPattern("HH:mm")) ?: "—",style=MaterialTheme.typography.titleLarge,fontWeight=FontWeight.Bold)
                }
                Column(Modifier.weight(1f)){
                    SunHorizonLabel(rising = false, label = s.tr("Sonnenuntergang", "Sunset"))
                    Text(d?.sunset?.format(DateTimeFormatter.ofPattern("HH:mm")) ?: "—",style=MaterialTheme.typography.titleLarge,fontWeight=FontWeight.Bold)
                }
            }
            Text(s.tr("Aktuelles Wetter (Ortszeit): ","Current weather (local time): ")+(w.observedAt?.format(DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm")) ?: "—"),style=MaterialTheme.typography.labelSmall)
            HorizontalDivider()
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
                Text(s.tr("Nächste 36 Stunden","Next 36 hours"),Modifier.weight(1f),style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.SemiBold)
                Switch(checked=s.showHourlyForecast,onCheckedChange=onHourly,modifier=Modifier.semantics{contentDescription=s.tr("36-Stunden-Verlauf anzeigen","Show 36-hour forecast")})
            }
            if(s.showHourlyForecast){
                val hours=w.upcomingHours(now.toInstant())
                if(hours.isEmpty())Text(s.tr("Keine Stundendaten","No hourly data"))
                else {
                    val hourlyState = rememberLazyListState()
                    val dayFormat = remember(s.language) { DateTimeFormatter.ofPattern("EEE dd.MM.", s.locale()) }
                    val hourFormat = remember(s.language) { DateTimeFormatter.ofPattern("HH:mm", s.locale()) }
                    val firstHour = hours[hourlyState.firstVisibleItemIndex.coerceAtMost(hours.lastIndex)]
                    Text(firstHour.time.format(dayFormat), style=MaterialTheme.typography.titleSmall)
                    val divider = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                    LazyRow(Modifier.forecastBoundary(), state=hourlyState) {
                        itemsIndexed(hours) { index, hour ->
                            val newDay = index > 0 && hours[index - 1].time.toLocalDate() != hour.time.toLocalDate()
                            val cell = Modifier.width(81.dp).drawBehind {
                                if (newDay) {
                                    val x = if (layoutDirection == androidx.compose.ui.unit.LayoutDirection.Ltr) 0f else size.width
                                    drawLine(divider, Offset(x, 0f), Offset(x, size.height), 1.5.dp.toPx())
                                }
                            }.padding(horizontal=3.dp, vertical=4.dp)
                            Column(cell,horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(3.dp)){
                                Text(hour.time.format(hourFormat),style=MaterialTheme.typography.labelMedium,fontWeight=FontWeight.Bold)
                                WeatherIcon(hour.code,w.isDayAt(hour.time),30.dp,weatherDescription(hour.code,s))
                                Text("${number(hour.temp)} °C",style=MaterialTheme.typography.bodyMedium)
                                Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(3.dp)) {
                                    RainProbabilityIcon(s.tr("Regenwahrscheinlichkeit","Rain probability"))
                                    Text(risk(hour.rain),style=MaterialTheme.typography.labelSmall)
                                }
                                Text("${number(hour.wind)} km/h",style=MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
            HorizontalDivider()
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
                Text(s.tr("7-Tage-Vorhersage","7-day forecast"),Modifier.weight(1f),style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.SemiBold)
                Switch(checked=s.showWeeklyForecast,onCheckedChange=onWeekly,modifier=Modifier.semantics{contentDescription=s.tr("7-Tage-Vorhersage anzeigen","Show 7-day forecast")})
            }
            if(s.showWeeklyForecast)WeeklyForecast(w,today,s)
            DataStamp(data,s,"Open-Meteo")
        }
    }
}

@Composable
private fun NewsList(s:Settings,rows:List<Article>,onOpen:(Article)->Unit) {
    val groups=remember(s.feeds,rows,s.newsNewestFirst){if(s.newsNewestFirst)listOf("" to rows.sortedByDescending{it.published ?: Long.MIN_VALUE}) else groupedNews(s.feeds,rows)}
    val listState=rememberLazyListState()
    Box(Modifier.fillMaxWidth()) {
        LazyColumn(state=listState,modifier=Modifier.fillMaxWidth().heightIn(max=s.newsListHeight.dp).padding(end=9.dp).nestedScroll(ShoppingScrollBoundary)){
            groups.forEachIndexed{groupIndex,(source,articles)->
                if(!s.newsNewestFirst)item(key="provider-$groupIndex-$source"){
                    Column(Modifier.fillMaxWidth().padding(top=if(groupIndex>0)12.dp else 0.dp,bottom=3.dp)){
                        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
                            Text(source.ifBlank{s.tr("Unbekannte Quelle","Unknown source")},Modifier.weight(1f),
                                style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.Bold)
                            Text(articles.size.toString(),style=MaterialTheme.typography.labelMedium,color=MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        HorizontalDivider(thickness=2.dp,color=MaterialTheme.colorScheme.primary)
                    }
                }
                articles.forEachIndexed{index,article->
                    item(key="article-$groupIndex-$index-${article.link}"){
                        Column(Modifier.fillMaxWidth().padding(vertical=6.dp),verticalArrangement=Arrangement.spacedBy(4.dp)){
                            if(index>0)HorizontalDivider()
                            val date=article.published?.let{Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm",s.locale()))}
                                ?: s.tr("Datum unbekannt","Unknown date")
                            Text((if(s.newsNewestFirst)article.source+" · " else "")+date,style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(article.title,fontWeight=FontWeight.Medium)
                            if(article.link.isNotBlank())TextButton(onClick={onOpen(article)}){
                                Text(s.tr("Artikel lesen","Read article"))
                            }
                        }
                    }
                }
            }
        }
        TileScrollIndicator(listState)
    }
}
