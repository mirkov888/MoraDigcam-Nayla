# Google Drive Backup Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Every new ride reaches the rider's own Google Drive, locked with their password, and comes back on a new phone.

**Architecture:** `:core` holds the rules (password, retention, when to run, use cases) behind three interfaces: `DriveAuthorizer`, `DriveApi`, `DriveBackupStore`. `:platform` implements them with `play-services-auth`, `HttpsURLConnection` and a Keystore-encrypted file in `noBackupFilesDir`. `:data` adds a change stamp of the database. The app module launches Google's consent screen, because feature modules may not depend on `:platform`.

**Tech Stack:** Kotlin, Coroutines, Compose, Koin, `play-services-auth` 22.0.0. No other new library.

**Spec:** [DESIGN.md](DESIGN.md), facts from [T30.0](T30.0-pembuktian-drive/REPORT.md).

## Global Constraints
- Scope only `https://www.googleapis.com/auth/drive.file`; host only `www.googleapis.com`; HTTPS, timeouts, no redirects, replies size-limited.
- Token only in memory; token, e-mail, file names and Google error texts never in the log.
- The password is never stored. Stored: derived key, its salt, iterations; encrypted with the Android Keystore.
- File format unchanged (`BackupCrypto` version 1). Salt reused while the password is the same; nonce prefix random per file.
- Password: at least 10 characters, easy ones refused. The manual backup keeps its own rule (8).
- Keep per phone: the last 5 plus the one with the most rides. Delete only after size and SHA-256 of the new file match.
- No background schedule, never during a ride, Wi-Fi by default, one automatic attempt per app start or saved ride.
- Files are recognised by `appProperties`, ordered by Drive's `createdTime`.
- Indonesian and English strings. `:core` has no `android.*`.

## Review Focus
- The token is stale after access was withdrawn: 401 → `forget(token)` → one retry → "Hubungkan lagi", never a loop.
- The app dies after the upload finished but before that was saved: the next run finds the same id on Drive and does not upload twice.
- A ride starts during an upload: the upload stops, nothing is deleted, no error is shown.
- Drive holds a file that is not ours or is damaged (`appProperties` missing, size 0): it is not listed and never deleted.
- The phone is restored from a backup: the store is not in the database, so another phone never inherits the device id or key.

## Files
| Module | File | Holds |
|---|---|---|
| core | `config/DriveConfig.kt` | URLs, limits, retention numbers |
| core | `model/DriveModels.kt` | `DriveBackupState`, `DriveBackupFile`, `DriveError`, `BackupKey` |
| core | `source/DriveSources.kt` | `DriveAuthorizer`, `DriveApi`, `DriveBackupStore`, `DriveConsent` |
| core | `engine/backup/BackupPassword.kt`, `engine/backup/DriveRetention.kt` | pure rules |
| core | `engine/backup/BackupCrypto.kt` | also encrypts with a ready `BackupKey` |
| core | `usecase/DriveConnectUseCases.kt`, `DriveBackupUseCases.kt`, `DriveRestoreUseCases.kt` | actions |
| platform | `drive/` | `GoogleDriveAuthorizer`, `HttpDriveApi`, `DriveJson`, `AndroidDriveBackupStore` |
| data | `backup/RoomBackupDatabase.kt` | `changeStamp` |
| feature-settings | `BackupScreen`, `DriveBackupViewModel`, `DriveBackupScreens` | screens 1–5 of the mockup |
| feature-ride | `HomeScreen`, `HomeViewModel` | card "N ride belum di-backup" |
| app | `navigation/DriveConsentLauncher.kt`, DI, `AppViewModel` | consent screen, start-up run |

## Task 1 — T30.1 Connect, password, key

