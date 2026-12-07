package dev.kotlintavern.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CharacterCardTest {

    @Test
    fun roundTripPreservesCardFields() {
        val card = CharacterCard(
            data = CharacterData(
                name = "Seraphina",
                description = "A test character.",
                firstMes = "Hello, traveller.",
                alternateGreetings = listOf("Hi there."),
                tags = listOf("test"),
            ),
        )
        val decoded = characterCardFromJson(card.toJson())
        assertEquals("Seraphina", decoded.data.name)
        assertEquals("Hello, traveller.", decoded.data.firstMes)
        assertEquals(listOf("Hi there."), decoded.data.alternateGreetings)
    }

    @Test
    fun unknownFieldsAreIgnoredForForwardCompatibility() {
        val json = """{"spec":"chara_card_v2","spec_version":"2.0","data":{"name":"X","future_field":123}}"""
        assertEquals("X", characterCardFromJson(json).data.name)
    }

    @Test
    fun swipeDisplayTextPrefersActiveSwipe() {
        val msg = ChatMessage(
            name = "Seraphina", isUser = false, mes = "first",
            swipes = listOf("first", "second"), swipeId = 1,
        )
        assertEquals("second", msg.displayText)
        assertTrue(ChatMessage(name = "You", isUser = true, mes = "hi").displayText == "hi")
    }
}
