package io.github.smellouk.littlebloom.core.data.io

import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem

/**
 * App-private directories. [filesDir] holds durable data (encrypted attachments, recovery
 * snapshot) and must be excluded from cloud backup; [cacheDir] holds short-lived files
 * (decrypted attachments for viewing, backup/export output) that may be wiped at any time.
 */
public class DataDirectories(
    public val filesDir: String,
    public val cacheDir: String,
) {
    internal val attachments: Path get() = Path(filesDir, "attachments")
    internal val recovery: Path get() = Path(filesDir, "recovery")
    internal val decryptedCache: Path get() = Path(cacheDir, "attachments-plain")
    internal val backupOut: Path get() = Path(cacheDir, "backup")
    internal val exportOut: Path get() = Path(cacheDir, "export")

    /** Plaintext scratch files (camera output, recordings, picked media and backups) until consumed. */
    public val importCache: Path get() = Path(cacheDir, "import")
}

internal object Files {
    private val fs = SystemFileSystem

    fun ensureDir(dir: Path): Path {
        if (!fs.exists(dir)) fs.createDirectories(dir)
        return dir
    }

    fun exists(path: Path): Boolean = fs.exists(path)

    fun delete(path: Path) {
        fs.delete(path, mustExist = false)
    }

    /** Deletes [path] recursively; missing paths are ignored. */
    fun deleteRecursively(path: Path) {
        val meta = fs.metadataOrNull(path) ?: return
        if (meta.isDirectory) fs.list(path).forEach { deleteRecursively(it) }
        fs.delete(path, mustExist = false)
    }

    fun list(dir: Path): Collection<Path> = if (fs.exists(dir)) fs.list(dir) else emptyList()

    fun size(path: Path): Long = fs.metadataOrNull(path)?.size ?: -1L

    fun move(from: Path, to: Path) {
        fs.atomicMove(from, to)
    }

    fun source(path: Path) = fs.source(path)

    fun sink(path: Path) = fs.sink(path)
}
