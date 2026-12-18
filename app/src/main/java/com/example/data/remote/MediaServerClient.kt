package com.example.data.remote

import android.util.Xml
import com.example.data.local.MediaServerEntity
import com.example.data.scanner.ScannedVideoFile
import com.example.data.scanner.VideoFormatCatalog
import okhttp3.Credentials
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import java.io.StringReader
import java.net.URI
import java.net.URLDecoder
import java.util.concurrent.TimeUnit

data class ServerSyncResult(
    val server: MediaServerEntity,
    val videos: List<ScannedVideoFile>
)

enum class MediaServerType(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val defaultHintUrl: String
) {
    JELLYFIN("JELLYFIN", "Jellyfin", "Open-source self-hosted media server", "http://192.168.1.100:8096"),
    EMBY("EMBY", "Emby", "Personal media server streaming", "http://192.168.1.100:8096"),
    PLEX("PLEX", "Plex", "Plex Media Server over LAN or WAN", "http://192.168.1.100:32400"),
    WEBDAV("WEBDAV", "WebDAV / Alist", "NAS, Alist, Synology or Cloud WebDAV", "https://dav.example.com/movies"),
    HTTP("HTTP", "Direct Stream URL", "MP4, MKV, AVI, HLS (.m3u8), DASH (.mpd), RTSP", "https://example.com/video.mkv")
}

class MediaServerClient {
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    fun fetchServerLibrary(
        serverType: MediaServerType,
        name: String,
        rawUrl: String,
        username: String,
        secret: String
    ): Result<ServerSyncResult> {
        val cleanUrl = normalizeUrl(rawUrl)
        if (cleanUrl.isBlank()) {
            return Result.failure(IllegalArgumentException("Please enter a valid server URL."))
        }
        return runCatching {
            when (serverType) {
                MediaServerType.JELLYFIN -> syncJellyfinOrEmby(
                    isEmby = false,
                    name = name.ifBlank { "Jellyfin Server" },
                    baseUrl = cleanUrl,
                    username = username.trim(),
                    secret = secret.trim()
                )
                MediaServerType.EMBY -> syncJellyfinOrEmby(
                    isEmby = true,
                    name = name.ifBlank { "Emby Server" },
                    baseUrl = cleanUrl,
                    username = username.trim(),
                    secret = secret.trim()
                )
                MediaServerType.PLEX -> syncPlex(
                    name = name.ifBlank { "Plex Server" },
                    baseUrl = cleanUrl,
                    token = secret.trim()
                )
                MediaServerType.WEBDAV -> syncWebDav(
                    name = name.ifBlank { "WebDAV Share" },
                    baseUrl = cleanUrl,
                    username = username.trim(),
                    password = secret
                )
                MediaServerType.HTTP -> syncDirectUrl(
                    name = name.ifBlank { "Direct Stream" },
                    videoUrl = cleanUrl
                )
            }
        }
    }

    private fun syncDirectUrl(name: String, videoUrl: String): ServerSyncResult {
        val fileName = runCatching {
            val path = URI(videoUrl).path ?: ""
            URLDecoder.decode(path.substringAfterLast('/'), "UTF-8")
        }.getOrNull().orEmpty().ifBlank { "$name.mp4" }

        val scanned = listOf(
            ScannedVideoFile(
                uriString = videoUrl,
                displayPath = "/Movies/$fileName",
                fileName = fileName,
                fileSizeBytes = 0L,
                partialHash = "http_${videoUrl.hashCode()}"
            )
        )
        return ServerSyncResult(
            server = MediaServerEntity(
                name = name,
                serverType = MediaServerType.HTTP.id,
                baseUrl = videoUrl,
                itemCount = scanned.size
            ),
            videos = scanned
        )
    }

