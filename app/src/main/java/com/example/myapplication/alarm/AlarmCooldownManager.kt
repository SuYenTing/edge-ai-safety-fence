package com.example.myapplication.alarm

class AlarmCooldownManager(private val cooldownMs: Long = 3000L) {
    private var nextAllowedAt = 0L

    fun canPlay(now: Long = System.currentTimeMillis()): Boolean {
        if (now < nextAllowedAt) return false
        nextAllowedAt = now + cooldownMs
        return true
    }
}
