@file:OptIn(kotlin.time.ExperimentalTime::class)

package com.asgard.core.util.time

import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant

/**
 * Abstraction for time and delay operations to enable controllable time in tests.
 *
 * While this is deprecated partially due to standard method existing to control time
 * partially due to complexity. If you need a simple abstraction to abstract away from
 * current millis look at [NowProvider].
 */
@Deprecated(
  "Use runTest instead in tests to give control of all delay() methods as well as nicer utilities than then test provides. [runTest (virtual-time in tests)](http://www.glassthought.com/notes/7ga6u7scb0p3psfi4yaryyk)",
)
interface TimeProvider {
  /**
   * Returns current milliseconds since epoch.
   */
  fun currentMillis(): Long

  fun nowInstant(): Instant

  /**
   * Suspends the current coroutine for the given duration.
   *
   * TODO: Refactor direct usages of [kotlinx.coroutines.delay] to use this method instead for better testability.
   */
  suspend fun delay(timeMillis: Long)
}

/**
 * Real time provider that uses system time and actual delays.
 */
class RealTimeProvider : TimeProvider {
  override fun currentMillis(): Long = now().toEpochMilliseconds()

  override fun nowInstant(): Instant = now()

  override suspend fun delay(timeMillis: Long) {
    kotlinx.coroutines.delay(timeMillis)
  }

  private fun now(): Instant = Clock.System.now()

  companion object {
    val INSTANCE = RealTimeProvider()
  }
}

/**
 * Fake time provider for tests that allows controlling time advancement.
 *

 *
 */
class FakeTimeProvider(
  private var currentTime: Long = 0L,
  // Whether to add a tiny delay in advanceTime to avoid deadlocks in tests
  private val addTinyDelayInAdvanceTime: Boolean = true,
) : TimeProvider {
  override fun currentMillis(): Long = currentTime

  override fun nowInstant(): Instant = Instant.fromEpochMilliseconds(currentTime)

  override suspend fun delay(timeMillis: Long) {
    // In fake time, delay waits until time has been advanced externally to reach the target
    //
    // We do this so that time is fully controlled in tests, by being able to advance
    // it manually, while all the calls to 'delay' will end up waiting until
    // the time is advanced to the target.

    val targetTime = currentTime + timeMillis

    while (currentTime < targetTime) {
      kotlinx.coroutines.delay(5.milliseconds) // Small real delay to avoid busy waiting
    }
  }

  /**
   * Manually advance time by the given amount.
   */
  suspend fun advanceTime(timeMillis: Long) {
    tinyDelayInAdvanceTime()

    currentTime += timeMillis
  }

  /**
   * ### Why we have this delay(1) in advanceTime?
   * When using FakeTimeProvider in testing the common gotcha to  due
   * to advancing time too quickly.
   *
   * Let's say we are testing some `operationUnderTest` that uses
   * `timeProvider.delay()` in its implementation.
   *
   * And you write test code as follows:
   *
   * ```kt
   *     val job = async {
   *         operationUnderTest
   *     }
   *
   *     fakeTimeProvider.advanceTime(200)
   *
   *     withTimeout(1.seconds) {
   *         job.await()
   *     }
   * ```
   *
   * All this good and well, you awaited on the job, avoided any real delays.
   *
   * However, there is almost a guarantee that this will lead to a deadlock.
   *
   * The problem is that `fakeTimeProvider.advanceTime(200)` executes before `async {}`
   * is able to get to the `timeProvider.delay()` within `operationUnderTest`. By the time
   *  `timeProvider.delay()` in implementation stamps its starting time, the time has already
   *  been advanced to 200 milliseconds later.
   *
   * This causes `operationUnderTest` to be stuck forever. Waiting for advancement that
   * will never happen.
   *
   * The simple fix: is to add delay right before advancing time, to give any async methods
   * that have been spawned some time to process, so we do this within .advanceTime() method
   * so that the clients do not need to think about this adding delay right before calling
   * advancing time, in such scenarios.
   *
   * ```kt
   *     val job = async {
   *         operationUnderTest
   *     }
   *
   *     delay(1)
   *
   *     fakeTimeProvider.advanceTime(200)
   *
   *     withTimeout(1.seconds) {
   *         job.await()
   *     }
   * ```
   *
   * Yes we still end up using a delay here, but it is a much more minor one than what we
   * would use without having this test infra in mind.
   * And this delay eliminates wheel spins in testing.
   *
   * NOTE: there is a flag to turn this tiny delay off, but don't think its worth
   * turning off for most cases.
   *  */
  private suspend fun tinyDelayInAdvanceTime() {
    if (addTinyDelayInAdvanceTime) {
      kotlinx.coroutines.delay(5.milliseconds)
    }
  }

  /**
   * Set the current time to a specific value.
   */
  fun setCurrentTime(timeMillis: Long) {
    currentTime = timeMillis
  }
}
