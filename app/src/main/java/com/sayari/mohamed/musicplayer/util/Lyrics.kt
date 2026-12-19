package com.sayari.mohamed.musicplayer.util

import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import com.sayari.mohamed.musicplayer.data.model.Song
import java.io.File
import java.io.InputStream

object Lyrics {
    private const val MAX_USLT_BYTES = 512_000
    data class Line(val t: Long, val text: String)

    fun saved(ctx: Context, id: Long): File =
        File(File(ctx.filesDir, "lyrics").apply { mkdirs() }, "$id.lrc")

    fun load(ctx: Context, s: Song): List<Line> {
        val f = saved(ctx, s.id)
        if (f.exists()) {
            parse(f.readText()).takeIf { it.isNotEmpty() }?.let { return it }
        }
        sibling(ctx, s)?.let { t ->
            parse(t).takeIf { it.isNotEmpty() }?.let { return it }
        }
        embedded(ctx, s)?.let { t ->
            parse(t).takeIf { it.isNotEmpty() }?.let { return it }
        }
        return emptyList()
    }

    fun parse(text: String): List<Line> {
        val rx = Regex("\\[(\\d{1,3}):(\\d{2})(?:[.:](\\d{1,3}))?]")
        val out = mutableListOf<Line>()
        for (raw in text.lines()) {
            val stamps = rx.findAll(raw).toList()
            val body = raw.replace(rx, "").trim()
            if (stamps.isEmpty()) {
                if (body.isNotEmpty() && !body.startsWith("["))
                    out.add(Line(-1L, body))
                continue
            }
            for (m in stamps) {
                val mm = m.groupValues[1].toLong()
                val ss = m.groupValues[2].toLong()
                val frac = m.groupValues[3]
                val ms = if (frac.isEmpty()) 0L
                else frac.padEnd(3, '0').take(3).toLong()
                out.add(Line((mm * 60 + ss) * 1000 + ms, body))
            }
        }
        return if (out.any { it.t >= 0 })
            out.filter { it.t >= 0 }.sortedBy { it.t }
        else out
    }

    private fun sibling(ctx: Context, s: Song): String? = try {
        ctx.contentResolver.query(
            Uri.parse(s.uri),
            arrayOf(MediaStore.Audio.Media.DATA),
            null, null, null
        )?.use { c ->
            if (!c.moveToFirst()) return@use null
            val path = c.getString(0) ?: return@use null
            val f = File(path.substringBeforeLast('.') + ".lrc")
            if (f.canRead()) f.readText() else null
        }
    } catch (e: Exception) { null }

    private fun embedded(ctx: Context, s: Song): String? = try {
        ctx.contentResolver.openInputStream(Uri.parse(s.uri))?.use { readUslt(it) }
    } catch (e: Exception) { null }

    private fun readFully(ins: InputStream, buf: ByteArray, len: Int): Boolean {
        var off = 0
        while (off < len) {
            val n = ins.read(buf, off, len - off)
            if (n < 0) return false
            off += n
        }
        return true
    }

    private fun be32(b: ByteArray, o: Int) =
        ((b[o].toInt() and 0xff) shl 24) or
                ((b[o + 1].toInt() and 0xff) shl 16) or
                ((b[o + 2].toInt() and 0xff) shl 8) or
                (b[o + 3].toInt() and 0xff)

    private fun synchsafe(b: ByteArray, o: Int) =
        ((b[o].toInt() and 0x7f) shl 21) or
                ((b[o + 1].toInt() and 0x7f) shl 14) or
                ((b[o + 2].toInt() and 0x7f) shl 7) or
                (b[o + 3].toInt() and 0x7f)

    private fun readUslt(ins: InputStream): String? {
        val h = ByteArray(10)
        if (!readFully(ins, h, 10)) return null
        if (h[0] != 'I'.code.toByte() ||
            h[1] != 'D'.code.toByte() ||
            h[2] != '3'.code.toByte()) return null
        val ver = h[3].toInt()
        if (ver != 3 && ver != 4) return null
        val tagSize = synchsafe(h, 6)
        if (tagSize > MAX_USLT_BYTES) return null
        val len = tagSize
        val tag = ByteArray(len)
        if (!readFully(ins, tag, len)) return null
        var p = 0
        if ((h[5].toInt() and 0x40) != 0 && len >= 4) {
            p = if (ver == 4) synchsafe(tag, 0) else be32(tag, 0) + 4
        }
        while (p + 10 <= len) {
            if (tag[p].toInt() == 0) break
            val id = String(tag, p, 4, Charsets.ISO_8859_1)
            val fs = if (ver == 4) synchsafe(tag, p + 4) else be32(tag, p + 4)
            val start = p + 10
            val end = start + fs
            if (fs <= 0 || end > len) break
            if (id == "USLT" && fs > 5) return decodeUslt(tag, start, end)
            p = end
        }
        return null
    }

    private fun decodeUslt(b: ByteArray, start: Int, end: Int): String? {
        val enc = b[start].toInt()
        var i = start + 4
        if (enc == 1 || enc == 2) {
            while (i + 1 < end && !(b[i].toInt() == 0 && b[i + 1].toInt() == 0)) i += 2
            i += 2
        } else {
            while (i < end && b[i].toInt() != 0) i++
            i += 1
        }
        if (i >= end) return null
        val cs = when (enc) {
            0 -> Charsets.ISO_8859_1
            1 -> Charsets.UTF_16
            2 -> Charsets.UTF_16BE
            else -> Charsets.UTF_8
        }
        return String(b, i, end - i, cs)
            .replace("\r\n", "\n").replace('\r', '\n')
            .trim().ifEmpty { null }
    }
}
