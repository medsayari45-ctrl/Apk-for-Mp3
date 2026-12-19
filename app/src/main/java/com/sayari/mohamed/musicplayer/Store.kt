package com.sayari.mohamed.musicplayer

import android.content.Context
import com.sayari.mohamed.musicplayer.data.model.YtLink
import org.json.JSONArray
import org.json.JSONObject

class Store(ctx: Context) {
    private val moved = ctx.getSharedPreferences("moved", Context.MODE_PRIVATE)
    private val meta = ctx.getSharedPreferences("sayari", Context.MODE_PRIVATE)
    val genreCache = ctx.getSharedPreferences("genres", Context.MODE_PRIVATE)

    private fun strings(key: String): MutableSet<String> =
        HashSet(meta.getStringSet(key, emptySet()) ?: emptySet())

    private fun put(key: String, v: Set<String>) {
        meta.edit().putStringSet(key, HashSet(v)).apply()
    }

    private fun parse(csv: String?): List<Long> =
        csv?.split(",")?.mapNotNull { it.toLongOrNull() } ?: emptyList()

    fun folderOf(id: Long): String? = moved.getString("$id", null)

    fun moveTo(ids: Collection<Long>, folder: String) {
        val e = moved.edit()
        ids.forEach { e.putString("$it", folder) }
        e.apply()
    }

    fun customFolders(): Set<String> = strings("folders")

    fun addFolder(name: String) {
        val s = strings("folders"); s.add(name); put("folders", s)
    }

    fun removeFolder(name: String) {
        val s = strings("folders"); s.remove(name); put("folders", s)
        val e = moved.edit()
        moved.all.forEach { (k, v) -> if (v == name) e.remove(k) }
        e.apply()
    }

    private var fav: MutableSet<Long> = strings("fav").mapNotNull { it.toLongOrNull() }.toMutableSet()
    private var hid: MutableSet<Long> = strings("hid").mapNotNull { it.toLongOrNull() }.toMutableSet()

    fun isFav(id: Long) = id in fav

    fun setFav(ids: Collection<Long>, on: Boolean) {
        if (on) fav.addAll(ids) else fav.removeAll(ids.toSet())
        put("fav", fav.map { it.toString() }.toSet())
    }

    fun toggleFav(id: Long) = setFav(listOf(id), id !in fav)

    fun playlistNames(): List<String> = strings("playlists").sorted()

    fun createPlaylist(name: String): Boolean {
        val s = strings("playlists")
        if (!s.add(name)) return false
        put("playlists", s); return true
    }

    fun deletePlaylist(name: String) {
        val s = strings("playlists"); s.remove(name); put("playlists", s)
        meta.edit().remove("pl_$name").apply()
    }

    fun playlistIds(name: String): List<Long> = parse(meta.getString("pl_$name", null))

    fun addToPlaylist(name: String, add: Collection<Long>) {
        val cur = playlistIds(name).toMutableList()
        add.forEach { if (it !in cur) cur.add(it) }
        meta.edit().putString("pl_$name", cur.joinToString(",")).apply()
    }

    fun removeFromPlaylist(name: String, remove: Collection<Long>) {
        val r = remove.toSet()
        meta.edit().putString("pl_$name",
            playlistIds(name).filter { it !in r }.joinToString(",")).apply()
    }

    fun renamePlaylist(old: String, newName: String): Boolean {
        if (old == newName) return true
        val s = strings("playlists")
        if (newName in s) return false
        val ids = playlistIds(old)
        s.remove(old); s.add(newName); put("playlists", s)
        meta.edit().remove("pl_$old")
            .putString("pl_$newName", ids.joinToString(",")).apply()
        return true
    }

    fun duplicatePlaylist(name: String): String {
        val s = strings("playlists")
        var n = "$name (نسخة)"; var i = 2
        while (n in s) { n = "$name (نسخة $i)"; i++ }
        s.add(n); put("playlists", s)
        meta.edit().putString("pl_$n", playlistIds(name).joinToString(",")).apply()
        return n
    }

    fun moveInPlaylist(name: String, id: Long, delta: Int) {
        val l = playlistIds(name).toMutableList()
        val i = l.indexOf(id); val j = i + delta
        if (i < 0 || j < 0 || j >= l.size) return
        l.removeAt(i); l.add(j, id)
        meta.edit().putString("pl_$name", l.joinToString(",")).apply()
    }

    fun saveQueue(ids: List<Long>, index: Int, pos: Long) {
        meta.edit()
            .putString("q_ids", ids.joinToString(","))
            .putInt("q_idx", index)
            .putLong("q_pos", pos)
            .apply()
    }

    fun queueIds(): List<Long> = parse(meta.getString("q_ids", null))
    fun queueIndex() = meta.getInt("q_idx", 0)
    fun queuePos() = meta.getLong("q_pos", 0L)

    fun plays(id: Long) = meta.getInt("p_$id", 0)
    fun recent(): List<Long> = parse(meta.getString("recent", null))

    fun countPlay(id: Long) {
        val list = (listOf(id) + recent().filter { it != id }).take(30)
        meta.edit()
            .putInt("p_$id", plays(id) + 1)
            .putString("recent", list.joinToString(","))
            .apply()
    }

    fun clearStats() {
        val e = meta.edit()
        meta.all.keys.filter { it.startsWith("p_") }.forEach { e.remove(it) }
        e.remove("recent"); e.apply()
    }

    fun ytLinks(): List<YtLink> = (meta.getString("yt", null) ?: "")
        .split("\n").mapNotNull { line ->
            val p = line.split("|", limit = 4)
            if (p.size >= 3 && p[1].isNotEmpty()) {
                YtLink(
                    list = p[0] == "l",
                    id = p[1],
                    title = p[2],
                    count = p.getOrNull(3)?.toIntOrNull() ?: 1
                )
            } else null
        }

