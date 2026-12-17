# Security & privacy model

Little Bloom stores sensitive health data about a child (GDPR Art. 9 special category). With no
server, the threat surface is the device, exported files, and crash reports.

## 1. Assets

| Asset | Sensitivity |
|---|---|
| Baby profile (name, birth date) | Personal data |
| Feeding, diaper, sleep, growth records | Health data |
| Symptom observations + photo/audio/video | Health data, highly sensitive |
| Backup files (`.lbbackup`) | All of the above |
| DB encryption key | Unlocks all of the above |

## 2. Threats and mitigations

| # | Threat | Mitigation |
|---|---|---|
| T1 | Lost / stolen unlocked phone | Optional app lock (biometric/passcode, FR-13); hide app content in recents (optional) |
| T2 | Device file-system extraction (rooted/jailbroken, forensic) | SQLCipher DB; AES-GCM attachments; key in Keystore/Keychain (`ThisDeviceOnly`) |
| T3 | Cloud auto-backup leaks data to Google/Apple | Android: `allowBackup="false"` + `dataExtractionRules` excluding everything. iOS: data files `isExcludedFromBackup`; key is `ThisDeviceOnly`. Users back up via `.lbbackup` instead |
| T4 | Backup file shared / stolen | Password-based AES-256-GCM (PBKDF2-SHA256, ≥ 600k iterations, random salt); password never stored; strength hint in UI |
| T5 | Crash reports leak data | Opt-in only (`play`/iOS); no custom keys/logs/breadcrumbs; no user data in exception messages (Konsist + review); no Analytics SDK |
| T6 | Decrypted attachment left in cache | Temp decrypt in app cache only; shares use a `FileProvider` URI with temp grant; cache wiped on app start |
| T7 | Malicious or tampered backup on restore | Authenticated encryption (GCM) + manifest/schema validation + size limits; restore in a transaction |
| T8 | Exported PDF/CSV in plain text | Explicit warning before export that the file is unencrypted; saved only where the user chooses |
| T9 | Supply chain (malicious dependency) | Small dependency set; Renovate with review; Gradle dependency verification (`verification-metadata.xml`); foss build audited for Google classes |
| T10 | Screenshots / screen recording by other apps | `FLAG_SECURE` optional setting (off by default; it also blocks the user's own screenshots) |
| T11 | Baby’s name visible on the lock screen in reminder alerts | Settings → Privacy → “Show baby’s name on the lock screen” (default on to distinguish twins). Off: Android uses private notifications with a name-free public version (including ongoing feeds), and hides the full-screen alarm name until unlock; iOS omits the name from notification and AlarmKit titles. Changing the setting refreshes posted Android notifications and reschedules pending iOS alerts; baby ids/actions stay unchanged. |
| T12 | Home Screen widget exposes data | The widget is added by the parent and shows today’s counts, the last feed’s time and side, the running timer and the theme artwork; the name appears only with several babies. Android: rendered by the app with Glance, which stores only widget ids and layout structure, no records. iOS: AES-GCM snapshot in the App Group container, key in the Keychain, excluded from backup (ADR-0009) |

Out of scope: a compromised OS, a malicious accessibility service, and someone who knows the device
passcode.

## 3. Cryptography

| Use | Algorithm | Library |
|---|---|---|
| DB | SQLCipher 4 defaults (AES-256-CBC + HMAC-SHA512) with a random 256-bit raw key (`x'…'` form, so no passphrase KDF) | SQLCipher |
| Attachments | AES-256-GCM, 64 KiB chunks, per-file random key wrapped by master key | cryptography-kotlin |
| Backup | PBKDF2-HMAC-SHA256 → AES-256-GCM | cryptography-kotlin |
| iOS widget snapshot | AES-256-GCM, random key used only for this file, `AfterFirstUnlockThisDeviceOnly` in the App Group Keychain access group | CryptoKit |
| Key storage | Android Keystore (AES key wrapping master key) / iOS Keychain | platform |

No custom crypto primitives. Changes to this table require an ADR.

iOS links the official SQLCipher Swift package instead of system SQLite. Existing plaintext
databases are exported and verified before atomic replacement; SQLDelight schema upgrades then
run normally. Migration files stay in the protected, backup-excluded database directory. After
verification the retained plaintext inode is overwritten, synced and unlinked. APFS copy-on-write
and flash wear levelling prevent a guarantee of physical erasure of historical blocks; iOS Data
Protection remains an additional layer. No plaintext database is copied into cache or shared storage.

## 4. Logging

- Kermit with a release-build log level of `Warn`, and no user data in any message.
- Never log entity objects, notes, names, or measurement values — log IDs and event types only.

## 5. Permissions

| Permission | Why | Flavor |
|---|---|---|
| `POST_NOTIFICATIONS` | Reminders | all |
| `SCHEDULE_EXACT_ALARM` | On-time reminders | all |
| `USE_FULL_SCREEN_INTENT` | Lock-screen alarm | all |
| `RECEIVE_BOOT_COMPLETED` | Reschedule after reboot | all |
| `VIBRATE` | Reminder vibration | all |
| `WAKE_LOCK`, `FOREGROUND_SERVICE` | Added by WorkManager, which Glance uses to redraw the widget. The app starts no foreground service | all |
| `INTERNET`, `ACCESS_NETWORK_STATE` | Crashlytics upload | **`play` only** |

Symptom attachments come from the system photo picker and file picker, which need no permission.
The app asks for no camera, microphone or storage access (ADR-0010). On iOS the only media key is
`NSPhotoLibraryAddUsageDescription`, for "Save Image/Video" in the share sheet; it allows adding
to the library, not reading it.

## 6. Vulnerability reporting

See [`SECURITY.md`](../SECURITY.md).
