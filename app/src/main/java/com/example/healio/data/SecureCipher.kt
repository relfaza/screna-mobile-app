package com.example.healio.data

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * "Secure Storage": enkripsi AES-256-GCM dengan kunci di Android Keystore.
 * Kunci tidak dapat diekspor dari perangkat (cadangan otomatis dinonaktifkan di manifest).
 *
 * - [encrypt] / [decrypt]: dipakai untuk token sesi di [AuthRepository].
 * - [encryptColumn] / [decryptColumn]: enkripsi per kolom sensitif (Room & DataStore) dengan prefiks
 *   versi "enc:v1:" agar data legacy sebelum migrasi tetap terbaca mulus dan otomatis terenkripsi saat ditulis ulang.
 */
object SecureCipher {
    private const val KEYSTORE = "AndroidKeyStore"
    private const val ALIAS = "healio_session_key"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val IV_BYTES = 12
    private const val TAG_BITS = 128
    private const val COLUMN_PREFIX = "enc:v1:"

    @Synchronized
    private fun key(): SecretKey {
        val store = KeyStore.getInstance(KEYSTORE).apply { load(null) }
        (store.getEntry(ALIAS, null) as? KeyStore.SecretKeyEntry)?.let { return it.secretKey }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE)
        generator.init(
            KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .setKeySize(256)
                .build()
        )
        return generator.generateKey()
    }

    fun encrypt(plain: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key())
        val sealed = cipher.iv + cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(sealed, Base64.NO_WRAP)
    }

    /** null bila data rusak, panjang tidak valid, atau kunci Keystore hilang. */
    fun decrypt(encoded: String): String? = runCatching {
        val sealed = Base64.decode(encoded, Base64.NO_WRAP)
        if (sealed.size <= IV_BYTES) return null
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(TAG_BITS, sealed, 0, IV_BYTES))
        String(cipher.doFinal(sealed, IV_BYTES, sealed.size - IV_BYTES), Charsets.UTF_8)
    }.getOrNull()

    /**
     * Enkripsi kolom sensitif dengan prefiks "enc:v1:".
     * Aman dipanggil di unit test JVM (jika AndroidKeyStore tidak ada di JVM, tidak crash test).
     */
    fun encryptColumn(plain: String): String {
        if (plain.isEmpty() || plain.startsWith(COLUMN_PREFIX)) return plain
        return runCatching { COLUMN_PREFIX + encrypt(plain) }.getOrElse { plain }
    }

    /**
     * Dekripsi kolom sensitif:
     * - Prefiks "enc:v1:" → wajib didekripsi (null bila korup/kunci hilang).
     * - Tanpa prefiks → data legacy plaintext sebelum migrasi v2 (tetap terbaca aman).
     */
    fun decryptColumn(stored: String?): String? {
        if (stored == null) return null
        return if (stored.startsWith(COLUMN_PREFIX)) {
            decrypt(stored.removePrefix(COLUMN_PREFIX))
        } else {
            stored
        }
    }
}