    private fun saveYt(all: List<YtLink>) {
        meta.edit().putString("yt",
            all.take(20).joinToString("\n") {
                "${if (it.list) "l" else "v"}|${it.id}|${it.title.replace("\n", " ")}|${it.count}"
            }
        ).apply()
    }

    fun addYt(link: YtLink) {
        val old = ytLinks()
        val title = link.title.ifBlank {
            old.firstOrNull { it.id == link.id }?.title ?: ""
        }
        saveYt(listOf(link.copy(title = title)) + old.filter { it.id != link.id })
    }

    fun removeYt(id: String) { saveYt(ytLinks().filter { it.id != id }) }

    fun isHidden(id: Long) = id in hid

    fun setHidden(ids: Collection<Long>, on: Boolean) {
        if (on) hid.addAll(ids) else hid.removeAll(ids.toSet())
        put("hid", hid.map { it.toString() }.toSet())
    }

    fun tagOf(id: Long): Pair<String, String>? =
        meta.getString("tg_$id", null)?.split("\u0001", limit = 2)
            ?.takeIf { it.size == 2 }?.let { it[0] to it[1] }

    fun setTag(id: Long, title: String, artist: String) {
        meta.edit().putString("tg_$id", "$title\u0001$artist").apply()
    }

    fun clearTag(id: Long) { meta.edit().remove("tg_$id").apply() }

    fun coverOf(id: Long): String? = meta.getString("cv_$id", null)

    fun setCover(id: Long, path: String?) {
        if (path == null) meta.edit().remove("cv_$id").apply()
        else meta.edit().putString("cv_$id", path).apply()
    }

    var eqPreset: Int
        get() = meta.getInt("eq", -1)
        set(v) { meta.edit().putInt("eq", v).apply() }

    var bass: Int
        get() = meta.getInt("bass", 0)
        set(v) { meta.edit().putInt("bass", v).apply() }

    var speed: Float
        get() = meta.getFloat("speed", 1f)
        set(v) { meta.edit().putFloat("speed", v).apply() }

    var fade: Boolean
        get() = meta.getBoolean("fade", false)
        set(v) { meta.edit().putBoolean("fade", v).apply() }

    var rgain: Boolean
        get() = meta.getBoolean("rgain", true)
        set(v) { meta.edit().putBoolean("rgain", v).apply() }

    var lang: String
        get() = meta.getString("lang", "ar") ?: "ar"
        set(v) { meta.edit().putString("lang", v).apply() }

    var dynTheme: Boolean
        get() = meta.getBoolean("dyn", true)
        set(v) { meta.edit().putBoolean("dyn", v).apply() }

    var ytQuality: String
        get() = meta.getString("ytq", "MEDIUM") ?: "MEDIUM"
        set(v) { meta.edit().putString("ytq", v).apply() }

    private fun stores() = listOf("sayari" to meta, "moved" to moved)

    fun exportJson(): String {
        val root = JSONObject()
        root.put("app", "sayari"); root.put("version", 1)
        root.put("author", "SAYARI Mohamed")
        root.put("copyright", "© 2026 SAYARI Mohamed")
        for ((name, p) in stores()) {
            val o = JSONObject()
            for ((k, v) in p.all) {
                val e = JSONObject()
                when (v) {
                    is String -> { e.put("t", "s"); e.put("v", v) }
                    is Int -> { e.put("t", "i"); e.put("v", v) }
                    is Long -> { e.put("t", "l"); e.put("v", v) }
                    is Boolean -> { e.put("t", "b"); e.put("v", v) }
                    is Float -> { e.put("t", "f"); e.put("v", v.toDouble()) }
                    is Set<*> -> {
                        e.put("t", "a")
                        e.put("v", JSONArray(v.map { it.toString() }))
                    }
                    else -> continue
                }
                o.put(k ?: continue, e)
            }
            root.put(name, o)
        }
        return root.toString(2)
    }

    fun importJson(text: String): Boolean {
        val root = try { JSONObject(text) } catch (e: Exception) { return false }
        if (root.optString("app") != "sayari") return false
        for ((name, p) in stores()) {
            val o = root.optJSONObject(name) ?: continue
            for (k in o.keys()) {
                val e = o.optJSONObject(k) ?: return false
                val t = e.optString("t")
                if (t !in listOf("s", "i", "l", "b", "f", "a")) return false
            }
        }
        for ((name, p) in stores()) {
            val o = root.optJSONObject(name) ?: continue
            val ed = p.edit(); ed.clear()
            for (k in o.keys()) {
                val e = o.optJSONObject(k) ?: continue
                when (e.optString("t")) {
                    "s" -> ed.putString(k, e.optString("v"))
                    "i" -> ed.putInt(k, e.optInt("v"))
                    "l" -> ed.putLong(k, e.optLong("v"))
                    "b" -> ed.putBoolean(k, e.optBoolean("v"))
                    "f" -> ed.putFloat(k, e.optDouble("v").toFloat())
                    "a" -> {
                        val arr = e.optJSONArray("v") ?: JSONArray()
                        ed.putStringSet(k, HashSet(
                            (0 until arr.length()).map { arr.getString(it) }))
                    }
                }
            }
            ed.apply()
        }
        fav = strings("fav").mapNotNull { it.toLongOrNull() }.toMutableSet()
        hid = strings("hid").mapNotNull { it.toLongOrNull() }.toMutableSet()
        return true
    }

    var sleepAt: Long
        get() = meta.getLong("sleep", 0L)
        set(v) { meta.edit().putLong("sleep", v).apply() }
}
