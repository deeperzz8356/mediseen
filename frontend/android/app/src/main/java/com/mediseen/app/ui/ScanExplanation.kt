package com.mediseen.app.ui

import java.text.BreakIterator
import java.util.Locale

private const val EXCERPT_CHARACTER_LIMIT = 240

/** Keep the report's wording and show only complete sentences in the short view. */
internal fun scanExplanationExcerpt(explanation: String, locale: String): String {
    val text = explanation.trim()
    val sentences = BreakIterator.getSentenceInstance(Locale.forLanguageTag(locale))
    sentences.setText(text)
    var end = sentences.first()
    repeat(2) {
        val next = sentences.next()
        if (next == BreakIterator.DONE || next > EXCERPT_CHARACTER_LIMIT) return text.substring(0, end).trimEnd()
        end = next
    }
    return text.substring(0, end).trimEnd()
}
