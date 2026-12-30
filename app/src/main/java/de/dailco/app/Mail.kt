package de.dailco.app

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.text.Html
import com.sun.mail.imap.IMAPFolder
import org.json.JSONArray
import org.json.JSONObject
import java.security.KeyStore
import java.util.Properties
import java.util.UUID
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.mail.AuthenticationFailedException
import javax.mail.FetchProfile
import javax.mail.Folder
import javax.mail.Message
import javax.mail.Multipart
import javax.mail.Part
import javax.mail.Session
import javax.mail.UIDFolder
import javax.mail.Flags
import javax.net.ssl.SSLException

// No generated toString with credentials; only password-encrypted full backups include accounts.
class MailAccount(
    val id: String,
    val label: String,
    val host: String,
    val port: Int,
    val username: String,
    val password: String
) {
    fun valid(): Boolean = validMailAccount(label,host,port,username,password)
}

internal fun validMailAccount(label: String, host: String, port: Int, username: String, password: String): Boolean =
    label.isNotBlank() && label.length <= 80 && host.length in 1..253 &&
        host.split('.').all { it.matches(Regex("[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?")) } &&
        port in 1..65535 && username.isNotBlank() && username.length <= 254 &&
        username.none { it.isISOControl() } && password.isNotEmpty() && password.length <= 1024 &&
        password.none { it.isISOControl() }

/** Encrypted separately from Settings; key is non-exportable and managed by Android Keystore. */
class MailAccountStore(context: Context) {
    private val pref = context.getSharedPreferences("private_mail_accounts", Context.MODE_PRIVATE)
    private val alias = "de.dailco.app.mail.accounts.v1"
    private fun key(create: Boolean): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getKey(alias,null) as? SecretKey)?.let { return it }
        check(create) { "Keystore key missing" }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore").run {
            init(KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256).build())
            generateKey()
        }
    }
    fun read(): List<MailAccount> {
        val encrypted = pref.getString("accounts",null) ?: return emptyList()
        val iv = Base64.decode(pref.getString("iv",null) ?: error("Missing IV"),Base64.NO_WRAP)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding").apply {
            init(Cipher.DECRYPT_MODE,key(false), GCMParameterSpec(128,iv))
        }
        val a = JSONArray(String(cipher.doFinal(Base64.decode(encrypted,Base64.NO_WRAP)),Charsets.UTF_8))
        require(a.length() <= 10)
        return List(a.length()) { i ->
            val j=a.getJSONObject(i)
            MailAccount(j.getString("id"),j.getString("label"),j.getString("host"),j.getInt("port"),j.getString("username"),j.getString("password")).also {
                require(UUID.fromString(it.id).toString()==it.id && it.valid())
            }
        }.also { accounts -> require(accounts.map { it.id }.distinct().size==accounts.size) }
    }
    fun write(accounts: List<MailAccount>) {
        require(accounts.size <= 10 && accounts.all { it.valid() } && accounts.map { it.id }.distinct().size == accounts.size)
        // Do not silently overwrite an existing encrypted store if its key cannot be read.
        val existing = pref.contains("accounts")
        val cipher = Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.ENCRYPT_MODE,key(!existing)) }
        val json = JSONArray(accounts.map {
            JSONObject().put("id",it.id).put("label",it.label).put("host",it.host)
                .put("port",it.port).put("username",it.username).put("password",it.password)
        }).toString()
        val data = Base64.encodeToString(cipher.doFinal(json.toByteArray(Charsets.UTF_8)),Base64.NO_WRAP)
        val iv = Base64.encodeToString(cipher.iv,Base64.NO_WRAP)
        check(pref.edit().putString("accounts",data).putString("iv",iv).commit())
    }
}

data class MailHeader(
    val uid: Long,
    val uidValidity: Long,
    val sender: String,
    val subject: String,
    val date: Long?,
    val unread: Boolean
)
enum class MailFailure { LOGIN, TLS, NETWORK, MESSAGE }
data class Inbox(val accountId: String, val unread: Int?, val messages: List<MailHeader>, val updated: Long)
data class InboxResult(val accountId: String, val inbox: Inbox? = null, val failure: MailFailure? = null)
data class MailStatusUpdate(val uid:Long,val uidValidity:Long,val unread:Boolean,val unreadCount:Int?)
internal fun sameMailIdentity(header:MailHeader,validity:Long,uid:Long):Boolean =
    uid>0&&validity>0&&header.uid==uid&&header.uidValidity==validity
internal fun applyMailStatus(inbox:Inbox,update:MailStatusUpdate):Inbox =
    if(inbox.messages.none{sameMailIdentity(it,update.uidValidity,update.uid)})inbox
    else inbox.copy(unread=update.unreadCount,messages=inbox.messages.map{
        if(sameMailIdentity(it,update.uidValidity,update.uid))it.copy(unread=update.unread) else it
    })
data class MailText(val text: String, val truncated: Boolean = false, val unavailable: Boolean = false)

internal fun mailFailure(e: Exception): MailFailure {
    // JavaMail often wraps SSL errors in MessagingException.nextException.
    val chain = generateSequence<Throwable>(e) { t ->
        (t as? javax.mail.MessagingException)?.nextException ?: t.cause
    }.take(12).toList()
    return when {
        chain.any { it is AuthenticationFailedException } -> MailFailure.LOGIN
        chain.any { it is SSLException || it is java.security.cert.CertificateException } -> MailFailure.TLS
        chain.any { it is javax.mail.MessageRemovedException } -> MailFailure.MESSAGE
        else -> MailFailure.NETWORK
    }
}

