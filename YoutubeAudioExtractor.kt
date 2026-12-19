package com.sayari.mohamed.musicplayer.youtube

import android.content.Context
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

object YoutubeAudioExtractor {

    data class AudioInfo(
        val url: String,
        val title: String,
        val artist: String,
        val duration: Long
    )

    enum class Quality(val label: String, val format: String) {
        LOW("128 kbps", "bestaudio[abr<=128]/bestaudio[ext=m4a]/bestaudio"),
        MEDIUM("192 kbps", "bestaudio[abr<=192]/bestaudio[ext=m4a]/bestaudio"),
        HIGH("256 kbps", "bestaudio[abr<=256]/bestaudio[ext=m4a]/bestaudio"),
        BEST("أفضل جودة", "bestaudio[ext=m4a]/bestaudio")
    }

    @Volatile var lastError: String = ""
    private var initialized = false
    private lateinit var cacheFile: File
    private var quality: Quality = Quality.MEDIUM

    private data class CachedAudio(
        val url: String, val title: String, val artist: String,
        val duration: Long, val timestamp: Long
    )

    private val cache = mutableMapOf<String, CachedAudio>()

    fun init(context: Context) {
        if (initialized) return
        try {
            YoutubeDL.getInstance().init(context)
            cacheFile = File(context.cacheDir, "yt_cache.json")
            loadCache()
            initialized = true
            val app = context.applicationContext
            Thread {
                try { YoutubeDL.getInstance().updateYoutubeDL(app) }
                catch (e: Exception) { lastError = "update: " + (e.message ?: e.javaClass.simpleName) }
            }.start()
        } catch (e: Exception) { e.printStackTrace() }
    }

    fun setQuality(q: Quality) { quality = q; saveCache() }
    fun getQuality(): Quality = quality

    suspend fun extract(videoUrl: String): AudioInfo? = withContext(Dispatchers.IO) {
        getFromCache(videoUrl)?.let { cached ->
            if (isUrlValid(cached.url)) return@withContext cached
        }
        try {
            val request = YoutubeDLRequest(videoUrl)
            request.addOption("-f", quality.format)
            request.addOption("--no-playlist")
            request.addOption("--no-warnings")
            val info = YoutubeDL.getInstance().getInfo(request)
            val audio = AudioInfo(
                url = info.url ?: throw IllegalStateException("no url"),
                title = info.title ?: "Unknown",
                artist = info.uploader ?: "Unknown",
                duration = (info.duration ?: 0) * 1000L
            )
            saveToCache(videoUrl, audio)
            lastError = ""
            audio
        } catch (e: Exception) {
            e.printStackTrace()
            val msg = e.message.orEmpty()
            lastError = (msg.lines().firstOrNull { it.contains("ERROR") }
                ?: msg.lines().firstOrNull { it.isNotBlank() }
                ?: e.javaClass.simpleName).take(300)
            null
        }
    }

    suspend fun extractPlaylist(playlistUrl: String): List<AudioInfo> =
        withContext(Dispatchers.IO) {
            try {
                val listRequest = YoutubeDLRequest(playlistUrl)
                listRequest.addOption("--flat-playlist")
                listRequest.addOption("--no-warnings")
                listRequest.addOption("-J")
                val result = YoutubeDL.getInstance().execute(listRequest, null, null)
                val ids = parsePlaylistIds(result.out)
                val results = mutableListOf<AudioInfo>()
                for (id in ids.take(50)) {
                    val url = "https://www.youtube.com/watch?v=$id"
                    extract(url)?.let { results.add(it) }
                }
                results
            } catch (e: Exception) { e.printStackTrace(); emptyList() }
        }

    private fun parsePlaylistIds(json: String): List<String> {
        return try {
            val root = JSONObject(json)
            val entries = root.optJSONArray("entries") ?: return emptyList()
            val ids = mutableListOf<String>()
            for (i in 0 until entries.length()) {
                val entry = entries.optJSONObject(i) ?: continue
                entry.optString("id").takeIf { it.isNotEmpty() }?.let { ids.add(it) }
            }
            ids
        } catch (e: Exception) { emptyList() }
    }

    private fun loadCache() {
        try {
            if (!cacheFile.exists()) return
            val json = JSONObject(cacheFile.readText())
            val keys = json.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val obj = json.optJSONObject(key) ?: continue
                cache[key] = CachedAudio(
                    url = obj.optString("url"), title = obj.optString("title"),
                    artist = obj.optString("artist"), duration = obj.optLong("duration"),
                    timestamp = obj.optLong("timestamp")
                )
            }
        } catch (e: Exception) { e.printStackTrace() }
    }

    private fun saveCache() {
        try {
            val json = JSONObject()
            val now = System.currentTimeMillis()
            val toRemove = cache.filter { now - it.value.timestamp > 3_600_000L }.keys
            toRemove.forEach { cache.remove(it) }
            cache.forEach { (key, value) ->
                json.put(key, JSONObject().apply {
                    put("url", value.url); put("title", value.title)
                    put("artist", value.artist); put("duration", value.duration)
                    put("timestamp", value.timestamp)
                })
            }
            cacheFile.writeText(json.toString())
        } catch (e: Exception) { e.printStackTrace() }
    }

    private fun getFromCache(videoUrl: String): AudioInfo? {
        val key = extractVideoId(videoUrl) ?: return null
        val cached = cache[key] ?: return null
        if (System.currentTimeMillis() - cached.timestamp > 3_600_000L) {
            cache.remove(key); return null
        }
        return AudioInfo(cached.url, cached.title, cached.artist, cached.duration)
    }

    private fun saveToCache(videoUrl: String, info: AudioInfo) {
        val key = extractVideoId(videoUrl) ?: return
        cache[key] = CachedAudio(
            url = info.url, title = info.title, artist = info.artist,
            duration = info.duration, timestamp = System.currentTimeMillis()
        )
        saveCache()
    }

    private fun extractVideoId(url: String): String? {
        val regex = Regex("(?:v=|youtu\\.be/)([A-Za-z0-9_-]{11})")
        return regex.find(url)?.groupValues?.get(1)
    }

    private fun isUrlValid(url: String): Boolean {
        return try {
            val conn = URL(url).openConnection() as HttpURLConnection
            conn.requestMethod = "HEAD"
            conn.connectTimeout = 3000
            conn.readTimeout = 3000
            val code = conn.responseCode
            conn.disconnect()
            code in 200..299
        } catch (e: Exception) { false }
    }

    fun clearCache() {
        cache.clear()
        try { cacheFile.delete() } catch (e: Exception) {}
    }

    fun cacheSize(): Int = cache.size
}
