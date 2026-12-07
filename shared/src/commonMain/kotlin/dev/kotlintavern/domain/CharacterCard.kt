package dev.kotlintavern.domain

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

/**
 * Character Card, SillyTavern / TavernAI spec v2 (and v3 data).
 *
 * Mirrors upstream `src/types/spec-v2.d.ts` and the PNG `tEXt` chunks
 * `chara` (v2, base64 JSON) / `ccv3` (v3) read by
 * `src/character-card-parser.js`. v3 takes precedence on read upstream;
 * here the JSON payload is the same shape, `spec_version` tells them apart.
 *
 * This is a reimplementation of a public file format, not copied code.
 * Unknown fields are kept in [extensions] / ignored by the serializer
 * (see [TavernJson]) so round-tripping a real card does not lose data
 * the port does not understand yet.
 */
@Serializable
data class CharacterCard(
    val spec: String = "chara_card_v2",
    @SerialName("spec_version") val specVersion: String = "2.0",
    val data: CharacterData,
)

@Serializable
data class CharacterData(
    val name: String,
    val description: String = "",
    val personality: String = "",
    val scenario: String = "",
    @SerialName("first_mes") val firstMes: String = "",
    @SerialName("mes_example") val mesExample: String = "",
    @SerialName("creator_notes") val creatorNotes: String = "",
    @SerialName("system_prompt") val systemPrompt: String = "",
    @SerialName("post_history_instructions") val postHistoryInstructions: String = "",
    @SerialName("alternate_greetings") val alternateGreetings: List<String> = emptyList(),
    @SerialName("character_book") val characterBook: Lorebook? = null,
    val tags: List<String> = emptyList(),
    val creator: String = "",
    @SerialName("character_version") val characterVersion: String = "",
    val extensions: JsonObject? = null,
)
