package de.dailco.app

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** Versioned, authenticated local envelope. The key stays in Android Keystore. */
internal class LocalCrypto(private val alias: String) {
    private fun key(create: Boolean): SecretKey = synchronized(keyLock) {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getKey(alias, null) as? SecretKey)?.let { return@synchronized it }
        check(create) { "Local encryption key unavailable" }
        KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").run {
            init(KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256).build())
            generateKey()
        }
    }

    fun seal(text: String, purpose: String, create: Boolean): String =
        LocalEnvelope.seal(text, purpose, key(create))

    fun open(value: String, purpose: String): String =
        LocalEnvelope.open(value, purpose, key(false))

    private companion object { val keyLock = Any() }
}

/** JVM-testable AES-GCM envelope; Android supplies the key in production. */
internal object LocalEnvelope {
    fun seal(text: String, purpose: String, key: SecretKey): String {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key)
        cipher.updateAAD(purpose.toByteArray(Charsets.UTF_8))
        val data = cipher.doFinal(text.toByteArray(Charsets.UTF_8))
        return "v1:" + Base64.getEncoder().encodeToString(cipher.iv) + ":" +
            Base64.getEncoder().encodeToString(data)
    }

    fun open(value: String, purpose: String, key: SecretKey): String {
        val parts = value.split(':', limit = 3)
        require(parts.size == 3 && parts[0] == "v1")
        val iv = Base64.getDecoder().decode(parts[1])
        require(iv.size == 12)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
        cipher.updateAAD(purpose.toByteArray(Charsets.UTF_8))
        return String(cipher.doFinal(Base64.getDecoder().decode(parts[2])), Charsets.UTF_8)
    }
}
