package space.airsilo.chalchitra.util

import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import java.io.File

data class LyricLine(val timeSec: Double, val text: String)

/**
 * Lightweight zero-dependency synced .lrc lyrics loader & parser.
 * Searches beside the audio file (file:// paths and MediaStore RELATIVE_PATH lookup).
 */
object LrcParser {
    private val timeRegex = Regex("""\[(\d{1,2}):(\d{2})(?:[.:](\d{1,3}))?]""")

    fun parse(raw: String): List<LyricLine> {
        val out = ArrayList<LyricLine>()
        raw.lineSequence().forEach { line ->
            val matches = timeRegex.findAll(line).toList()
            if (matches.isEmpty()) return@forEach
            val text = line.replace(timeRegex, "").trim()
            if (text.isEmpty()) return@forEach
            matches.forEach { m ->
                val min = m.groupValues[1].toIntOrNull() ?: return@forEach
                val sec = m.groupValues[2].toIntOrNull() ?: return@forEach
                val fracStr = m.groupValues.getOrNull(3).orEmpty()
                val frac = when (fracStr.length) {
                    1 -> (fracStr.toDoubleOrNull() ?: 0.0) / 10.0
                    2 -> (fracStr.toDoubleOrNull() ?: 0.0) / 100.0
                    3 -> (fracStr.toDoubleOrNull() ?: 0.0) / 1000.0
                    else -> 0.0
                }
                out.add(LyricLine(min * 60.0 + sec + frac, text))
            }
        }
        return out.sortedBy { it.timeSec }
    }

    fun loadForAudio(context: Context, uriString: String): List<LyricLine> {
        val lrcFile = findMatchingLrcFile(context, uriString) ?: return emptyList()
        return runCatching {
            if (lrcFile.exists() && lrcFile.canRead() && lrcFile.length() < 512_000L) {
                parse(lrcFile.readText(Charsets.UTF_8))
            } else emptyList()
        }.getOrDefault(emptyList())
    }

    private fun findMatchingLrcFile(context: Context, uriString: String): File? {
        val parsed = Uri.parse(uriString)
        if (parsed.scheme == "file") {
            val f = File(parsed.path ?: return null)
            return File(f.parentFile ?: return null, "${f.nameWithoutExtension}.lrc").takeIf { it.exists() }
        }
        if (parsed.scheme == "content") {
            // Try DATA column (works when readable on device storage / All Files Access)
            runCatching {
                context.contentResolver.query(
                    parsed,
                    arrayOf(MediaStore.Audio.Media.DATA),
                    null,
                    null,
                    null
                )?.use { c ->
                    if (c.moveToFirst()) {
                        val path = c.getString(0)
                        if (!path.isNullOrBlank()) {
                            val f = File(path)
                            val candidate = File(f.parentFile ?: return@use, "${f.nameWithoutExtension}.lrc")
                            if (candidate.exists()) return candidate
                        }
                    }
                }
            }
        }
        return null
    }

    fun currentIndex(lines: List<LyricLine>, posSec: Long): Int {
        if (lines.isEmpty()) return -1
        var idx = -1
        val target = posSec.toDouble() + 0.25
        for (i in lines.indices) {
            if (lines[i].timeSec <= target) idx = i else break
        }
        return idx
    }
}
