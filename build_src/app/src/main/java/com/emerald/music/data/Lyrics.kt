package com.emerald.music.data

import android.content.Context
import android.net.Uri
import java.io.File

data class LyricsLine(val timeMs: Long, val text: String)

data class Lyrics(val lines: List<LyricsLine>, val raw: String)

object LyricsLoader {

    fun load(context: Context, song: Song): Lyrics? {
        sidecar(song)?.let { return it }
        return try {
            val bytes = context.contentResolver.openInputStream(Uri.parse(song.uri))?.use { it.readBytes() }
            if (bytes == null) null else fromId3(bytes)
        } catch (t: Throwable) {
            null
        }
    }

    private fun sidecar(song: Song): Lyrics? {
        if (song.path.isBlank()) return null
        val base = song.path.substringBeforeLast('.')
        for (candidate in listOf("$base.lrc", "$base.LRC", "$base.txt")) {
            try {
                val file = File(candidate)
                if (file.exists() && file.canRead()) {
                    val text = file.readText()
                    val parsed = parse(text) ?: return null
                    return parsed
                }
            } catch (_: Throwable) {
            }
        }
        return null
    }

    fun parse(text: String): Lyrics? {
        val lines = mutableListOf<LyricsLine>()
        val timeRegex = Regex("\\[(\\d{1,2}):(\\d{2})(?:[.:](\\d{1,3}))?]")
        text.lineSequence().forEach { line ->
            val matches = timeRegex.findAll(line).toList()
            if (matches.isEmpty()) return@forEach
            val content = line.substring(matches.last().range.last + 1).trim()
            if (content.isEmpty()) return@forEach
            matches.forEach { m ->
                val minutes = m.groupValues[1].toLongOrNull() ?: return@forEach
                val seconds = m.groupValues[2].toLongOrNull() ?: return@forEach
                val fractionRaw = m.groupValues.getOrNull(3).orEmpty()
                val fraction = when (fractionRaw.length) {
                    0 -> 0L
                    1 -> fractionRaw.toLong() * 100
                    2 -> fractionRaw.toLong() * 10
                    else -> fractionRaw.take(3).toLong()
                }
                lines.add(LyricsLine(minutes * 60_000 + seconds * 1000 + fraction, content))
            }
        }
        if (lines.isEmpty()) {
            val plain = text.trim()
            if (plain.isBlank()) return null
            return Lyrics(emptyList(), plain)
        }
        return Lyrics(lines.sortedBy { it.timeMs }, text)
    }

    private fun fromId3(bytes: ByteArray): Lyrics? {
        if (bytes.size < 10) return null
        if (!(bytes[0] == 'I'.code.toByte() && bytes[1] == 'D'.code.toByte() && bytes[2] == '3'.code.toByte())) return null
        val version = bytes[3].toInt()
        val tagSize = ((bytes[6].toInt() and 0x7F) shl 21) or
            ((bytes[7].toInt() and 0x7F) shl 14) or
            ((bytes[8].toInt() and 0x7F) shl 7) or
            (bytes[9].toInt() and 0x7F)
        var offset = 10
        val end = minOf(bytes.size, 10 + tagSize)
        while (offset + 10 <= end) {
            val id = String(bytes, offset, 4, Charsets.ISO_8859_1)
            if (id.all { it.code == 0 }) break
            val rawSize = ((bytes[offset + 4].toInt() and 0xFF) shl 24) or
                ((bytes[offset + 5].toInt() and 0xFF) shl 16) or
                ((bytes[offset + 6].toInt() and 0xFF) shl 8) or
                (bytes[offset + 7].toInt() and 0xFF)
            val frameSize = if (version >= 4) syncSafe(rawSize) else rawSize
            if (frameSize <= 0 || offset + 10 + frameSize > end) break
            if (id == "USLT") {
                val frame = bytes.copyOfRange(offset + 10, offset + 10 + frameSize)
                val text = decodeUslt(frame)
                if (!text.isNullOrBlank()) return parse(text) ?: Lyrics(emptyList(), text)
            }
            offset += 10 + frameSize
        }
        return null
    }

    private fun syncSafe(value: Int): Int =
        ((value and 0x7F000000) ushr 3) or ((value and 0x7F0000) ushr 2) or
            ((value and 0x7F00) ushr 1) or (value and 0x7F)

    private fun decodeUslt(frame: ByteArray): String? {
        if (frame.size < 5) return null
        val encoding = frame[0].toInt() and 0xFF
        var index = 4
        val charset = when (encoding) {
            0 -> Charsets.ISO_8859_1
            1 -> Charsets.UTF_16
            2 -> Charsets.UTF_16BE
            else -> Charsets.UTF_8
        }
        if (encoding == 1 || encoding == 2) {
            while (index + 1 < frame.size) {
                if (frame[index].toInt() == 0 && frame[index + 1].toInt() == 0) {
                    index += 2
                    break
                }
                index += 2
            }
        } else {
            while (index < frame.size && frame[index].toInt() != 0) index++
            index++
        }
        if (index >= frame.size) return null
        return String(frame, index, frame.size - index, charset).trim('\u0000', ' ', '\n')
    }
}
