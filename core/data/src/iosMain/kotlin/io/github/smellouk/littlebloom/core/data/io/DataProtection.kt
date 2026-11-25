package io.github.smellouk.littlebloom.core.data.io

import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSCachesDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSFileProtectionCompleteUntilFirstUserAuthentication
import platform.Foundation.NSFileProtectionKey
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSURL
import platform.Foundation.NSURLIsExcludedFromBackupKey
import platform.Foundation.NSUserDomainMask

/** iOS Data Protection + iCloud/iTunes backup exclusion for app data (SECURITY_MODEL T2/T3). */
@OptIn(ExperimentalForeignApi::class)
internal object DataProtection {
    private const val APP_DIR = "littlebloom"

    /** Creates [path] if needed, then protects it and excludes it from device backups. */
    fun protectDirectory(path: String) {
        val fm = NSFileManager.defaultManager
        fm.createDirectoryAtPath(
            path,
            withIntermediateDirectories = true,
            attributes = mapOf<Any?, Any?>(NSFileProtectionKey to NSFileProtectionCompleteUntilFirstUserAuthentication),
            error = null,
        )
        protectFile(path)
        NSURL.fileURLWithPath(path).setResourceValue(true, forKey = NSURLIsExcludedFromBackupKey, error = null)
    }

    /** Sets the protection class on an existing file or directory; missing paths are ignored. */
    fun protectFile(path: String) {
        val fm = NSFileManager.defaultManager
        if (!fm.fileExistsAtPath(path)) return
        fm.setAttributes(
            mapOf<Any?, Any?>(NSFileProtectionKey to NSFileProtectionCompleteUntilFirstUserAuthentication),
            ofItemAtPath = path,
            error = null,
        )
    }

    fun defaultDirectories(): DataDirectories {
        val support = searchPath(NSApplicationSupportDirectory) + "/" + APP_DIR
        val caches = searchPath(NSCachesDirectory) + "/" + APP_DIR
        protectDirectory(support)
        protectDirectory(caches)
        return DataDirectories(filesDir = support, cacheDir = caches)
    }

    private fun searchPath(directory: ULong): String =
        NSSearchPathForDirectoriesInDomains(directory, NSUserDomainMask, true).first() as String
}