**Interfaces produced**
```kotlin
class BackupKey(val key: ByteArray, val salt: ByteArray, val iterations: Int)
fun BackupCrypto.newKey(password: CharArray): BackupKey
fun BackupCrypto.encrypt(output: OutputStream, key: BackupKey): OutputStream
fun BackupCrypto.matches(password: CharArray, key: BackupKey): Boolean
enum class PasswordProblem { TOO_SHORT, TOO_EASY }
object BackupPassword { fun problem(password: CharSequence): PasswordProblem? }

interface DriveConsent                                   // opaque; the app module launches it
sealed interface DriveAccess { Granted(token); NeedsConsent(consent); data object Unavailable; data object Failed }
interface DriveAuthorizer { fun isAvailable(): Boolean; suspend fun access(): DriveAccess; suspend fun forget(token: String) }
interface DriveBackupStore { fun observe(): Flow<DriveBackupState>; suspend fun get(); suspend fun update(transform) }
```
- [x] Failing tests `BackupPasswordTest`: `"short"` → TOO_SHORT; `"aaaaaaaaaa"`, `"1234567890"`, `"abcdefghij"`, `"password123"`, `"ridecomp123"` → TOO_EASY; `"sepeda biru 7"` → null.
- [x] Failing tests in `BackupCryptoTest`: a file made with `BackupKey` opens with the password; two files with one key have the same salt and different nonce prefix; `matches` is false for another password.
- [x] Failing tests `DriveConnectUseCasesTest`: connect saves the e-mail and finds existing backups; setting a password stores the key and no password; disconnect empties the store and keeps the Drive files; changing the password makes a new salt.
- [x] Failing test `DriveJsonTest`: round trip of the state; broken JSON → null; file list ignores entries without our `appProperties`.
- [x] Implement, then screens 1 and 2, "Ganti kata sandi" and "Putuskan". Checks green, commit.

## Task 2 — T30.2 Automatic backup, status, failures

**Interfaces produced**
```kotlin
interface DriveApi {
    suspend fun account(token): Outcome<DriveAccount, DriveError>            // e-mail, free bytes
    suspend fun newId(token): Outcome<String, DriveError>
    suspend fun ensureFolder(token, id): Outcome<String, DriveError>         // oldest of ours, or created with id
    suspend fun list(token): Outcome<List<DriveBackupFile>, DriveError>
    suspend fun find(token, id): Outcome<DriveBackupFile?, DriveError>
    suspend fun startUpload(token, upload: DriveUpload): Outcome<String, DriveError>   // session address
    suspend fun send(session, file: File, onProgress): Outcome<DriveBackupFile, DriveError>
    suspend fun download(token, id, target: File, maxBytes): Outcome<Unit, DriveError>
    suspend fun delete(token, id): Outcome<Unit, DriveError>
}
suspend fun BackupDatabase.changeStamp(scope: StampScope): String           // RIDES (automatic) or ALL (button)
object DriveRetention { fun toDelete(mine: List<DriveBackupFile>): List<DriveBackupFile> }
class RunDriveBackupUseCase { suspend operator fun invoke(trigger: DriveTrigger): DriveRunResult }
```
- [x] Failing tests `DriveRetentionTest`: 5 files → none; 7 files → the 2 oldest; the oldest has the most rides → it stays; another phone's files are never in the result.
- [x] Failing tests `RunDriveBackupUseCaseTest`, one per row of the design's failure and duplicate tables: no change, no rides, ride running, ride starts midway, no Wi-Fi, mobile data allowed, Drive full, phone full, 401 twice, reply lost, folder deleted, checksum differs (nothing deleted), two runs at once (one upload), damaged database.
- [x] Failing instrumented test in `RoomBackupDatabaseTest`: the stamp changes when a ride is added, renamed or deleted, and stays the same when only a setting changes (RIDES).
- [x] Implement; hook into `AppViewModel` after the Strava queue; screens 3 and 4; home card after 7 days replaces the reminder when connected; password check once after 30 days. Checks green, commit.

## Task 3 — T30.3 Restore

**Interfaces produced**
```kotlin
class ListDriveBackupsUseCase; class DownloadDriveBackupUseCase   // → file:// address for RestoreBackupUseCase
```
- [x] Failing tests: incomplete or oversized download → error, temporary file gone, live data untouched; after a restore the store is unchanged and the next stamp differs.
- [x] Implement screen 5, side-by-side ride counts with a stronger warning when the phone has more, and "Sudah punya backup?" in the first-launch screens.
- [x] On the emulator: a file downloaded by hand from Drive opens with "Restore dari file"; old backups visible after a reinstall (rides on the emulator backed up first, with the owner's yes).
- [x] Checks green, commit.

## Task 4 — T30.4 Documents and full test
- [x] In-app guide, `11-SECURITY-RULES` (exception to SEC-BK-02, threat model), manifest comment with the new host, open-source notices, feature list, reports, decisions.
- [x] Emulator run of every row in the design tables that can be provoked; memory and battery checks of rules 09 §1.
- [x] Phase gate: CVE scan, licence report, one whole-branch review.