class MailRepository {
    private fun <T> withInbox(account: MailAccount, mode:Int=Folder.READ_ONLY, block: (IMAPFolder) -> T): T {
        require(account.valid())
        val props = Properties().apply {
            setProperty("mail.store.protocol","imaps")
            setProperty("mail.imaps.ssl.enable","true")
            setProperty("mail.imaps.ssl.checkserveridentity","true")
            setProperty("mail.imaps.ssl.protocols",if (android.os.Build.VERSION.SDK_INT >= 29) "TLSv1.2 TLSv1.3" else "TLSv1.2")
            setProperty("mail.imaps.connectiontimeout","8000")
            setProperty("mail.imaps.timeout","12000")
            setProperty("mail.imaps.writetimeout","12000")
            setProperty("mail.imaps.peek","true")
            setProperty("mail.imaps.auth.mechanisms","PLAIN LOGIN")
            setProperty("mail.debug","false")
        }
        val store = Session.getInstance(props).getStore("imaps")
        try {
            store.connect(account.host,account.port,account.username,account.password)
            val folder = store.getFolder("INBOX") as IMAPFolder
            try {
                folder.open(mode)
                return block(folder)
            } finally { if(folder.isOpen) try { folder.close(false) } catch (_:Exception) {} }
        } finally { if(store.isConnected) try { store.close() } catch (_:Exception) {} }
    }

    fun inbox(account: MailAccount): InboxResult = try {
        val inbox = withInbox(account) { folder ->
            val count = folder.messageCount
            val messages = if(count<=0) emptyArray<Message>() else folder.getMessages(maxOf(1,count-14),count)
            if(messages.isNotEmpty()) folder.fetch(messages,FetchProfile().apply {
                add(FetchProfile.Item.ENVELOPE); add(FetchProfile.Item.FLAGS); add(UIDFolder.FetchProfileItem.UID)
            })
            val validity = folder.uidValidity
            val headers = messages.mapNotNull { m ->
                val uid = folder.getUID(m)
                if(uid<=0L) null else MailHeader(uid,validity,
                    m.from?.joinToString(", ")?.take(250).orEmpty(), m.subject.orEmpty().take(500),
                    (m.receivedDate ?: m.sentDate)?.time, !m.isSet(Flags.Flag.SEEN))
            }.sortedWith(compareByDescending<MailHeader>{it.date ?: 0L}.thenByDescending{it.uid})
            Inbox(account.id,folder.unreadMessageCount.takeIf{it>=0},headers,System.currentTimeMillis())
        }
        InboxResult(account.id,inbox)
    } catch (e:Exception) { InboxResult(account.id,failure=mailFailure(e)) }

    // Only the explicit status button uses a writable inbox. Never expunge.
    fun setRead(account:MailAccount,header:MailHeader,read:Boolean):MailStatusUpdate = withInbox(account,Folder.READ_WRITE){folder->
        if(!sameMailIdentity(header,folder.uidValidity,header.uid))throw javax.mail.MessageRemovedException()
        val message=folder.getMessageByUID(header.uid) ?: throw javax.mail.MessageRemovedException()
        if(!sameMailIdentity(header,folder.uidValidity,folder.getUID(message)))throw javax.mail.MessageRemovedException()
        check(folder.mode==Folder.READ_WRITE&&folder.permanentFlags.contains(Flags.Flag.SEEN))
        message.setFlag(Flags.Flag.SEEN,read)
        MailStatusUpdate(header.uid,header.uidValidity,!message.isSet(Flags.Flag.SEEN),folder.unreadMessageCount.takeIf{it>=0})
    }

    fun message(account: MailAccount, header: MailHeader): MailText = withInbox(account) { folder ->
        if(folder.uidValidity != header.uidValidity) throw javax.mail.MessageRemovedException()
        val m=folder.getMessageByUID(header.uid) ?: throw javax.mail.MessageRemovedException()
        // Bound total MIME size before downloading anything except headers.
        if(m.size !in 0..2_000_000) MailText("",unavailable=true)
        else extractText(m,0) ?: MailText("",unavailable=true)
    }

    private fun extractText(part: Part, depth: Int): MailText? {
        if(depth>8 || Part.ATTACHMENT.equals(part.disposition,true) || !part.fileName.isNullOrBlank()) return null
        if(part.isMimeType("text/plain") || part.isMimeType("text/html")) {
            val value=part.content as? String ?: return null
            val bounded=value.take(48_000)
            val text=if(part.isMimeType("text/html")) Html.fromHtml(bounded,Html.FROM_HTML_MODE_LEGACY).toString() else bounded
            return MailText(text,value.length>bounded.length)
        }
        if(part.isMimeType("multipart/*")) {
            val multipart=part.content as? Multipart ?: return null
            val children=(0 until minOf(multipart.count,40)).map{multipart.getBodyPart(it)}
            // Prefer plain text in multipart/alternative; do not open attachments or nested messages.
            return children.sortedBy{if(it.isMimeType("text/plain")) 0 else if(it.isMimeType("text/html")) 2 else 1}
                .firstNotNullOfOrNull { extractText(it,depth+1) }
        }
        return null
    }
}
