# ADR-0003: SQLDelight with SQLCipher

- Status: Accepted — SQLCipher on both platforms (2026-11-27)
- Date: 2026-11-25

## Context

Need encrypted, relational, migratable storage that works on Android and iOS. Room KMP + SQLCipher on iOS is not well supported.

## Decision

SQLDelight 2 with SQLCipher on both platforms (Android: `sqlcipher-android`; iOS: SQLiter `encryptionConfig` linked against SQLCipher). Raw 256-bit key from Keystore/Keychain. Phase 0 spike must prove the iOS setup.

## Consequences

+ Type-safe SQL, explicit migrations with verification, works on both platforms.
− iOS linking against SQLCipher instead of system SQLite is fiddly.


## Update 2026-11-25 — MVP scope on iOS

To keep the MVP moving, iOS starts with the SQLDelight native driver on the system SQLite, with
the database file protected by iOS Data Protection
(`NSFileProtectionCompleteUntilFirstUserAuthentication`) and excluded from iCloud backup.
Attachments and backups are still AES-256-GCM-encrypted on both platforms. Linking SQLCipher on
iOS is a follow-up spike; when it lands, the iOS database is migrated by re-keying (`sqlcipher_export`).
Android uses SQLCipher from day one.

## Update 2026-11-27 — encrypted iOS database

The MVP exception above is superseded. The host links the official BSD-licensed
[SQLCipher.swift](https://github.com/sqlcipher/SQLCipher.swift) package (pinned in `project.yml`
and `Package.resolved`). Remove `-lsqlite3` and set SQLDelight `linkSqlite = false`.
SQLiter `DatabaseConfiguration.encryptionConfig` receives the existing Keychain master key in
raw `x'…'` form. Missing cipher support fails closed; SQLiter SQL logging is disabled and startup
errors omit underlying SQL/key material.

Before any normal driver opens, identify plaintext by SQLite's 16-byte header. Open the legacy
file in DELETE journal mode (recover/checkpoint WAL), attach an encrypted sibling, run
`sqlcipher_export`, preserve `user_version`, compare every user table's row count, run integrity
checks and reopen with the key. Close connections and sync the encrypted file. Hard-link the
source inode to `.plaintext`, sync the directory, atomically rename the verified encrypted file
over the original and sync the directory again. Reopen/verify the installed database, overwrite
and sync the retained plaintext inode, then unlink it and remove legacy sidecars/scratch files.
Only then does the normal SQLDelight driver create/upgrade the schema (including v1 → v2).
Attachment files and their keys are untouched.

A crash before replacement leaves the original authoritative; next launch discards the partial
export and retries. A crash after replacement resumes verification and cleanup, never exporting
the old copy over newer data. A verification/key error stops startup and retains migration files.
The source and destination are in the same protected, backup-excluded directory. Migration
assumes the app is the only database opener (no app extensions). Atomic rename and fsync protect
against interruption; physical erasure of historical APFS/flash blocks cannot be guaranteed by
application-level overwrite. Data Protection and device-bound keys remain required.

The migration decision/retry tests run on the host. Simulator acceptance includes fresh install,
legacy WAL data, multiple babies/attachments, schema v1 → v2 and plain-sqlite rejection.
