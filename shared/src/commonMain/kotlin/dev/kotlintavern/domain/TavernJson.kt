package dev.kotlintavern.domain

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * The JSON configuration SillyTavern files actually use:
 * lenient, ignores unknown keys (forward-compat with newer ST),
 * keeps explicit nulls out of output.
 */
val TavernJson: Json = Json {
    ignoreUnknownKeys = true
    isLenient = true
    encodeDefaults = true
    explicitNulls = false
    prettyPrint = true
}

/** Encode a character card to the JSON that goes in a PNG `chara` chunk. */
fun CharacterCard.toJson(): String = TavernJson.encodeToString(this)

/** Decode a character card from its JSON payload. */
fun characterCardFromJson(json: String): CharacterCard =
    TavernJson.decodeFromString(CharacterCard.serializer(), json)
