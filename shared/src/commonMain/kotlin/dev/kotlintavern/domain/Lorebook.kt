package dev.kotlintavern.domain

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

/**
 * World Info / lorebook. Upstream: JSON files under
 * `data/<user>/worlds/`, entries keyed by UID. See
 * `public/scripts/world-info.js` (6,408 LOC upstream) — the scanning
 * engine is Phase 3; this file is the on-disk format, Phase 1.
 */
@Serializable
data class Lorebook(
    val name: String = "",
    val entries: Map<String, LorebookEntry> = emptyMap(),
)

@Serializable
data class LorebookEntry(
    val uid: Int = 0,
    val key: List<String> = emptyList(),
    @SerialName("keysecondary") val keySecondary: List<String> = emptyList(),
    val comment: String = "",
    val content: String = "",
    val constant: Boolean = false,
    val selective: Boolean = false,
    val order: Int = 100,
    val position: Int = 0, // 0 = before char, 1 = after char, 2 = AN top, etc. (ST enum)
    val disable: Boolean = false,
    val probability: Int = 100,
    @SerialName("useProbability") val useProbability: Boolean = false,
    val extensions: JsonObject? = null,
)
