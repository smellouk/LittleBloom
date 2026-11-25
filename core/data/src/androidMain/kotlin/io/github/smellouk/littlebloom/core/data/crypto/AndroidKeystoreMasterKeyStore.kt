package io.github.smellouk.littlebloom.core.data.crypto

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * 32 random bytes per alias, wrapped with a non-exportable AES-256-GCM Android Keystore key and
 * stored as `base64(iv || ciphertext)` in a private SharedPreferences file.
 */
public class AndroidKeystoreMasterKeyStore(
    context: Context,
) : MasterKeyStore {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val lock = Any()

    override fun getOrCreateKey(alias: String): ByteArray =
        synchronized(lock) {
            val prefKey = "wrapped_$alias"
            val wrappingKey = wrappingKey()
            prefs.getString(prefKey, null)?.let { stored ->
                return unwrap(wrappingKey, Base64.decode(stored, Base64.NO_WRAP), alias)
            }
            val key = ByteArray(MASTER_KEY_SIZE).also { SecureRandom().nextBytes(it) }
            val wrapped = wrap(wrappingKey, key, alias)
            check(prefs.edit().putString(prefKey, Base64.encodeToString(wrapped, Base64.NO_WRAP)).commit()) {
                "Could not persist wrapped key"
            }
            key
        }

    private fun wrappingKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        (keyStore.getKey(WRAPPING_ALIAS, null) as? SecretKey)?.let { return it }
        val spec =
            KeyGenParameterSpec
                .Builder(WRAPPING_ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        return KeyGenerator
            .getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
            .apply { init(spec) }
            .generateKey()
    }

    private fun wrap(
        wrappingKey: SecretKey,
        key: ByteArray,
        alias: String,
    ): ByteArray {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, wrappingKey)
        cipher.updateAAD(alias.encodeToByteArray())
        val iv = cipher.iv
        check(iv.size == IV_SIZE)
        return iv + cipher.doFinal(key)
    }

    private fun unwrap(
        wrappingKey: SecretKey,
        wrapped: ByteArray,
        alias: String,
    ): ByteArray {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, wrappingKey, GCMParameterSpec(TAG_BITS, wrapped, 0, IV_SIZE))
        cipher.updateAAD(alias.encodeToByteArray())
        return cipher.doFinal(wrapped, IV_SIZE, wrapped.size - IV_SIZE)
    }

    private companion object {
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val WRAPPING_ALIAS = "littlebloom_master_wrapping_key"
        const val PREFS_NAME = "littlebloom_keys"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val IV_SIZE = 12
        const val TAG_BITS = 128
    }
}
