package com.mediseen.app.activity
import org.junit.Assert.assertEquals
import org.junit.Test
class StepTotalsTest {
    @Test fun incompleteProviderDoesNotDiscardPhoneSteps() { assertEquals(1000, StepTotals.withHealthTotal(100, 1000, 1000)) }
    @Test fun importedTotalAddsOnlyNewSensorSteps() { assertEquals(3050, StepTotals.withHealthTotal(3000, 500, 550)) }
    @Test fun importedTotalDoesNotAddOverlappingDayTotal() { assertEquals(3000, StepTotals.withHealthTotal(3000, 500, 500)) }
    @Test fun localResetDoesNotSubtractImportedSteps() { assertEquals(3000, StepTotals.withHealthTotal(3000, 500, 0)) }
    @Test fun countsOnlyNewSteps() { assertEquals(125, StepTotals.accumulate(100, 5000, 5025, true, true)) }
    @Test fun repeatedSampleDoesNotDoubleCount() { assertEquals(100, StepTotals.accumulate(100, 5000, 5000, true, true)) }
    @Test fun firstSampleIsNotLifetimeSteps() { assertEquals(0, StepTotals.accumulate(0, -1, 15000, true, true)) }
    @Test fun rebootPreservesTodaysSteps() { assertEquals(100, StepTotals.accumulate(100, 5000, 20, true, false)) }
    @Test fun newDayDoesNotImportYesterday() { assertEquals(0, StepTotals.accumulate(100, 5000, 5020, false, true)) }
    @Test fun sensorResetDoesNotSubtractSteps() { assertEquals(100, StepTotals.accumulate(100, 5000, 20, true, true)) }
}
