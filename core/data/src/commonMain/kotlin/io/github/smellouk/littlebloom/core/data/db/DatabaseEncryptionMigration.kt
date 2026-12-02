package io.github.smellouk.littlebloom.core.data.db

/** The database at its original path is authoritative, including after an interrupted export. */
internal interface DatabaseEncryptionStorage {
    fun databaseExists(): Boolean

    fun isPlaintext(): Boolean

    fun exportAndVerify()

    fun replaceAtomically()

    fun verifyEncrypted()

    fun removeMigrationFiles()
}

internal fun migrateDatabaseEncryption(storage: DatabaseEncryptionStorage) {
    if (!storage.databaseExists()) return
    if (storage.isPlaintext()) {
        storage.exportAndVerify()
        storage.replaceAtomically()
    }
    // Never remove the old inode or partial export on a wrong key or failed verification.
    storage.verifyEncrypted()
    storage.removeMigrationFiles()
}
