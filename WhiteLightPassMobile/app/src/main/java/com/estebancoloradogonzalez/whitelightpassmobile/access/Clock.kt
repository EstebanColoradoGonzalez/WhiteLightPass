package com.estebancoloradogonzalez.whitelightpassmobile.access

import kotlin.time.Duration
import kotlin.time.Duration.Companion.nanoseconds

/** Measures time. The tests replace it (ADR-014). */
fun interface Clock {
    /** Time since a fixed moment. Only the difference between two answers means something. */
    fun elapsed(): Duration
}

/** The clock of the phone that nobody can change by hand. */
object MonotonicClock : Clock {
    override fun elapsed() = System.nanoTime().nanoseconds
}
