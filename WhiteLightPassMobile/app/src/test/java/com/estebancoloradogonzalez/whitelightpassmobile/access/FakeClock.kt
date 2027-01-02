package com.estebancoloradogonzalez.whitelightpassmobile.access

import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * A clock that says how long each measurement took, whatever the real time was.
 *
 * @param measurements what each one takes, in order. Then, one second: a slow device, with few passes.
 */
class FakeClock(
    measurements: List<Duration> = emptyList(),
) : Clock {
    private val pending = ArrayDeque(measurements)
    private var now = Duration.ZERO
    private var isMeasuring = false

    var measurementCount = 0
        private set

    override fun elapsed(): Duration {
        if (isMeasuring) {
            now += pending.removeFirstOrNull() ?: 1.seconds
            measurementCount++
        }
        isMeasuring = !isMeasuring
        return now
    }
}
