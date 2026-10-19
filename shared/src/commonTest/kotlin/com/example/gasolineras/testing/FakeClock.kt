package com.example.gasolineras.testing

import kotlin.time.Clock
import kotlin.time.Instant

/** A clock the test moves by hand. */
class FakeClock(var nowMs: Long = 0L) : Clock {
    override fun now(): Instant = Instant.fromEpochMilliseconds(nowMs)

    fun advance(ms: Long) {
        nowMs += ms
    }
}
