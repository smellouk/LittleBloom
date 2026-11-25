package io.github.smellouk.littlebloom.core.data.crypto

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.usePinned
import kotlinx.cinterop.value
import platform.CoreFoundation.CFDictionaryAddValue
import platform.CoreFoundation.CFDictionaryCreateMutable
import platform.CoreFoundation.CFDictionaryRef
import platform.CoreFoundation.CFRelease
import platform.CoreFoundation.CFStringRef
import platform.CoreFoundation.CFTypeRef
import platform.CoreFoundation.CFTypeRefVar
import platform.CoreFoundation.kCFBooleanTrue
import platform.CoreFoundation.kCFTypeDictionaryKeyCallBacks
import platform.CoreFoundation.kCFTypeDictionaryValueCallBacks
import platform.Foundation.CFBridgingRelease
import platform.Foundation.CFBridgingRetain
import platform.Foundation.NSData
import platform.Foundation.create
import platform.Security.SecItemAdd
import platform.Security.SecItemCopyMatching
import platform.Security.errSecDuplicateItem
import platform.Security.errSecItemNotFound
import platform.Security.errSecSuccess
import platform.Security.kSecAttrAccessible
import platform.Security.kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly
import platform.Security.kSecAttrAccount
import platform.Security.kSecAttrService
import platform.Security.kSecClass
import platform.Security.kSecClassGenericPassword
import platform.Security.kSecMatchLimit
import platform.Security.kSecMatchLimitOne
import platform.Security.kSecReturnData
import platform.Security.kSecValueData
import platform.posix.memcpy

/**
 * 32 random bytes per alias as generic-password Keychain items,
 * `kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly` (never synced, never migrated to a new device).
 */
@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
public class KeychainMasterKeyStore(
    private val service: String = "io.github.smellouk.littlebloom.keys",
) : MasterKeyStore {
    override fun getOrCreateKey(alias: String): ByteArray {
        read(alias)?.let { return it }
        val key = Crypto.randomBytes(MASTER_KEY_SIZE)
        val status = add(alias, key)
        return when (status) {
            errSecSuccess -> key
            // Another thread won the race: use the stored key.
            errSecDuplicateItem -> read(alias) ?: error("Keychain item vanished")
            else -> error("Keychain add failed: $status")
        }
    }

    private fun read(alias: String): ByteArray? =
        memScoped {
            val result = alloc<CFTypeRefVar>()
            val status =
                withQuery(alias, kSecReturnData to kCFBooleanTrue, kSecMatchLimit to kSecMatchLimitOne) {
                    SecItemCopyMatching(it, result.ptr)
                }
            when (status) {
                errSecSuccess -> (CFBridgingRelease(result.value) as NSData).toByteArray()
                errSecItemNotFound -> null
                else -> error("Keychain read failed: $status")
            }
        }

    private fun add(
        alias: String,
        key: ByteArray,
    ): Int {
        val data = key.usePinned { NSData.create(bytes = it.addressOf(0), length = key.size.toULong()) }
        val dataRef = CFBridgingRetain(data)
        try {
            return withQuery(
                alias,
                kSecValueData to dataRef,
                kSecAttrAccessible to kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly,
            ) { SecItemAdd(it, null) }
        } finally {
            CFRelease(dataRef)
        }
    }

    private inline fun <T> withQuery(
        alias: String,
        vararg extra: Pair<CFStringRef?, CFTypeRef?>,
        block: (CFDictionaryRef?) -> T,
    ): T {
        val serviceRef = CFBridgingRetain(service)
        val accountRef = CFBridgingRetain(alias)
        val query =
            CFDictionaryCreateMutable(null, 0, kCFTypeDictionaryKeyCallBacks.ptr, kCFTypeDictionaryValueCallBacks.ptr)
        try {
            CFDictionaryAddValue(query, kSecClass, kSecClassGenericPassword)
            CFDictionaryAddValue(query, kSecAttrService, serviceRef)
            CFDictionaryAddValue(query, kSecAttrAccount, accountRef)
            extra.forEach { (k, v) -> CFDictionaryAddValue(query, k, v) }
            return block(query)
        } finally {
            CFRelease(query)
            CFRelease(serviceRef)
            CFRelease(accountRef)
        }
    }

    private fun NSData.toByteArray(): ByteArray {
        val size = length.toInt()
        val out = ByteArray(size)
        if (size > 0) out.usePinned { memcpy(it.addressOf(0), bytes, length) }
        return out
    }
}
