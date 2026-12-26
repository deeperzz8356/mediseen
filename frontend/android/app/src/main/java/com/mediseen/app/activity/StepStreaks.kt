package com.mediseen.app.activity

import java.time.LocalDate

/** One day's best step total and the goal that applied that day. */
data class StepDay(val steps: Int, val goal: Int) {
    val met: Boolean get() = goal > 0 && steps >= goal
}

object StepStreaks {
    const val DEFAULT_GOAL = 8000
    const val MIN_GOAL = 1000
    const val MAX_GOAL = 50000
    const val HISTORY_DAYS = 120L
    val presets = listOf(4000, 6000, 8000, 10000, 12000, 15000)

    /** Today only extends the streak once it is met; an unfinished today never breaks it. */
    fun current(history: Map<LocalDate, StepDay>, today: LocalDate): Int {
        var day = if (history[today]?.met == true) today else today.minusDays(1)
        var count = 0
        while (history[day]?.met == true) {
            count++
            day = day.minusDays(1)
        }
        return count
    }

    fun best(history: Map<LocalDate, StepDay>): Int {
        var best = 0
        var run = 0
        var previous: LocalDate? = null
        for ((date, day) in history.toSortedMap()) {
            run = if (!day.met) 0 else if (previous != null && date == previous.plusDays(1)) run + 1 else 1
            if (day.met) previous = date
            best = maxOf(best, run)
        }
        return best
    }

    /** Steps only grow within a day, so keep the larger total; today's goal follows the latest setting. */
    fun withToday(history: Map<LocalDate, StepDay>, today: LocalDate, steps: Int, goal: Int): Map<LocalDate, StepDay> {
        val updated = StepDay(maxOf(steps, history[today]?.steps ?: 0), goal)
        val cutoff = today.minusDays(HISTORY_DAYS)
        return (history + (today to updated)).filterKeys { it.isAfter(cutoff) }
    }

    fun encode(history: Map<LocalDate, StepDay>): String =
        history.toSortedMap().entries.joinToString(";") { (date, day) -> "$date:${day.steps}:${day.goal}" }

    fun decode(value: String?): Map<LocalDate, StepDay> = value.orEmpty().split(';').mapNotNull { entry ->
        val parts = entry.split(':')
        if (parts.size != 3) return@mapNotNull null
        val date = runCatching { LocalDate.parse(parts[0]) }.getOrNull() ?: return@mapNotNull null
        val steps = parts[1].toIntOrNull() ?: return@mapNotNull null
        val goal = parts[2].toIntOrNull() ?: return@mapNotNull null
        date to StepDay(steps, goal)
    }.toMap()
}
