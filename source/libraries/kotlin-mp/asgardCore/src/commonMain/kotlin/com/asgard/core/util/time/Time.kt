@file:OptIn(kotlin.time.ExperimentalTime::class)

package com.asgard.core.util.time

import kotlinx.datetime.*
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * Current millis since epoch using the default time provider.
 *
 * For production code that needs controllable time, use [TimeProvider] to allow
 * controlling time in integration tests.
 *
 * TODO: refactor usages of this to use [TimeProvider] instead.
 */
fun currentMillis(): Long = Clock.System.now().toEpochMilliseconds()

fun currentTimeLocalTZISO8601(): String {
  val currentInstant: kotlin.time.Instant = Clock.System.now()
  val currentZone = TimeZone.currentSystemDefault()

  // Convert kotlin.time.Instant to kotlinx.datetime.Instant for timezone operations
  val kotlinxInstant: kotlinx.datetime.Instant =
    kotlinx.datetime.Instant.fromEpochMilliseconds(currentInstant.toEpochMilliseconds())

  // Convert the Instant to LocalDateTime for the current system timezone
  val localDateTime = kotlinxInstant.toLocalDateTime(currentZone)

  // Convert LocalDateTime back to string format (ISO 8601 format)
  val isoString = localDateTime.toString()

  // Extract only up to milliseconds from the formatted string
  val millisString = isoString.substring(0, isoString.indexOf('.') + 4)

  // Get offset and append
  val offset = currentZone.offsetAt(kotlinxInstant).toString()

  return "$millisString$offset"
}
