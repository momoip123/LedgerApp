package com.ledger.app.data.settings

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * 用 Android Keystore 中的 AES-GCM 密钥加密汇率接口的 API Key。
 *
 * 之前 Key 以明文写在 DataStore 的 Preferences 文件里，root 设备或提取备份都能直接读走；
 * 这里把明文换成密文，密钥本身留在系统 Keystore，不会随应用数据导出。
 * 兼容旧数据：不带 "enc1:" 前缀的值按明文处理，下次保存时自动升级成密文。
 */
object SecretVault {
    private const val KEYSTORE = "AndroidKeyStore"
    private const val ALIAS = "ledger_api_key_v1"
    private const val PREFIX = "enc1:"

    private fun key(): SecretKey {
        val store = KeyStore.getInstance(KEYSTORE).apply { load(null) }
        (store.getEntry(ALIAS, null) as? KeyStore.SecretKeyEntry)?.let { return it.secretKey }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE)
        generator.init(
            KeyGenParameterSpec.Builder(
                ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build()
        )
        return generator.generateKey()
    }

    fun seal(plain: String): String {
        if (plain.isBlank()) return plain
        return runCatching {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, key())
            val iv = cipher.iv
            val body = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
            val payload = ByteArray(1 + iv.size + body.size)
            payload[0] = iv.size.toByte()
            iv.copyInto(payload, 1)
            body.copyInto(payload, 1 + iv.size)
            PREFIX + Base64.encodeToString(payload, Base64.NO_WRAP)
        }.getOrDefault(plain)
    }

    fun unseal(stored: String): String {
        if (stored.isBlank()) return stored
        if (!stored.startsWith(PREFIX)) return stored
        return runCatching {
            val payload = Base64.decode(stored.removePrefix(PREFIX), Base64.NO_WRAP)
            val ivSize = payload[0].toInt()
            require(ivSize in 8..32 && payload.size > ivSize + 1)
            val iv = payload.copyOfRange(1, 1 + ivSize)
            val body = payload.copyOfRange(1 + ivSize, payload.size)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, iv))
            String(cipher.doFinal(body), Charsets.UTF_8)
        }.getOrDefault("")
    }
}
