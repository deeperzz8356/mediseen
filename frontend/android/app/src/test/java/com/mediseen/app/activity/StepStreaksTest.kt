package com.mediseen.app.activity
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test
class StepStreaksTest {
    private val today = LocalDate.of(2026, 10, 25)
    private fun days(vararg steps: Int, goal: Int = 8000) =
        steps.withIndex().associate { (i, s) -> today.minusDays((steps.size - 1 - i).toLong()) to StepDay(s, goal) }

    @Test fun unfinishedTodayKeepsYesterdaysStreak() { assertEquals(2, StepStreaks.current(days(9000, 8000, 300), today)) }
    @Test fun metTodayExtendsStreak() { assertEquals(3, StepStreaks.current(days(9000, 8000, 8100), today)) }
    @Test fun missedYesterdayResetsStreak() { assertEquals(0, StepStreaks.current(days(9000, 100, 300), today)) }
    @Test fun missingDayBreaksStreak() {
        val history = mapOf(today to StepDay(9000, 8000), today.minusDays(2) to StepDay(9000, 8000))
        assertEquals(1, StepStreaks.current(history, today))
    }
    @Test fun eachDayUsesItsOwnGoal() {
        val history = mapOf(today.minusDays(1) to StepDay(5000, 4000), today to StepDay(5000, 10000))
        assertEquals(1, StepStreaks.current(history, today))
    }
    @Test fun bestFindsLongestRun() { assertEquals(3, StepStreaks.best(days(9000, 9000, 9000, 10, 9000, 9000))) }
    @Test fun bestSkipsGaps() {
        val history = mapOf(today to StepDay(9000, 8000), today.minusDays(2) to StepDay(9000, 8000))
        assertEquals(1, StepStreaks.best(history))
    }
    @Test fun todayNeverLosesSteps() { assertEquals(6000, StepStreaks.withToday(days(6000), today, 200, 8000)[today]?.steps) }
    @Test fun todayTakesLatestGoal() { assertEquals(5000, StepStreaks.withToday(days(6000), today, 6000, 5000)[today]?.goal) }
    @Test fun oldDaysAreTrimmed() {
        val old = mapOf(today.minusDays(400) to StepDay(9000, 8000))
        assertEquals(setOf(today), StepStreaks.withToday(old, today, 10, 8000).keys)
    }
    @Test fun roundTripsEncoding() { val h = days(1, 9000, 8000); assertEquals(h, StepStreaks.decode(StepStreaks.encode(h))) }
    @Test fun ignoresCorruptEntries() { assertEquals(1, StepStreaks.decode("bad;2026-10-25:10:8000;2026-13-01:1:1").size) }
}
