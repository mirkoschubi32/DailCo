package de.dailco.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import org.json.JSONObject
import java.security.SecureRandom
import java.util.Base64
import java.util.UUID
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

internal const val MAX_BACKUP_BYTES=12_000_000
private const val ITERATIONS=600_000
private const val FORMAT="DailCo-encrypted"
private val aad="DailCo-encrypted/v1".toByteArray(Charsets.UTF_8)
private val rng=SecureRandom()

// Only the authenticated, encrypted envelope is ever written to a document.
internal class FullBackup(val settings:Settings,val accounts:List<MailAccount>)
private fun key(password:CharArray,salt:ByteArray):ByteArray {
    val spec=PBEKeySpec(password,salt,ITERATIONS,256)
    return try{SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded}
    finally{spec.clearPassword()}
}
internal fun encryptFullBackup(settings:Settings,accounts:List<MailAccount>,password:CharArray):String{
    try{
        require(password.size in 12..256)
        require(accounts.size<=10&&accounts.all{it.valid()}&&accounts.map{it.id}.distinct().size==accounts.size)
        val payload=JSONObject().put("format","DailCo-full").put("schema",1).put("settings",settings.json())
            .put("accounts",JSONArray(accounts.map{a->JSONObject().put("id",a.id).put("label",a.label)
                .put("host",a.host).put("port",a.port).put("username",a.username).put("password",a.password)}))
        val salt=ByteArray(16).also{rng.nextBytes(it)}
        val iv=ByteArray(12).also{rng.nextBytes(it)}
        val bytes=payload.toString().toByteArray(Charsets.UTF_8)
        val derived=key(password,salt)
        val encrypted=try{
            val cipher=Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE,SecretKeySpec(derived,"AES"),GCMParameterSpec(128,iv))
            cipher.updateAAD(aad)
            cipher.doFinal(bytes)
        }finally{derived.fill(0);bytes.fill(0)}
        val encoder=Base64.getEncoder()
        return JSONObject().put("format",FORMAT).put("schema",1).put("kdf","PBKDF2-HMAC-SHA256").put("iterations",ITERATIONS)
            .put("salt",encoder.encodeToString(salt)).put("iv",encoder.encodeToString(iv))
            .put("ciphertext",encoder.encodeToString(encrypted)).toString()
    }finally{password.fill('\u0000')}
}
internal fun decryptFullBackup(raw:String,password:CharArray):FullBackup{
    try{
        require(raw.length<=MAX_BACKUP_BYTES&&password.size in 12..256)
        val j=JSONObject(raw)
        require(j.getString("format")==FORMAT&&j.getInt("schema")==1&&j.getString("kdf")=="PBKDF2-HMAC-SHA256"&&j.getInt("iterations")==ITERATIONS)
        val decoder=Base64.getDecoder()
        val salt=decoder.decode(j.getString("salt"));val iv=decoder.decode(j.getString("iv"))
        require(salt.size==16&&iv.size==12)
        val encrypted=decoder.decode(j.getString("ciphertext"))
        require(encrypted.size>=16)
        val derived=key(password,salt)
        val bytes=try{
            val cipher=Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE,SecretKeySpec(derived,"AES"),GCMParameterSpec(128,iv))
            cipher.updateAAD(aad)
            cipher.doFinal(encrypted)
        }finally{derived.fill(0)}
        val payload=try{JSONObject(String(bytes,Charsets.UTF_8))}finally{bytes.fill(0)}
        require(payload.getString("format")=="DailCo-full"&&payload.getInt("schema")==1)
        val settings=Settings.decode(payload.getJSONObject("settings").toString())
        val a=payload.getJSONArray("accounts")
        require(a.length()<=10)
        val accounts=List(a.length()){i->
            val row=a.getJSONObject(i)
            MailAccount(row.getString("id"),row.getString("label"),row.getString("host"),row.getInt("port"),row.getString("username"),row.getString("password")).also{
                require(UUID.fromString(it.id).toString()==it.id&&it.valid())
            }
        }
        require(accounts.map{it.id}.distinct().size==accounts.size)
        return FullBackup(settings,accounts)
    }finally{password.fill('\u0000')}
}

@Composable
internal fun BackupPasswordDialog(s:Settings,export:Boolean,onDismiss:()->Unit,onConfirm:(CharArray)->Unit){
    var password by remember{mutableStateOf("")}
    var confirmation by remember{mutableStateOf("")}
    AlertDialog(onDismissRequest=onDismiss,title={Text(if(export)s.tr("Komplettsicherung verschlüsseln","Encrypt full backup") else s.tr("Sicherung entschlüsseln","Decrypt backup"))},
        text={
            Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
                Text(if(export)s.tr("Enthält auch alle IMAP-Passwörter. Wähle ein eigenes, starkes Sicherungspasswort (mind. 12 Zeichen). Ohne dieses Passwort gibt es keine Wiederherstellung.","Includes all IMAP passwords. Use a separate, strong backup password (at least 12 characters). It cannot be recovered.") else s.tr("Gib das Passwort der Sicherungsdatei ein.","Enter the backup file's password."))
                OutlinedTextField(password,{password=it.take(256)},label={Text(s.tr("Sicherungspasswort","Backup password"))},singleLine=true,
                    modifier=Modifier.fillMaxWidth(),visualTransformation=PasswordVisualTransformation(),keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Password))
                if(export)OutlinedTextField(confirmation,{confirmation=it.take(256)},label={Text(s.tr("Passwort wiederholen","Repeat password"))},singleLine=true,
                    modifier=Modifier.fillMaxWidth(),visualTransformation=PasswordVisualTransformation(),keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Password))
            }
        },
        confirmButton={TextButton(enabled=password.length>=12&&(!export||password==confirmation),onClick={
            val chars=password.toCharArray();password="";confirmation="";onConfirm(chars)
        }){Text(if(export)s.tr("Verschlüsseln","Encrypt") else s.tr("Entschlüsseln","Decrypt"))}},
        dismissButton={TextButton(onClick=onDismiss){Text(s.tr("Abbrechen","Cancel"))}})
}
