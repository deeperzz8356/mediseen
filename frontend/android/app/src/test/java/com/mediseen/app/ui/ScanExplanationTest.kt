package com.mediseen.app.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class ScanExplanationTest {
    @Test
    fun excerptKeepsTheWordingAndDecimalNumbersInTheLeadingSentences() {
        val explanation = "The sample value is 5.2. The value is shown in the first row. Read the rest of the example for more details."

        assertEquals("The sample value is 5.2. The value is shown in the first row.", scanExplanationExcerpt(explanation, "en"))
    }

    @Test
    fun excerptDoesNotCutOffALongFirstSentence() {
        val explanation = "This sentence " + "contains extra sample wording ".repeat(10) + "before its conclusion."

        assertEquals("", scanExplanationExcerpt(explanation, "en"))
    }

    @Test
    fun aShortExplanationRemainsComplete() {
        assertEquals("The report shows a measurement.", scanExplanationExcerpt("  The report shows a measurement.  ", "en"))
        assertEquals("", scanExplanationExcerpt("  ", "en"))
    }
}
