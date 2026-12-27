package com.ridecomp.platform.drive

import com.ridecomp.core.config.DriveConfig
import com.ridecomp.core.engine.backup.BackupKey
import com.ridecomp.core.model.DriveAccount
import com.ridecomp.core.model.DriveBackupFile
import com.ridecomp.core.model.DriveBackupInfo
import com.ridecomp.core.model.DriveBackupState
import com.ridecomp.core.model.DriveError
import com.ridecomp.core.model.DriveStamps
import com.ridecomp.core.model.DriveUpload
import com.ridecomp.core.model.PendingDriveUpload
import java.time.Instant
import java.time.format.DateTimeParseException
import java.util.Base64
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/** One page of a file list. */
internal class DrivePage(val files: List<DriveBackupFile>, val nextPage: String?)

/**
 * JSON of Drive and of the state file, with org.json (D-26). Drive's replies are untrusted (SEC-NET-04):
 * anything unexpected gives null, and files without RideComp's marks are left out, never a crash.
 */
@Suppress("TooManyFunctions") // One function per kind of reply; the format in one place.
internal object DriveJson {
    const val FILE_FIELDS = "id,size,sha256Checksum,createdTime,trashed,appProperties"
    private const val KIND = "ridecomp"
    private const val KIND_BACKUP = "backup"
    private const val KIND_FOLDER = "folder"
    private const val PHONE_ID = "phoneId"
    private const val PHONE_NAME = "phoneName"
    private const val RIDES = "rides"
    private const val FOLDER_MIME = "application/vnd.google-apps.folder"
    private const val MAX_ID_LENGTH = 200

    /** Drive allows 124 bytes for a property's name and value together. */
    private const val MAX_NAME_LENGTH = 40
    private val ID = Regex("^[A-Za-z0-9_-]{1,$MAX_ID_LENGTH}$")
    private val FULL_REASONS = setOf("storageQuotaExceeded", "teamDriveFileLimitExceeded", "numChildrenLimitExceeded")
    private val BUSY_REASONS = setOf("rateLimitExceeded", "userRateLimitExceeded", "dailyLimitExceeded")

    const val BACKUPS_QUERY = "trashed = false and appProperties has { key='$KIND' and value='$KIND_BACKUP' }"
    const val FOLDER_QUERY = "trashed = false and mimeType = '$FOLDER_MIME' and " +
        "appProperties has { key='$KIND' and value='$KIND_FOLDER' }"

    fun isId(text: String): Boolean = ID.matches(text)

    fun account(text: String): DriveAccount? = parse(text) { json ->
        val email = json.getJSONObject("user").getString("emailAddress").takeIf { it.isNotBlank() }
        val quota = json.optJSONObject("storageQuota")
        val limit = quota?.optString("limit")?.toLongOrNull()
        val used = quota?.optString("usage")?.toLongOrNull() ?: 0
        email?.let { DriveAccount(it, limit?.let { all -> maxOf(0, all - used) }) }
    }

    fun newId(text: String): String? = parse(text) { it.getJSONArray("ids").getString(0).takeIf(::isId) }

    fun createdId(text: String): String? = parse(text) { it.getString("id").takeIf(::isId) }

    fun page(text: String): DrivePage? = parse(text) { json ->
        DrivePage(
            json.getJSONArray("files").objects().mapNotNull(::backup),
            json.optString("nextPageToken").ifEmpty {
                null
            },
        )
    }

    /** The first folder of a list ordered by creation time. */
    fun folder(text: String): Result<String?>? = parse(text) { json ->
        Result.success(json.getJSONArray("files").objects().firstOrNull()?.optString("id")?.takeIf(::isId))
    }

    fun file(text: String): DriveBackupFile? = parse(text, ::backup)

    private fun backup(json: JSONObject): DriveBackupFile? {
        val marks = json.optJSONObject("appProperties")
        val phoneId = marks?.optString(PHONE_ID).orEmpty()
        val size = json.optString("size").toLongOrNull() ?: 0
        val created = json.optString("createdTime").toEpochMs()
        val isOurs = marks?.optString(KIND) == KIND_BACKUP && phoneId.isNotEmpty() && !json.optBoolean("trashed")
        val isWhole = size > 0 && isId(json.optString("id"))
        if (!isOurs || !isWhole || created == null) return null
        return DriveBackupFile(
            id = json.getString("id"),
            phoneId = phoneId,
            phoneName = marks.optString(PHONE_NAME).take(MAX_NAME_LENGTH),
            rideCount = maxOf(0, marks.optString(RIDES).toIntOrNull() ?: 0),
            sizeBytes = size,
            sha256 = json.optString("sha256Checksum").ifEmpty { null },
            createdAtMs = created,
        )
    }

    fun newFolder(): String = JSONObject()
        .put("name", DriveConfig.FOLDER_NAME)
        .put("mimeType", FOLDER_MIME)
        .put("appProperties", JSONObject().put(KIND, KIND_FOLDER))
        .toString()

    fun newFile(upload: DriveUpload): String = JSONObject()
        .put("id", upload.fileId)
        .put("name", upload.fileName)
        .put("parents", JSONArray().put(upload.folderId))
        .put(
            "appProperties",
            JSONObject()
                .put(KIND, KIND_BACKUP)
                .put(PHONE_ID, upload.phoneId)
                .put(PHONE_NAME, upload.phoneName.take(MAX_NAME_LENGTH))
                .put(RIDES, upload.rideCount.toString()),
        )
        .toString()

