package com.example.gasolineras.core.utils

import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.random.Random
import kotlin.time.Clock

/** The current local time (system zone) of this clock. */
fun Clock.localNow(): LocalDateTime = now().toLocalDateTime(TimeZone.currentSystemDefault())

/** Source of new ids. Inject it; never build ids from timestamps or random numbers inside the logic. */
fun interface IdGenerator {
    fun next(): String
}

class RandomIdGenerator : IdGenerator {
    override fun next(): String = Random.nextLong().toULong().toString(ID_RADIX)

    private companion object {
        const val ID_RADIX = 36
    }
}
