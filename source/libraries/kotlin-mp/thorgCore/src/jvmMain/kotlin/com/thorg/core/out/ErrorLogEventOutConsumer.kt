@file:OptIn(kotlin.time.ExperimentalTime::class)

package com.thorg.core.out

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.annotation.ThreadSafe
import com.asgard.core.out.OutConsumer
import com.asgard.core.out.data.LogLine
import com.asgard.core.out.data.OutDataLine
import com.asgard.core.threading.collections.MutableSynchronizedList
import com.thorg.core.orchestration.events.EventEmitter
import com.thorg.core.orchestration.events.data.ErrorLoggedEvent
import kotlinx.atomicfu.atomic
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * OutConsumer that emits [ErrorLoggedEvent] for ERROR and FATAL log levels.
 *
 * Handles the initialization order problem:
 * - Created before EventSystem exists
 * - Caches up to [MAX_CACHED_EVENTS] events while unhooked
 * - Flushes and emits directly once hooked
 *
 * Note: If more than [MAX_CACHED_EVENTS] errors occur before EventSystem initialization,
 * excess events are dropped. This is an acceptable trade-off because:
 * 1. 100+ errors before initialization indicates a catastrophic startup failure
 * 2. The primary use case (UI notifications) doesn't require historical completeness
 * 3. Logging dropped events could cause recursion
 *
 * Thread-safe via mutex for state transitions and MutableSynchronizedList for caching.
 */
@AnchorPoint("anchor_point.yhgLdaQgwUuhu7dRo0YpuOL0.E")
@ThreadSafe("Uses mutex for state transitions and MutableSynchronizedList for caching")
class ErrorLogEventOutConsumer : OutConsumer {
  private sealed interface HookState {
    /** This is the state when we do NOT yet have an [EventEmitter] to send events to,
     *  this is expected to be VERY short-lived during initialization
     *  */
    data object Unhooked : HookState

    /** This is the state that we expect to be in for the duration of the
     *  application having an event emitter that we send events to. */
    data class Hooked(
      val eventEmitter: EventEmitter,
    ) : HookState
  }

  private val mutex = Mutex()
  private var hookState: HookState = HookState.Unhooked
  private val cachedEvents = MutableSynchronizedList<ErrorLoggedEvent>()
  private val droppedEventCount = atomic(0)

  companion object {
    /** Maximum events to cache before hook. Prevents unbounded memory growth. */
    private const val MAX_CACHED_EVENTS = 100
  }

  override suspend fun consume(outDataLine: OutDataLine) {
    if (!outDataLine.logLevel.isErrorLevel()) {
      return
    }

    val event = createEvent(outDataLine)

    when (val state = mutex.withLock { hookState }) {
      is HookState.Unhooked -> {
        if (cachedEvents.size() < MAX_CACHED_EVENTS) {
          cachedEvents.add(event)
        } else {
          // Track dropped events - cannot log here (would cause recursion)
          droppedEventCount.incrementAndGet()
        }
      }

      is HookState.Hooked -> {
        // ignoreIfClosing=true: Error events should not block shutdown.
        // During shutdown, the EventSystem may already be closing, and blocking
        // would delay the shutdown process. Error notifications are best-effort.
        state.eventEmitter.enqueueEventForEmission(event, ignoreIfClosing = true)
      }
    }
  }

  /**
   * Hooks this consumer to the EventSystem for event emission.
   *
   * After this call:
   * - Any cached events are flushed to the EventSystem
   * - Future events are emitted directly
   *
   * This method should only be called once.
   */
  suspend fun hookEventSystem(eventEmitter: EventEmitter) {
    require(hookState is HookState.Unhooked) {
      "ErrorLogEventOutConsumer should only be hooked up to event system once."
    }

    mutex.withLock {
      // Flush cached events while being in the lock so that we do best
      // effort ordering of errors.
      cachedEvents.toList().forEach { event ->
        eventEmitter.enqueueEventForEmission(event, ignoreIfClosing = true)
      }

      cachedEvents.clear()
      hookState = HookState.Hooked(eventEmitter)
    }
  }

  /**
   * Returns the number of events that were dropped due to cache overflow.
   * This is primarily useful for testing.
   */
  fun getDroppedEventCount(): Int = droppedEventCount.value

  private fun createEvent(outDataLine: OutDataLine): ErrorLoggedEvent = ErrorLoggedEvent(logLine = LogLine.fromOutDataLine(outDataLine))
}
