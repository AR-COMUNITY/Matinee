package my.id.arifzyn.matinee.backup.data

import java.util.Base64
import my.id.arifzyn.matinee.core.playback.SourceType
import my.id.arifzyn.matinee.history.data.WatchedVideo
import my.id.arifzyn.matinee.online.data.HeadersCheck
import my.id.arifzyn.matinee.online.data.SavedLink
import my.id.arifzyn.matinee.online.data.UrlCheck
import my.id.arifzyn.matinee.online.data.checkHeaders
import my.id.arifzyn.matinee.online.data.checkUrl
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

sealed interface BackupReading {
    class Content(val content: BackupContent) : BackupReading
    data object NeedsPassword : BackupReading
    data object WrongPassword : BackupReading
    data object NotABackup : BackupReading

    /** Made by a later version of the app. */
    data object TooNew : BackupReading
}

/** The backup file: JSON, with the content as an encrypted text when there is a password. */
object BackupFormat {

    private const val VERSION = 1
    private const val APP = "matinee-backup"

    fun write(content: BackupContent, password: String?): ByteArray {
        val file = JSONObject().put("app", APP).put("version", VERSION)
        val json = content.toJson()
        if (password == null) {
            file.put("content", json)
        } else {
            val data = BackupCipher.encrypt(json.toString().toByteArray(), password)
            file.put("salt", data.salt.toBase64())
                .put("iv", data.iv.toBase64())
                .put("iterations", data.iterations)
                .put("encrypted", data.bytes.toBase64())
        }
        return file.toString().toByteArray()
    }

    fun read(bytes: ByteArray, password: String?): BackupReading = try {
        val file = JSONObject(bytes.decodeToString().removePrefix("\uFEFF"))
        when {
            file.optString("app") != APP -> BackupReading.NotABackup
            file.getInt("version") > VERSION -> BackupReading.TooNew
            !file.has("encrypted") -> BackupReading.Content(file.getJSONObject("content").toContent())
            password == null -> BackupReading.NeedsPassword
            else -> {
                val data = EncryptedData(
                    salt = file.getString("salt").fromBase64(),
                    iv = file.getString("iv").fromBase64(),
                    iterations = file.getInt("iterations"),
                    bytes = file.getString("encrypted").fromBase64(),
                )
                BackupCipher.decrypt(data, password)
                    ?.let { BackupReading.Content(JSONObject(it.decodeToString()).toContent()) }
                    ?: BackupReading.WrongPassword
            }
        }
    } catch (_: JSONException) {
        BackupReading.NotABackup
    } catch (_: IllegalArgumentException) {
        // Broken Base64.
        BackupReading.NotABackup
    }

    private fun BackupContent.toJson() = JSONObject()
        .put("createdAtMs", createdAtMs)
        .put("links", JSONArray(links.map { it.toJson() }))
        .put("history", JSONArray(history.map { it.toJson() }))
        .put(
            "favorites",
            JSONArray(favorites.map { JSONObject().put("file", it.file.toJson()).put("addedAtMs", it.dateAddedMs) }),
        )

    private fun JSONObject.toContent() = BackupContent(
        createdAtMs = getLong("createdAtMs"),
        links = getJSONArray("links").readEach { it.toLink() },
        history = getJSONArray("history").readEach { it.toWatch() },
        favorites = getJSONArray("favorites").readEach {
            BackupFavorite(it.getJSONObject("file").toFile(), it.getLong("addedAtMs"))
        },
    )

    private fun SavedLink.toJson() = JSONObject()
        .put("name", name)
        .put("url", url)
        .put("type", type.name)
        .put("headers", JSONObject(headers))
        .put("addedAtMs", dateAddedMs)

    private fun JSONObject.toLink(): SavedLink? {
        return SavedLink(
            name = getString("name"),
            url = readUrl() ?: return null,
            type = readOnlineType() ?: return null,
            headers = readHeaders() ?: return null,
            dateAddedMs = getLong("addedAtMs"),
        )
    }

    private fun BackupWatch.toJson() = JSONObject()
        .put("title", video.title)
        .put("positionMs", video.positionMs)
        // Leaves the entry out when it is null.
        .put("durationMs", video.durationMs)
        .put("finished", video.finished)
        .put("watchedAtMs", video.watchedAtMs)
        .apply {
            if (file != null) {
                put("file", file.toJson())
            } else {
                put("url", video.uri).put("type", video.type.name).put("headers", JSONObject(video.headers))
            }
        }

    private fun JSONObject.toWatch(): BackupWatch? {
        val file = optJSONObject("file")?.toFile()
        // The file is found again while restoring, which also gives the ID.
        val address = if (file != null) "" else readUrl() ?: return null
        val video = WatchedVideo(
            id = address,
            title = getString("title"),
            uri = address,
            type = if (file != null) SourceType.Local else readOnlineType() ?: return null,
            headers = if (file != null) emptyMap() else readHeaders() ?: return null,
            positionMs = getLong("positionMs").coerceAtLeast(0),
            durationMs = if (has("durationMs")) getLong("durationMs").takeIf { it > 0 } else null,
            finished = getBoolean("finished"),
            watchedAtMs = getLong("watchedAtMs"),
        )
        return BackupWatch(video, file)
    }

    private fun LocalFile.toJson() = JSONObject()
        .put("name", name)
        .put("sizeBytes", sizeBytes)
        .put("folder", folder)
        .put("mediaId", mediaId)

    private fun JSONObject.toFile() = LocalFile(
        name = getString("name"),
        sizeBytes = getLong("sizeBytes"),
        folder = getString("folder"),
        mediaId = getLong("mediaId"),
    )

    // A file can be edited by hand. So links pass the same checks as those that are typed in,
    // and nothing but http and https gets through.
    private fun JSONObject.readUrl(): String? = (checkUrl(getString("url")) as? UrlCheck.Valid)?.url?.full

    private fun JSONObject.readOnlineType(): SourceType? =
        SourceType.entries.find { it.name == getString("type") && it != SourceType.Local }

    private fun JSONObject.readHeaders(): Map<String, String>? {
        val headers = getJSONObject("headers")
        val pairs = headers.keys().asSequence().map { it to headers.getString(it) }.toList()
        return (checkHeaders(pairs) as? HeadersCheck.Valid)?.headers
    }

    /** Leaves out entries that cannot be read, so one of them does not cost all the others. */
    private fun <T> JSONArray.readEach(read: (JSONObject) -> T?): List<T> = (0 until length()).mapNotNull { index ->
        try {
            read(getJSONObject(index))
        } catch (_: JSONException) {
            null
        }
    }

    private fun ByteArray.toBase64(): String = Base64.getEncoder().encodeToString(this)
    private fun String.fromBase64(): ByteArray = Base64.getDecoder().decode(this)
}