    private fun syncJellyfinOrEmby(
        isEmby: Boolean,
        name: String,
        baseUrl: String,
        username: String,
        secret: String
    ): ServerSyncResult {
        val prefix = if (isEmby && !baseUrl.endsWith("/emby")) "$baseUrl/emby" else baseUrl
        var token = ""
        var userId = ""

        // If username is provided, authenticate; otherwise treat `secret` as API Key
        if (username.isNotBlank()) {
            val authJson = JSONObject()
                .put("Username", username)
                .put("Pw", secret)
                .toString()
            val authReq = Request.Builder()
                .url("$prefix/Users/AuthenticateByName")
                .addHeader(
                    "X-Emby-Authorization",
                    "MediaBrowser Client=\"FoxPlayer\", Device=\"Android\", DeviceId=\"foxplayer-android\", Version=\"1.0\""
                )
                .post(authJson.toRequestBody("application/json".toMediaType()))
                .build()
            client.newCall(authReq).execute().use { resp ->
                if (!resp.isSuccessful) error("${if (isEmby) "Emby" else "Jellyfin"} login failed (HTTP ${resp.code})")
                val obj = JSONObject(resp.body?.string().orEmpty())
                token = obj.optString("AccessToken")
                userId = obj.optJSONObject("User")?.optString("Id").orEmpty()
            }
        } else {
            token = secret
        }

        if (token.isBlank()) {
            error("Provide either Username + Password or an API Key.")
        }

        val itemsUrl = if (userId.isNotBlank()) {
            "$prefix/Users/$userId/Items?Recursive=true&IncludeItemTypes=Movie,Episode&Fields=Path,MediaSources,Overview&Limit=250"
        } else {
            "$prefix/Items?Recursive=true&IncludeItemTypes=Movie,Episode&Fields=Path,MediaSources,Overview&Limit=250"
        }

        val req = Request.Builder()
            .url(itemsUrl)
            .addHeader("X-Emby-Token", token)
            .get()
            .build()

        val scanned = mutableListOf<ScannedVideoFile>()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) error("Failed to fetch items (HTTP ${resp.code})")
            val root = JSONObject(resp.body?.string().orEmpty())
            val items: JSONArray = root.optJSONArray("Items") ?: JSONArray()
            for (i in 0 until items.length()) {
                val item = items.getJSONObject(i)
                val id = item.optString("Id")
                if (id.isBlank()) continue
                val type = item.optString("Type")
                val itemName = item.optString("Name", "Video")
                val seriesName = item.optString("SeriesName")
                val seasonNum = item.optInt("ParentIndexNumber", 1)
                val epNum = item.optInt("IndexNumber", 1)
                val year = item.optInt("ProductionYear", 0).takeIf { it in 1900..2099 }
                val rawPath = item.optString("Path")
                val ext = rawPath.substringAfterLast('.', "mkv").takeIf { it.length in 2..4 } ?: "mkv"

                val syntheticDisplay = if (type.equals("Episode", ignoreCase = true) && seriesName.isNotBlank()) {
                    val fileTitle = "%s.S%02dE%02d.%s.%s".format(seriesName, seasonNum, epNum, itemName, ext)
                    "/Series/$seriesName/Season $seasonNum/$fileTitle"
                } else {
                    val yrPart = if (year != null) ".$year" else ""
                    val fileTitle = "$itemName$yrPart.$ext"
                    "/Movies/$fileTitle"
                }
                val fileName = syntheticDisplay.substringAfterLast('/')
                val sizeBytes = item.optJSONArray("MediaSources")
                    ?.optJSONObject(0)
                    ?.optLong("Size", 0L) ?: 0L
                val streamUrl = "$prefix/Videos/$id/stream?static=true&api_key=$token"

                scanned.add(
                    ScannedVideoFile(
                        uriString = streamUrl,
                        displayPath = syntheticDisplay,
                        fileName = fileName,
                        fileSizeBytes = sizeBytes,
                        partialHash = "srv_${id.hashCode()}"
                    )
                )
            }
        }

        return ServerSyncResult(
            server = MediaServerEntity(
                name = name,
                serverType = if (isEmby) MediaServerType.EMBY.id else MediaServerType.JELLYFIN.id,
                baseUrl = baseUrl,
                username = username,
                secret = secret,
                authToken = token,
                itemCount = scanned.size
            ),
            videos = scanned
        )
    }

    private fun syncPlex(
        name: String,
        baseUrl: String,
        token: String
    ): ServerSyncResult {
        if (token.isBlank()) error("Plex requires an X-Plex-Token.")
        val sectionsReq = Request.Builder()
            .url("$baseUrl/library/sections?X-Plex-Token=$token")
            .addHeader("Accept", "application/json")
            .get()
            .build()

        val sectionKeys = mutableListOf<String>()
        client.newCall(sectionsReq).execute().use { resp ->
            if (!resp.isSuccessful) error("Plex connection failed (HTTP ${resp.code})")
            val body = resp.body?.string().orEmpty()
            val dirs = JSONObject(body).optJSONObject("MediaContainer")?.optJSONArray("Directory") ?: JSONArray()
            for (i in 0 until dirs.length()) {
                val d = dirs.getJSONObject(i)
                val type = d.optString("type")
                if (type == "movie" || type == "show") {
                    sectionKeys += d.optString("key")
                }
            }
        }

        val scanned = mutableListOf<ScannedVideoFile>()
        for (secKey in sectionKeys) {
            val allReq = Request.Builder()
                .url("$baseUrl/library/sections/$secKey/all?X-Plex-Token=$token")
                .addHeader("Accept", "application/json")
                .get()
                .build()
            client.newCall(allReq).execute().use { resp ->
                if (!resp.isSuccessful) return@use
                val body = resp.body?.string().orEmpty()
                val container = JSONObject(body).optJSONObject("MediaContainer") ?: return@use
                val metadata = container.optJSONArray("Metadata") ?: JSONArray()
                for (i in 0 until metadata.length()) {
                    val m = metadata.getJSONObject(i)
                    val type = m.optString("type")
                    if (type == "show") {
                        // Fetch leaves (episodes) for this show
                        val ratingKey = m.optString("ratingKey")
                        val showTitle = m.optString("title")
                        val leavesReq = Request.Builder()
                            .url("$baseUrl/library/metadata/$ratingKey/allLeaves?X-Plex-Token=$token")
                            .addHeader("Accept", "application/json")
                            .get()
                            .build()
                        client.newCall(leavesReq).execute().use { lResp ->
                            if (!lResp.isSuccessful) return@use
                            val eps = JSONObject(lResp.body?.string().orEmpty())
                                .optJSONObject("MediaContainer")
                                ?.optJSONArray("Metadata") ?: JSONArray()
                            for (e in 0 until eps.length()) {
                                val epObj = eps.getJSONObject(e)
                                parsePlexVideoObject(baseUrl, token, epObj, showTitle)?.let { scanned.add(it) }
                            }
                        }
                    } else {
                        parsePlexVideoObject(baseUrl, token, m, null)?.let { scanned.add(it) }
                    }
                }
            }
        }

        return ServerSyncResult(
            server = MediaServerEntity(
                name = name,
                serverType = MediaServerType.PLEX.id,
                baseUrl = baseUrl,
                secret = token,
                authToken = token,
                itemCount = scanned.size
            ),
            videos = scanned
        )
    }

    private fun parsePlexVideoObject(
        baseUrl: String,
        token: String,
        obj: JSONObject,
        showTitleOverride: String?
    ): ScannedVideoFile? {
        val part = obj.optJSONArray("Media")
            ?.optJSONObject(0)
            ?.optJSONArray("Part")
            ?.optJSONObject(0) ?: return null
        val partKey = part.optString("key").takeIf { it.isNotBlank() } ?: return null
        val fileBytes = part.optLong("size", 0L)
        val rawTitle = obj.optString("title", "Video")
        val year = obj.optInt("year", 0).takeIf { it in 1900..2099 }
        val seasonNum = obj.optInt("parentIndex", 1)
        val epNum = obj.optInt("index", 1)
        val showName = showTitleOverride ?: obj.optString("grandparentTitle")

        val ext = part.optString("container", "mp4").ifBlank { "mp4" }
        val displayPath = if (showName.isNotBlank()) {
            val file = "%s.S%02dE%02d.%s.%s".format(showName, seasonNum, epNum, rawTitle, ext)
            "/Series/$showName/Season $seasonNum/$file"
        } else {
            val yr = if (year != null) ".$year" else ""
            "/Movies/$rawTitle$yr.$ext"
        }
        return ScannedVideoFile(
            uriString = "$baseUrl$partKey?X-Plex-Token=$token",
            displayPath = displayPath,
            fileName = displayPath.substringAfterLast('/'),
            fileSizeBytes = fileBytes,
            partialHash = "plex_${partKey.hashCode()}"
        )
    }

    private fun syncWebDav(
        name: String,
        baseUrl: String,
        username: String,
        password: String
    ): ServerSyncResult {
        val propfindBody = """
            <?xml version="1.0" encoding="utf-8" ?>
            <D:propfind xmlns:D="DAV:">
              <D:prop>
                <D:getcontentlength/>
                <D:resourcetype/>
              </D:prop>
            </D:propfind>
        """.trimIndent()

        val reqBuilder = Request.Builder()
            .url(baseUrl)
            .method("PROPFIND", propfindBody.toRequestBody("application/xml".toMediaType()))
            .addHeader("Depth", "2")
        if (username.isNotBlank()) {
            reqBuilder.addHeader("Authorization", Credentials.basic(username, password))
        }

        val hrefs = mutableListOf<Pair<String, Long>>()
        client.newCall(reqBuilder.build()).execute().use { resp ->
            if (!resp.isSuccessful && resp.code != 207) {
                error("WebDAV PROPFIND failed (HTTP ${resp.code})")
            }
            val xml = resp.body?.string().orEmpty()
            hrefs.addAll(parseWebDavResponses(xml))
        }

        val origin = runCatching {
            val u = URI(baseUrl)
            "${u.scheme}://${u.authority}"
        }.getOrDefault("")

        val scanned = hrefs.mapNotNull { (href, size) ->
            val decoded = runCatching { URLDecoder.decode(href, "UTF-8") }.getOrDefault(href)
            val ext = decoded.substringAfterLast('.', "").lowercase()
            if (!VideoFormatCatalog.isVideoExtension(ext)) return@mapNotNull null

            val fullUrl = when {
                href.startsWith("http://") || href.startsWith("https://") -> href
                href.startsWith("/") -> "$origin$href"
                else -> "$baseUrl/$href"
            }
            val cleanName = decoded.trimEnd('/').substringAfterLast('/')
            val parentFolder = decoded.trimEnd('/').substringBeforeLast('/', "").substringAfterLast('/')
            val displayPath = if (parentFolder.isNotBlank()) "/$parentFolder/$cleanName" else "/$cleanName"

            ScannedVideoFile(
                uriString = fullUrl,
                displayPath = displayPath,
                fileName = cleanName,
                fileSizeBytes = size,
                partialHash = "dav_${fullUrl.hashCode()}_$size"
            )
        }

        return ServerSyncResult(
            server = MediaServerEntity(
                name = name,
                serverType = MediaServerType.WEBDAV.id,
                baseUrl = baseUrl,
                username = username,
                secret = password,
                itemCount = scanned.size
            ),
            videos = scanned
        )
    }

    internal fun parseWebDavResponses(xmlText: String): List<Pair<String, Long>> {
        val results = mutableListOf<Pair<String, Long>>()
        if (xmlText.isBlank()) return results
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, true)
        parser.setInput(StringReader(xmlText))

        var currentHref = ""
        var currentSize = 0L
        var isCollection = false
        var currentTag = ""

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    currentTag = parser.name?.lowercase().orEmpty()
                    if (currentTag == "response") {
                        currentHref = ""
                        currentSize = 0L
                        isCollection = false
                    } else if (currentTag == "collection") {
                        isCollection = true
                    }
                }
                XmlPullParser.TEXT -> {
                    val text = parser.text?.trim().orEmpty()
                    if (text.isNotEmpty()) {
                        when (currentTag) {
                            "href" -> currentHref = text
                            "getcontentlength" -> currentSize = text.toLongOrNull() ?: currentSize
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    if (parser.name.equals("response", ignoreCase = true)) {
                        if (!isCollection && currentHref.isNotBlank()) {
                            results += currentHref to currentSize
                        }
                    }
                    currentTag = ""
                }
            }
            event = parser.next()
        }
        return results
    }

    private fun normalizeUrl(raw: String): String {
        val trimmed = raw.trim().trimEnd('/')
        if (trimmed.isBlank()) return ""
        return if (trimmed.startsWith("http://") ||
            trimmed.startsWith("https://") ||
            trimmed.startsWith("rtsp://")
        ) {
            trimmed
        } else {
            "http://$trimmed"
        }
    }
}
