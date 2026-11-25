# ADR-0003: SQLDelight with SQLCipher

- Status: Accepted
- Date: 2026-11-25

## Context

Need encrypted, relational, migratable storage that works on Android and iOS. Room KMP + SQLCipher on iOS is not well supported.

## Decision

SQLDelight 2 with SQLCipher on both platforms (Android: `sqlcipher-android`; iOS: SQLiter `encryptionConfig` linked against SQLCipher). Raw 256-bit key from Keystore/Keychain. Phase 0 spike must prove the iOS setup.

## Consequences

+ Type-safe SQL, explicit migrations with verification, works on both platforms.
− iOS linking against SQLCipher instead of system SQLite is fiddly.
Fallback if the spike fails: plaintext SQLite on iOS protected by iOS Data Protection (`NSFileProtectionComplete`-class) — requires updating this ADR and SECURITY_MODEL.

## Update 2026-11-25 — MVP scope on iOS

To keep the MVP moving, iOS starts with the SQLDelight native driver on the system SQLite, with
the database file protected by iOS Data Protection
(`NSFileProtectionCompleteUntilFirstUserAuthentication`) and excluded from iCloud backup.
Attachments and backups are still AES-256-GCM-encrypted on both platforms. Linking SQLCipher on
iOS is a follow-up spike; when it lands, the iOS database is migrated by re-keying (`sqlcipher_export`).
Android uses SQLCipher from day one.
