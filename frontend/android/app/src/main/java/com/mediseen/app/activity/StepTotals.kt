package com.mediseen.app.activity

/** The sensor total belongs to a boot, not a calendar day. Never treat it as today's total. */
object StepTotals {
    fun withHealthTotal(health: Int, localAtSync: Int, localNow: Int): Int = maxOf(localNow, health + (localNow - localAtSync).coerceAtLeast(0))

    fun accumulate(saved: Int, previous: Int, reading: Int, sameDay: Boolean, sameBoot: Boolean): Int {
        if (!sameDay) return 0
        if (previous < 0 || !sameBoot || reading < previous) return saved
        return saved + (reading - previous)
    }
}
