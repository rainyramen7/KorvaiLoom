package com.korvailoom.app.data

import com.korvailoom.app.domain.model.CustomWeave
import java.net.URLDecoder
import java.net.URLEncoder

object CustomWeaveCodec {

    fun encodeList(weaves: List<CustomWeave>): String {
        if (weaves.isEmpty()) return ""
        return weaves.joinToString("\n") { weave ->
            val encodedTitle = URLEncoder.encode(weave.title, "UTF-8")
            val encodedSnap = WovenSnapshotCodec.encode(weave.snapshot)
            "${weave.id}\t$encodedTitle\t${weave.createdAtMillis}\t$encodedSnap"
        }
    }

    fun decodeList(raw: String): List<CustomWeave> {
        if (raw.isBlank()) return emptyList()
        val result = ArrayList<CustomWeave>()
        for (line in raw.lineSequence()) {
            if (line.isBlank()) continue
            val parts = line.split('\t')
            if (parts.size != 4) continue
            val id = parts[0].trim()
            if (id.isEmpty()) continue
            val title = try {
                URLDecoder.decode(parts[1], "UTF-8")
            } catch (_: IllegalArgumentException) {
                continue
            }
            val createdAt = parts[2].toLongOrNull() ?: continue
            val snapshot = WovenSnapshotCodec.decode(parts[3]) ?: continue
            result.add(
                CustomWeave(
                    id = id,
                    title = title,
                    snapshot = snapshot,
                    createdAtMillis = createdAt
                )
            )
        }
        return result
    }
}
