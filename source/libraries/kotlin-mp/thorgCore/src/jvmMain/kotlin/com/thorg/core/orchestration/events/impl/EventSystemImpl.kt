package com.thorg.core.orchestration.events.impl

import com.asgard.core.data.value.MessageWithValues
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.out.LogLevel
import com.asgard.core.out.Out
import com.asgard.core.out.OutFactory
import com.asgard.core.threading.channels.AwaitableChannel
import com.asgard.core.threading.coordination.CountingLatch
import com.asgard.core.threading.data.IsCompletedEnum.COMPLETED
import com.asgard.core.util.verifyInNonRelease
import com.thorg.core.Constants.Timeout.Shutdown.EVENT_SYSTEM_PROCESSING_ON_SHUTDOWN
import com.thorg.core.orchestration.events.EventListener
import com.thorg.core.orchestration.events.EventSystem
import com.thorg.core.orchestration.events.EventType
import com.thorg.core.orchestration.events.data.Event
import com.thorg.core.orchestration.events.data.toVal
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.Channel.Factory.UNLIMITED
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration

class EventSystemImpl(
  outFactory: OutFactory,
  listenerInvocationScope: CoroutineScope,
) : EventSystem {
  private val out: Out = outFactory.getOutForClass(EventSystemImpl::class)

  private var isClosing = false

  /**
   * We will use the channel to queue up events and emit them to the listeners on
   * a separate coroutine. This will allow us to have control over the spikes of
   * event receives.
   *
   * [Channel](http://www.glassthought.com/notes/efok89oq4c61sxrutgj6ns0)
   *
   * NOTE: For future usages use cases of channel usage that requires a counter use [AwaitableChannel].
   * */
  private val channel = Channel<Event>(UNLIMITED)

  init {
    // Launch the coroutine to listen to process events that are added onto the channel.
    //
    // Event listeners are expected to be FAST. IF they need to do slower processing they
    // are expected to re-enqueue events within themselves.
    listenerInvocationScope.launch {
      for (event in channel) {
        notifyAllMatchingListenersNoThrow(event)
      }
    }
  }

  /** Keeps track of how many outstanding events there are that need to be emitted.
   *
   *  When this value is 0 then all the events were emitted
   *  (or failed to emit in cases of unexpected exceptions)
   *  But no other events will be emitted when this value is exactly 0.
   *
   *  Of course also not when you check this value a new event could come in right after your check
   *  but at the time of check if this value is 0 then no other events will be emitted.
   *
   *  The main use case for this counter is to allow tests to wait for events to be emitted.
   *
   *  Also note some event listeners will queue up events for processing themselves,
   *  not processing right away and hence need to be accounted for separately from
   *  this latch counter.
   *  (Example: [FileChangeEventListener](thorg://notes/s3g5ywpjjmvogvv2j8k7pe8))
   *  */
  private val notYetHandedOffToListenersCount = CountingLatch()

  private val eventRegistry = EventListenersRegistrar.standard()

  override suspend fun registerToListenForEvent(eventListener: EventListener) {
    eventRegistry.registerDeduping(eventListener)
  }

  override suspend fun unregisterEventListener(eventListener: EventListener) {
    eventRegistry.unregisterEventListener(eventListener)
  }

  /** [Kotlin Mp Emit Event](thorg://notes/x3getg5laig62gbhuf3gquv/) */
  override suspend fun enqueueEventForEmission(
    event: Event,
    ignoreIfClosing: Boolean,
  ) {
    if (ignoreIfClosing && isClosing) {
      out.debug("enqueueEventForEmission_ignoring_event_as_we_are_closing") {
        listOf(event.toVal())
      }

      return
    }

    val eventType = event.eventType

    logEventEmission(event)

    verifyPayloadMatchesEventType(eventType, event)

    // We will decrement this once the listener coroutine reads from the channel
    // and completes the execution of sending events.
    notYetHandedOffToListenersCount.increment()

    // Queue up the event onto the channel, this will be processed by the
    // listener coroutine.
    channel.send(event)
  }

  override suspend fun enqueueEventForEmission(events: List<Event>) {
    events.forEach { enqueueEventForEmission(it) }
  }

  private suspend fun logEventEmission(event: Event) {
    out.log(
      event.eventType.getEventLogLevel(),
      "emitting_event_start",
      Val(event, ValType.EVENT),
    )
  }

  override suspend fun areThereOutstandingEvents(): Boolean =
    areThereEventsThatHaveNotBeenHandedOffToListeners() ||
      eventRegistry.areThereOutstandingEventsInListeners()

  override suspend fun areThereEventsThatHaveNotBeenHandedOffToListeners(): Boolean = notYetHandedOffToListenersCount.isNotZeroedOut()

  override suspend fun awaitZeroOutstandingEventsNoMinDelay(timeout: Duration) {
    withTimeout(timeout) {
      // We first need to make sure we await on the channel counter
      // SEQUENTIALLY prior to awaiting on the all the event handlers.
      //
      // Otherwise, we can run into the race condition where, If we check for these
      // in parallel can we run into scenario:
      //
      // - event-1 comes in increments channel counter
      // - event-1 goes into channel (there is some delay before channel content is processed)
      // - we call /awaitZeroOutstandingEventsNoMinDelay
      //   - we check that all eventRegistry is empty and good to go.
      //      - eventRegistry - RELEASES await.
      //   - we await on channel counter
      // - channel hands off events to eventRegistry
      //   - decrements channel counter
      //      - channel counter - RELEASES await.
      // - WE exit await, while eventRegistry can still be processing.
      notYetHandedOffToListenersCount.awaitZeroedOut()

      eventRegistry.await(Duration.INFINITE)
    }
  }

  private fun verifyPayloadMatchesEventType(
    eventType: EventType,
    payload: Event,
  ) {
    verifyInNonRelease(
      {
        eventType.eventPayloadClass.isInstance(payload)
      },
      {
        MessageWithValues(
          "Event payload class does not match event type",
          Val(eventType.toString(), ValType.EVENT_TYPE),
          Val(payload::class, ValType.CLASS),
        )
      },
    )
  }

  /**
   *  Notifies all matching listeners for the event.
   *
   *  This method is going to be called from [[channel]] listener coroutine.
   *  Hence, we MUST make sure we do not allow exceptions to be thrown out
   *  of this method. */
  private suspend fun notifyAllMatchingListenersNoThrow(event: Event) {
    try {
      notifyAllMatchingListeners(event)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      out.error(
        "notifyAllMatchingListenersNoThrow_caughtException",
        Val(event, ValType.EVENT),
        Val(e, ValType.THROWABLE_KT),
      )
    }
  }

  private suspend fun notifyAllMatchingListeners(event: Event) {
    val eventType = event.eventType

    var haveAllListenersSucceeded = true

    try {
      eventRegistry.getListenersFor(eventType).forEach {
        val hasSucceeded = notifyListenerNoThrow(it, event)

        if (!hasSucceeded) {
          haveAllListenersSucceeded = false
        }
      }
    } finally {
      // At this time we don't know whether even processing is completed as events can have their own
      // processing, but we do know that we have handed the event off to other listeners.
      out.debug("finished_handing_event_onto_listeners") {
        listOf(
          Val(haveAllListenersSucceeded, ValType.BOOLEAN, "haveAllListenersSucceeded"),
          Val(event, ValType.EVENT),
        )
      }

      // We need to make sure that if exception is thrown we still decrement
      // the counter.
      notYetHandedOffToListenersCount.decrement()
    }
  }

  private suspend fun notifyListenerNoThrow(
    eventListener: EventListener,
    event: Event,
  ): Boolean {
    try {
      eventListener.eventHandler(event)

      return true
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      out.error(
        "one_event_listener_failed",
        Val(event, ValType.EVENT),
        Val(eventListener.sourceComponentName, ValType.EVENT_SOURCE_COMPONENT_NAME),
        Val(e, ValType.THROWABLE_KT),
      )

      return false
    }
  }

  override suspend fun close() {
    isClosing = true

    // We need to do await prior to unregister since, otherwise we would not know
    // who to wait for. In the future improvement we could reject the events after close
    // is called (but still know what are the event listeners to existed prior to close
    // to know who to await on).
    val hasCompleted =
      withTimeoutOrNull(EVENT_SYSTEM_PROCESSING_ON_SHUTDOWN) {
        awaitZeroOutstandingEventsNoMinDelay(Duration.INFINITE)

        COMPLETED
      }
    if (hasCompleted != COMPLETED) {
      out.warn("during shutdown some of the events did not have time to complete processing.")
    }

    eventRegistry.unregisterAll()

    // [Behavior of Closing Channel](http://www.glassthought.com/notes/zozphajc8leongq5bbmaj8e)
    channel.close()
  }
}