    /** What a refusal means; [text] is only searched for Google's reason code. */
    fun error(status: Int, text: String): DriveError {
        val reasons = parse(text) { json ->
            json.getJSONObject("error").optJSONArray("errors")?.objects()?.map { it.optString("reason") }
        }.orEmpty()
        return when {
            status == HTTP_UNAUTHORIZED -> DriveError.ACCESS_LOST
            status == HTTP_NOT_FOUND || status == HTTP_GONE -> DriveError.NOT_FOUND
            reasons.any { it in FULL_REASONS } -> DriveError.DRIVE_FULL
            status == HTTP_TOO_MANY_REQUESTS || reasons.any { it in BUSY_REASONS } -> DriveError.SERVER
            status == HTTP_FORBIDDEN -> DriveError.ACCESS_LOST
            status >= HTTP_SERVER_ERROR -> DriveError.SERVER
            else -> DriveError.BAD_RESPONSE
        }
    }

    // --- State file ---

    /** [encrypt] seals the key; everything else is no secret and survives an unreadable key. */
    fun encodeState(state: DriveBackupState, encrypt: (ByteArray) -> ByteArray): String = JSONObject().apply {
        putOpt("account", state.account)
        putOpt("key", state.key?.let { encrypt(encodeKey(it)).toBase64() })
        putOpt("phoneId", state.phoneId)
        put("automatic", state.isAutomatic)
        put("mobileData", state.usesMobileData)
        putOpt("last", state.last?.let(::encodeInfo))
        putOpt("lastFileId", state.lastFileId)
        putOpt("stamps", state.stamps?.let(::encodeStamps))
        putOpt("pending", state.pending?.let(::encodePending))
        putOpt("problem", state.problem?.name)
        putOpt("unsafeSince", state.unsafeSinceMs)
        putOpt("passwordSetAt", state.passwordSetAtMs)
        put("passwordChecked", state.isPasswordChecked)
    }.toString()

    /** [decrypt] gives null when the phone's Keystore cannot open the key any more. */
    fun decodeState(text: String, decrypt: (ByteArray) -> ByteArray?): DriveBackupState? = parse(text) { json ->
        DriveBackupState(
            account = json.text("account"),
            key = json.text("key")?.fromBase64()?.let(decrypt)?.toString(Charsets.UTF_8)?.let(::decodeKey),
            phoneId = json.text("phoneId"),
            isAutomatic = json.optBoolean("automatic", true),
            usesMobileData = json.optBoolean("mobileData"),
            last = json.optJSONObject("last")?.let(::decodeInfo),
            lastFileId = json.text("lastFileId"),
            stamps = json.optJSONObject("stamps")?.let(::decodeStamps),
            pending = json.optJSONObject("pending")?.let(::decodePending),
            problem = DriveError.entries.firstOrNull { it.name == json.optString("problem") },
            unsafeSinceMs = json.number("unsafeSince"),
            passwordSetAtMs = json.number("passwordSetAt"),
            isPasswordChecked = json.optBoolean("passwordChecked"),
        )
    }

    private fun encodeKey(key: BackupKey): ByteArray = JSONObject()
        .put("key", key.key.toBase64())
        .put("salt", key.salt.toBase64())
        .put("iterations", key.iterations)
        .toString()
        .toByteArray(Charsets.UTF_8)

    private fun decodeKey(text: String): BackupKey? = parse(text) { json ->
        val key = json.getString("key").fromBase64()
        val salt = json.getString("salt").fromBase64()
        if (key == null || salt == null) null else BackupKey(key, salt, json.getInt("iterations"))
    }

    private fun encodeInfo(info: DriveBackupInfo) =
        JSONObject().put("at", info.atMs).put(RIDES, info.rideCount).put("size", info.sizeBytes)

    private fun decodeInfo(json: JSONObject) =
        DriveBackupInfo(json.getLong("at"), json.getInt(RIDES), json.getLong("size"))

    private fun encodeStamps(stamps: DriveStamps) = JSONObject().put(RIDES, stamps.rides).put("all", stamps.all)

    private fun decodeStamps(json: JSONObject) = DriveStamps(json.getString(RIDES), json.getString("all"))

    private fun encodePending(pending: PendingDriveUpload) = JSONObject()
        .put("id", pending.fileId)
        .put("stamps", encodeStamps(pending.stamps))
        .put("info", encodeInfo(pending.info))
        .put("sha256", pending.sha256)

    private fun decodePending(json: JSONObject) = PendingDriveUpload(
        json.getString("id"),
        decodeStamps(json.getJSONObject("stamps")),
        decodeInfo(json.getJSONObject("info")),
        json.getString("sha256"),
    )

    private fun JSONObject.text(key: String): String? = optString(key).ifEmpty { null }

    private fun JSONObject.number(key: String): Long? = if (has(key)) optLong(key) else null

    private fun JSONArray.objects(): List<JSONObject> = (0 until length()).mapNotNull(::optJSONObject)

    private fun ByteArray.toBase64(): String = Base64.getEncoder().encodeToString(this)

    private fun String.fromBase64(): ByteArray? = try {
        Base64.getDecoder().decode(this)
    } catch (_: IllegalArgumentException) {
        null
    }

    private fun String.toEpochMs(): Long? = try {
        Instant.parse(this).toEpochMilli()
    } catch (_: DateTimeParseException) {
        null
    }

    private inline fun <T> parse(text: String, block: (JSONObject) -> T?): T? = try {
        block(JSONObject(text))
    } catch (_: JSONException) {
        null
    }

    private const val HTTP_UNAUTHORIZED = 401
    private const val HTTP_FORBIDDEN = 403
    private const val HTTP_NOT_FOUND = 404
    private const val HTTP_GONE = 410
    private const val HTTP_TOO_MANY_REQUESTS = 429
    private const val HTTP_SERVER_ERROR = 500
}
