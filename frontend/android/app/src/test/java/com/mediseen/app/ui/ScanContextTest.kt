package com.mediseen.app.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class ScanContextTest {
    @Test
    fun focusCanBeToggledWithoutChangingPersonalNotes() {
        val notes = "First line of the draft.\nAnother line of the draft."
        val prompt = "Explain unfamiliar terms in plain language."
        val updated = toggleScanFocus(notes, prompt)

        assertEquals("$notes\n$prompt", updated)
        assertEquals(notes, toggleScanFocus(updated, prompt))
    }

    @Test
    fun focusCannotPushNotesPastTheContextLimit() {
        val notes = "a".repeat(2_000)
        assertEquals(notes, toggleScanFocus(notes, "Summarize the key points in the report."))
    }
}
