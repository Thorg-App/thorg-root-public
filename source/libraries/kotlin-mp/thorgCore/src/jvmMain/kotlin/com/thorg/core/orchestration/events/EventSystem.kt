package com.thorg.core.orchestration.events

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.lifecycle.AsgardCloseable
import com.thorg.core.kernel.ThorgKernel
import com.thorg.core.orchestration.events.data.Event
import kotlin.time.Duration

interface EventEmitter {
  /**
   * Enqueues event for emission.
   * (This operation will NOT synchronously emit events onto listeners)
   *
   * Look at [EventSystem](thorg://notes/bq4hjsfr9y19rooqxennxdu) for more details.
   */
  suspend fun enqueueEventForEmission(
    event: Event,
    ignoreIfClosing: Boolean = false,
  )

  /**
   * Enqueues events for emission.
   * (This operation will NOT synchronously emit events onto listeners)
   *
   * Look at [EventSystem](thorg://notes/bq4hjsfr9y19rooqxennxdu) for more details.
   */
  suspend fun enqueueEventForEmission(events: List<Event>)
}

/**
 * Interface responsible for dealing with Events from [[ThorgKernel]]
 *
 * [EventSystem](thorg://notes/bq4hjsfr9y19rooqxennxdu)
 * */
@AnchorPoint("anchor_point.NoYzgYtc8rpsC9ToQmiBFpyn")
interface EventSystem :
  EventEmitter,
  AsgardCloseable {
  /**
   * Register to listen for a specific set of events.
   *
   * Is expected to deduplicate registration.
   * */
  suspend fun registerToListenForEvent(eventListener: EventListener)

  suspend fun unregisterEventListener(eventListener: EventListener)

  /**
   * Returns
   * - TRUE: when there are outstanding events that have not finished processing.
   * - FALSE: when there are no outstanding events to be processed.
   *
   * ## Applies to EventSystem AND EventListeners
   * This method will check that no events are outstanding in EventSystem and in
   * EventListeners that hold onto events like
   * [[com.thorg.core.index.fileChangeProcessor.FileChangeEventListener]]
   * */
  suspend fun areThereOutstandingEvents(): Boolean

  /**
   * NOTE: typically you want to use [areThereOutstandingEvents]. This is special case method
   * primarily used in edge-case test scenarios.
   *
   * Applies only to EventSystem level NOT to EventListeners.
   *
   * Returns:
   * - TRUE: when there are outstanding events in EventSystem itself that have NOT been handed off to listeners.
   * - FALSE: all events have AT least been handed off to event listeners.
   *    - Meaning either:
   *      - there are no pending events [areThereOutstandingEvents] would be true as well.
   *      - there are no events at event system but event listeners have events,
   *        [areThereOutstandingEvents] would be true, while this would be false.
   *
   * */
  suspend fun areThereEventsThatHaveNotBeenHandedOffToListeners(): Boolean

  /**
   * NOTE: this has no min delay, see:
   * [Delay between file modification and event notification](thorg://notes/oupaxlyt0va98romyo9vfcf) */
  suspend fun awaitZeroOutstandingEventsNoMinDelay(timeout: Duration)
}
