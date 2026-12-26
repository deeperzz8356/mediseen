package com.mediseen.app.activity

import android.content.Context
import android.provider.Settings
import java.time.LocalDate
import java.time.Instant

class StepStore(context: Context) {
    private val app = context.applicationContext
    val prefs = app.getSharedPreferences("mediseen_activity", Context.MODE_PRIVATE)
    fun today(): Int = if (prefs.getString("step_date", "") == LocalDate.now().toString()) prefs.getInt("daily_steps", 0) else 0

    fun display(): Int = if (hasHealthTotal()) StepTotals.withHealthTotal(prefs.getInt("health_steps", 0), prefs.getInt("health_local_anchor", 0), today()) else today()
    fun hasHealthTotal(): Boolean = prefs.getString("health_date", "") == LocalDate.now().toString()
    fun beginHealthRead(cutoff: Instant) {
        prefs.edit().putLong("health_pending_cutoff", cutoff.toEpochMilli()).putInt("health_pending_anchor", today()).apply()
    }
    fun finishHealthRead() { prefs.edit().remove("health_pending_cutoff").remove("health_pending_anchor").apply() }
    fun saveHealth(total: Int, date: String) {
        if (date != LocalDate.now().toString()) return
        // Health providers may sync in batches. Keep the live count until their total catches up.
        val anchor = prefs.getInt("health_pending_anchor", today())
        if (hasHealthTotal() && total < StepTotals.withHealthTotal(prefs.getInt("health_steps", 0), prefs.getInt("health_local_anchor", 0), anchor)) return
        prefs.edit().putString("health_date", date).putInt("health_steps", total)
            .putLong("health_cutoff", prefs.getLong("health_pending_cutoff", 0))
            .putInt("health_local_anchor", anchor).apply()
        logToday()
    }
    fun goal(): Int = prefs.getInt("step_goal", StepStreaks.DEFAULT_GOAL)
    fun setGoal(goal: Int) {
        prefs.edit().putInt("step_goal", goal.coerceIn(StepStreaks.MIN_GOAL, StepStreaks.MAX_GOAL)).apply()
        logToday()
    }
    fun history(): Map<LocalDate, StepDay> = StepStreaks.decode(prefs.getString("step_history", null))

    fun waterGlasses(): Int = if (prefs.getString("water_date", "") == LocalDate.now().toString()) {
        prefs.getInt("water", 0).coerceAtLeast(0)
    } else 0

    fun waterHistory(): Map<LocalDate, Int> {
        val cutoff = LocalDate.now().minusDays(StepStreaks.HISTORY_DAYS)
        val history = prefs.getString("water_history", null).orEmpty().split(';').mapNotNull { entry ->
            val (dateText, countText) = entry.split(':', limit = 2).takeIf { it.size == 2 } ?: return@mapNotNull null
            val date = runCatching { LocalDate.parse(dateText) }.getOrNull() ?: return@mapNotNull null
            val count = countText.toIntOrNull()?.takeIf { it >= 0 } ?: return@mapNotNull null
            date to count
        }.toMap().toMutableMap()
        // Preserve the most recent day saved by earlier versions of the app.
        val savedDate = prefs.getString("water_date", null)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        if (savedDate != null) history[savedDate] = prefs.getInt("water", 0).coerceAtLeast(0)
        return history.filterKeys { it.isAfter(cutoff) }
    }

    fun changeWater(delta: Int): Int {
        val today = LocalDate.now()
        val updated = (waterGlasses() + delta).coerceAtLeast(0)
        val history = waterHistory() + (today to updated)
        val encoded = history.toSortedMap().entries.joinToString(";") { (date, count) -> "$date:$count" }
        prefs.edit().putInt("water", updated).putString("water_date", today.toString())
            .putString("water_history", encoded).apply()
        return updated
    }
    /** Saves today's total against the current goal so streaks survive restarts. */
    fun logToday() {
        val history = history()
        val updated = StepStreaks.withToday(history, LocalDate.now(), display(), goal())
        if (updated != history) prefs.edit().putString("step_history", StepStreaks.encode(updated)).apply()
    }
    fun clearHealth() { prefs.edit().remove("health_date").remove("health_steps").remove("health_local_anchor").apply() }

    fun record(reading: Int, at: Instant): Int {
        val date = LocalDate.now().toString()
        val boot = Settings.Global.getInt(app.contentResolver, Settings.Global.BOOT_COUNT, -1)
        val count = StepTotals.accumulate(today(), prefs.getInt("step_last_total", -1), reading,
            prefs.getString("step_date", "") == date, boot == prefs.getInt("step_boot", -2))
        val previousTime = prefs.getLong("step_sample_time", 0)
        val editor = prefs.edit().putInt("daily_steps", count).putString("step_date", date)
            .putInt("step_last_total", reading).putInt("step_boot", boot).putLong("step_sample_time", at.toEpochMilli())
        // A batch crossing the sync boundary cannot be split accurately; leave it to Health Connect.
        // This also handles sensor callbacks that arrive while the aggregate request is in flight.
        if (previousTime < prefs.getLong("health_pending_cutoff", 0)) editor.putInt("health_pending_anchor", count)
        if (hasHealthTotal() && previousTime < prefs.getLong("health_cutoff", 0)) editor.putInt("health_local_anchor", count)
        editor.apply()
        logToday()
        return count
    }
}
