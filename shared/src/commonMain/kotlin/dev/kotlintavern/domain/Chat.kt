package dev.kotlintavern.domain

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

/**
 * A SillyTavern chat file is JSONL: one JSON object per line.
 * The first line is a metadata header; every following line is a
 * [ChatMessage]. See upstream `src/endpoints/chats.js` and
 * `public/scripts/chat.js` for the on-disk shape.
 */
@Serializable
data class ChatMetadata(
    @SerialName("user_name") val userName: String = "",
    @SerialName("character_name") val characterName: String = "",
    @SerialName("create_date") val createDate: String = "",
    @SerialName("chat_metadata") val chatMetadata: JsonObject? = null,
)

@Serializable
data class ChatMessage(
    val name: String,
    @SerialName("is_user") val isUser: Boolean,
    @SerialName("is_system") val isSystem: Boolean = false,
    @SerialName("send_date") val sendDate: Long = 0,
    val mes: String,
    val extra: JsonObject? = null,
    val swipes: List<String> = emptyList(),
    @SerialName("swipe_id") val swipeId: Int? = null,
    @SerialName("swipe_info") val swipeInfo: List<JsonObject> = emptyList(),
) {
    /** The text currently displayed for this message (active swipe, or [mes]). */
    val displayText: String
        get() = if (swipeId != null && swipeId in swipes.indices) swipes[swipeId] else mes
}
