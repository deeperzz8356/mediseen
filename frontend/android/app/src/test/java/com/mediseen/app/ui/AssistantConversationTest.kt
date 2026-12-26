package com.mediseen.app.ui

import androidx.compose.ui.text.font.FontWeight
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AssistantConversationTest {
    @Test
    fun replyKeepsLineOrderAndRendersHeadingsListsAndEmphasis() {
        val reply = readableAssistantReply("## Report sections\n\n- Read the **summary** first.\n2. Note your questions.")

        assertEquals("Report sections\n\n• Read the summary first.\n2. Note your questions.", reply.text)
        assertEquals(listOf("Report sections", "summary"), reply.spanStyles.map { reply.text.substring(it.start, it.end) })
        assertTrue(reply.spanStyles.all { it.item.fontWeight == FontWeight.SemiBold })
    }

    @Test
    fun replyPreservesNumbersAndUnpairedSymbols() {
        val original = "The values are -2 and 2 * 3. This ** is an unpaired marker."
        assertEquals(original, readableAssistantReply(original).text)
    }

    @Test
    fun onlyKnownServiceMessagesAreRenderedAsConnectionIssues() {
        assertTrue(isAssistantConnectionReply("I'm having trouble connecting to my medical database. Please try again later."))
        assertFalse(isAssistantConnectionReply("Please try again later, and bring the report to your appointment."))
    }
}
