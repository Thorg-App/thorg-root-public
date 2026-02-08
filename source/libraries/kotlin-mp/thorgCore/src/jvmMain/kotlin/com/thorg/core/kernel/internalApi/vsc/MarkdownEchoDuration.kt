package com.thorg.core.kernel.internalApi.vsc

import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * Value class wrapping [kotlin.time.Duration] for echo detection window configuration.
 *
 * The echo duration determines how long the server remembers content hashes
 * for detecting and suppressing echoes (changes that are reflections of
 * updates we just sent to the other editor).
 */
@JvmInline
value class MarkdownEchoDuration(val duration: Duration) {
    companion object {
        /** Creates a duration from seconds. */
        fun ofSeconds(seconds: Int) = MarkdownEchoDuration(seconds.seconds)

        /** Default echo detection window of 5 seconds. */
        val DEFAULT = ofSeconds(5)
    }
}
