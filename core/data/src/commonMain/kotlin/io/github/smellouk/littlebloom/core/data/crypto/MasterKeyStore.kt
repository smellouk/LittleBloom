package io.github.smellouk.littlebloom.core.data.crypto

/**
 * Device-bound storage for 256-bit secrets. Android wraps them with an Android Keystore AES-GCM
 * key; iOS stores them in the Keychain (`kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly`).
 *
 * Blocking: call from an I/O dispatcher. A key is generated once per alias and then returned
 * unchanged. If a stored key can't be unwrapped the call throws instead of generating a new key,
 * because a new key would silently orphan the data encrypted with the old one.
 */
public interface MasterKeyStore {
    public fun getOrCreateKey(alias: String): ByteArray
}

public object KeyAliases {
    /** SQLCipher database key (Android only for the MVP, see ADR-0003). */
    public const val DATABASE: String = "database"

    /** Wraps the per-file keys of encrypted attachments. */
    public const val ATTACHMENTS: String = "attachments"

    /** Encrypts the recovery snapshot written before a restore. */
    public const val RECOVERY: String = "recovery"
}

internal const val MASTER_KEY_SIZE: Int = 32
