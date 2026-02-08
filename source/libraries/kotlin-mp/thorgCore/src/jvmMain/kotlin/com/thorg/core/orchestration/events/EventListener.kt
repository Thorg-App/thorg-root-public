package com.thorg.core.orchestration.events

import com.asgard.core.threading.awaitable.Awaitable
import com.thorg.core.orchestration.events.data.Event
import kotlinx.coroutines.delay

interface EventListener : Awaitable {
  override suspend fun _protectedAwait() {
    awaitZeroOutstandingEventsOutOfHandler()
  }

  /**
   * If your event listener takes events off the event system for later processing
   * instead of processing them right away in the event handler then this method override
   * should return true if there are events queued up outside of event handler.
   *
   * IF the event processing is happening within the event handler then your event listener
   * can simply return false. As event system will deem the event as in-flight while the event
   * is being processed through the event handler function.
   *
   * See [[com.thorg.core.index.fileChangeProcessor.FileChangeEventListener]] for an
   * example where we queue up the events outside the event handler.
   *
   * NOTE: if you are implementing this method with logic beyond 'return false',
   * consider providing a more optimized implementation of
   * [[awaitZeroOutstandingEventsOutOfHandler]]
   *  */
  suspend fun areThereEventsOutsideOfEventHandler(): Boolean

  /**
   * Look at [[areThereEventsOutsideOfEventHandler]] explanation of events being queued
   * outside of event handler.
   *
   *  This is similar method but waits until there are 0 outstanding events out of handler,
   *  AKA wait until [[areThereEventsOutsideOfEventHandler]] is false.
   *
   *  The default implementation will work well if [[areThereEventsOutsideOfEventHandler]]
   *  always returns false. If you are implementing [[areThereEventsOutsideOfEventHandler]]
   *  with logic beyond 'return false', highly consider overriding this implementation with
   *  a more optimized version that doesn't spin wait.
   *
   *  The main concern with this SPIN wait method is that OS can very well NOT respect
   *  the delay(1) meaning it can easily delay much longer than 1 milli-second prior
   *  to coming back to this thread.
   */
  suspend fun awaitZeroOutstandingEventsOutOfHandler() {
    while (areThereEventsOutsideOfEventHandler()) {
      delay(1)
    }
  }

  /** Some predictable non-clashing name for entity that is registering
   * to receive the event. The use case for this is to be able to unregister events
   * when the entity is no longer interested in receiving events. Or to be able to report
   * that are failing to process the events. */
  val sourceComponentName: String

  /** The type of events to listen for. */
  val eventTypes: Set<EventType>

  /**
   * The handler to call when the event is received.
   *
   * This handler should be fast at receiving the event. If heavier processing is
   * required this handler should re-queue the event in its own internal queue.
   * Having a slow even handler will slow down other event processing. */
  val eventHandler: suspend (rawEvent: Event) -> Unit
}
