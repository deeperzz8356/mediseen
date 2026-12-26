package com.mediseen.app.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MealPlannerDraftTest {
    @Test
    fun blankConditionUsesGeneralMealPlanAndSelectedPreferences() {
        val input = requireNotNull(MealPlannerDraft(
            weight = "67,5", height = "172", age = "30", dietType = "non-veg", budget = "low",
        ).toInput())

        assertEquals("General wellness", input.disease)
        assertEquals(67.5, input.weight, 0.0)
        assertEquals("non-veg", input.dietType)
        assertEquals("low", input.budget)
    }

    @Test
    fun incompleteOrInvalidMeasurementsCannotBeSubmitted() {
        val complete = MealPlannerDraft(weight = "70", height = "170", age = "25")

        assertNull(MealPlannerDraft().toInput())
        assertNull(complete.copy(weight = "Infinity").toInput())
        assertNull(complete.copy(height = "0").toInput())
        assertNull(complete.copy(age = "121").toInput())
    }
}
