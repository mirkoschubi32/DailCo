package de.dailco.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import android.content.Intent
import android.net.Uri
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.InetAddress
import java.util.Locale

// Reject obvious local/non-public addresses (including redirected hosts).
// DNS preflight is best-effort; the network stack performs its own resolution.
internal fun publicArticleHost(host:String):Boolean = runCatching {
    val addresses=InetAddress.getAllByName(host)
    addresses.isNotEmpty()&&addresses.all{a->
        val b=a.address
        !a.isAnyLocalAddress&&!a.isLoopbackAddress&&!a.isLinkLocalAddress&&!a.isSiteLocalAddress&&!a.isMulticastAddress&&
            !(b.size==16&&((b[0].toInt() and 0xfe)==0xfc))&&
            !(b.size==4&&((b[0].toInt() and 255)==0 || ((b[0].toInt() and 255)==100&&(b[1].toInt() and 0xc0)==64)))
    }
}.getOrDefault(false)

internal data class ArticleText(val text:String,val truncated:Boolean)
private val articleTag=Regex("""(?is)<!--.*?-->|<(/?)([a-z][a-z0-9:-]*)(?=[\s/>])(?:[^'"<>]++|"[^"]*"|'[^']*')*+>""")
private val articleRawBlock=Regex("""(?is)<(script|style|template|noscript|iframe|textarea)\b[^>]*>.*?</\1\s*>""")
private val articleEntity=Regex("""&(#x[0-9a-fA-F]{1,6}|#[0-9]{1,7}|[a-zA-Z]{2,12});""")
private val blockedArticleTags=setOf("script","style","noscript","template","aside","nav","header","footer","form","figure","svg","iframe","video","audio","button","dialog","object")
private val voidArticleTags=setOf("area","base","br","col","embed","hr","img","input","link","meta","param","source","track","wbr")
private val articleHidden=Regex("""(?i)\bhidden(?:\s|=|/?>)|aria-hidden\s*=\s*["']?true|display\s*:\s*none|visibility\s*:\s*hidden|(?:class|id)\s*=\s*["'][^"']*(?:paywall|subscriber-only|subscription-required|cookie-banner|advertisement)[^"']*["']""")
private val accessGate=Regex("""(?i)(?:class|id)\s*=\s*["'][^"']*(?:paywall|subscriber-only|subscription-required)[^"']*["']|(?:class|id)\s*=\s*(?:paywall|subscriber-only|subscription-required)\b|["']isAccessibleForFree["']\s*:\s*(?:false|["']false["'])""")
private val entities=mapOf("amp" to "&","lt" to "<","gt" to ">","quot" to "\"","apos" to "'","nbsp" to " ","hellip" to "…","ndash" to "–","mdash" to "—","laquo" to "«","raquo" to "»","ldquo" to "“","rdquo" to "”","lsquo" to "‘","rsquo" to "’","auml" to "ä","ouml" to "ö","uuml" to "ü","Auml" to "Ä","Ouml" to "Ö","Uuml" to "Ü","szlig" to "ß","euro" to "€")
private fun decodeArticleEntities(text:String)=articleEntity.replace(text){m->
    val key=m.groupValues[1]
    if(key.startsWith("#")){
        val number=if(key.startsWith("#x",true))key.substring(2).toIntOrNull(16) else key.substring(1).toIntOrNull()
        if(number!=null&&number in 32..0x10ffff&&number !in 0xd800..0xdfff)String(Character.toChars(number)) else " "
    }else entities[key] ?: m.value
}

/** Conservative text-only reader: only semantic article/main areas and paragraphs.
 * No script, metadata article bodies, images, forms or known access gates. */
