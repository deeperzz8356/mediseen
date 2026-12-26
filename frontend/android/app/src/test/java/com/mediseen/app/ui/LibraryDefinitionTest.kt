package com.mediseen.app.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LibraryDefinitionTest {
    @Test
    fun allEightShortcutsHaveDefinitionsAndSourcesWithTheOlderApi() {
        val topics = listOf("Diabetes", "PCOS", "Hypertension", "Acidity", "Anemia", "Obesity", "Thyroid", "IBS")

        topics.forEach { topic ->
            val definition = checkNotNull(libraryDefinition(topic, ""))
            assertTrue(definition.text.isNotBlank())
            assertTrue(definition.source?.url?.startsWith("https://") == true)
        }
    }

    @Test
    fun recognizedAliasUsesTheSameDefinition() {
        assertEquals(libraryDefinition("Hypertension", ""), libraryDefinition("  high blood pressure ", ""))
    }

    @Test
    fun unlistedTopicUsesItsPublishedDefinitionWithoutBorrowingOneFromARelatedCondition() {
        assertEquals(LibraryDefinition("Published definition"), libraryDefinition("Iron-deficiency anemia", " Published definition "))
        assertNull(libraryDefinition("Iron-deficiency anemia", " "))
    }
}