internal fun extractArticleText(html:String):ArticleText?{
    if(html.length>2_000_000||accessGate.containsMatchIn(html))return null
    data class Tag(val name:String,val blocked:Boolean)
    val stack=mutableListOf<Tag>()
    val paragraphs=mutableListOf<String>()
    var last=0
    var buffer=StringBuilder()
    var total=0
    var truncated=false
    fun active()=stack.any{it.name=="article"||it.name=="main"}&&stack.none{it.blocked}&&stack.any{it.name=="p"||it.name in setOf("h2","h3","h4","blockquote","li")}
    fun flush(){
        val clean=decodeArticleEntities(buffer.toString()).replace(Regex("""[\s\u00a0]+""")," ").trim()
        buffer=StringBuilder()
        if(clean.isEmpty())return
        val room=48_000-total
        if(room<=0){truncated=true;return}
        paragraphs.add(clean.take(room));total+=minOf(clean.length,room)+2
        if(clean.length>room)truncated=true
    }
    val visibleHtml=articleRawBlock.replace(html,"")
    for(m in articleTag.findAll(visibleHtml)){
        if(active())buffer.append(visibleHtml.substring(last,m.range.first))
        last=m.range.last+1
        val tag=m.groupValues[2].lowercase(Locale.ROOT)
        if(tag.isEmpty())continue
        val close=m.groupValues[1]=="/"
        if(close){
            if(tag in setOf("p","h2","h3","h4","blockquote","li","article","main"))flush()
            val n=stack.indexOfLast{it.name==tag}
            if(n>=0)while(stack.size>n)stack.removeAt(stack.lastIndex)
        }else{
            if(tag=="p"&&stack.lastOrNull()?.name=="p"){flush();stack.removeAt(stack.lastIndex)}
            if(tag=="br"&&active())buffer.append(' ')
            if(tag !in voidArticleTags&&!m.value.endsWith("/>")){
                if(stack.size>=128)return null
                stack.add(Tag(tag,tag in blockedArticleTags||articleHidden.containsMatchIn(m.value)))
            }
        }
        if(truncated)break
    }
    flush()
    val text=paragraphs.joinToString("\n\n")
    // Short previews and pages without recognizable article text fall back to the browser.
    return text.takeIf{it.length>=160&&paragraphs.size>=2}?.let{ArticleText(it,truncated)}
}

@Composable
internal fun NewsReader(s:Settings,article:Article,onDismiss:()->Unit){
    var body by remember(article.link){mutableStateOf<ArticleText?>(null)}
    var loading by remember(article.link){mutableStateOf(true)}
    var browserFailed by remember(article.link){mutableStateOf(false)}
    val context=LocalContext.current
    LaunchedEffect(article.link){
        try{
            body=withContext(Dispatchers.IO){
                extractArticleText(Net.get(article.link,articleHtml=true))
            }
        }catch(e:CancellationException){throw e}
        catch(_:Exception){body=null}
        finally{loading=false}
    }
    AlertDialog(onDismissRequest=onDismiss,title={Text(article.title,maxLines=3,overflow=androidx.compose.ui.text.style.TextOverflow.Ellipsis)},
        text={Column(Modifier.fillMaxWidth().heightIn(max=460.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(10.dp)){
            Text(article.source,style=MaterialTheme.typography.labelMedium,color=MaterialTheme.colorScheme.primary)
            HorizontalDivider()
            if(loading)LinearProgressIndicator(Modifier.fillMaxWidth())
            else if(body==null)Text(s.tr("Kein lesbarer Artikeltext verfügbar. Bitte den Originalartikel im Browser öffnen.","No readable article text available. Please open the original article in your browser."))
            else body?.let{
                SelectionContainer{Text(it.text)}
                if(it.truncated)Text(s.tr("Textvorschau gekürzt.","Text preview truncated."),style=MaterialTheme.typography.labelSmall)
            }
            if(browserFailed)Text(s.tr("Kein Browser verfügbar.","No browser available."),color=MaterialTheme.colorScheme.error)
        }},
        confirmButton={TextButton(enabled=validHttps(article.link),onClick={
            browserFailed=runCatching{context.startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(article.link)))}.isFailure
        }){Text(s.tr("Im Browser öffnen ↗","Open in browser ↗"))}},
        dismissButton={TextButton(onClick=onDismiss){Text(s.tr("Schließen","Close"))}})
}
