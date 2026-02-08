package com.thorg.core.orchestration.events.impl

import com.asgard.core.annotation.ThreadSafe
import com.asgard.core.threading.awaitable.Awaitable
import com.asgard.core.threading.awaitable.awaitAllInParallelShareTimeout
import com.thorg.core.orchestration.events.EventListener
import com.thorg.core.orchestration.events.EventType
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.Duration

/** Responsible for holding [[EventListener]]s */
@ThreadSafe
interface EventListenersRegistrar : Awaitable {
  /**
   * Retrieve the list of [[EventListener]] that are currently registered
   * for given [[EventType]].
   *
   * ### Usage
   * Don't hold the returned list for long periods of time as it may become stale.
   *
   * ### [[EventType.All]] Processing:
   * If there is an [[EventListener]] registered that has stated it is interested in
   * all events (by specifying [[EventType.All]] in it's [[EventListener.eventTypes]])
   * it will be returned as part of hte list for all [[EventType]]s. */
  fun getListenersFor(eventType: EventType): List<EventListener>

  /** Unregister all listeners. */
  suspend fun unregisterAll()

  /**
   * Adds the [[EventListener]] if it isn't already registered.
   *
   * [Kotlin Mp Register Listener](thorg://notes/pzshzu54gspem8l412c055x/) */
  suspend fun registerDeduping(listener: EventListener)

  suspend fun unregisterEventListener(listener: EventListener)

  suspend fun areThereOutstandingEventsInListeners(): Boolean

  suspend fun awaitZeroOutstandingEvents(timeout: Duration)

  companion object {
    fun standard(): EventListenersRegistrar = EventListenersRegistrarImpl()
  }
}

@ThreadSafe
private class EventListenersRegistrarImpl : EventListenersRegistrar {
  /**
   *  We will hold immutable list in a 'var' to allow us to access the list without
   *  having to grab a mutex. This makes it aligned with [[EventListenersRegistrar]] behavior
   *  as only during initialization do we envision to modify listeners.
   */
  private var listeners = listOf<EventListener>()

  /** Mutex that will be used when we are performing any modification operations  */
  private val modificationMutex = Mutex()

  override fun getListenersFor(eventType: EventType): List<EventListener> {
    // listeners is immutable so we can use it without taking the Mutex.
    return listeners.filter {
      it.eventTypes.contains(eventType) || it.eventTypes.contains(EventType.All)
    }
  }

  override suspend fun unregisterAll() {
    modificationMutex.withLock {
      listeners = listOf()
    }
  }

  override suspend fun registerDeduping(listener: EventListener) {
    modificationMutex.withLock {
      if (!listeners.contains(listener)) {
        listeners = listeners + listener
      }
    }
  }

  override suspend fun unregisterEventListener(listener: EventListener) {
    modificationMutex.withLock {
      listeners = listeners.filter { it != listener }
    }
  }

  override suspend fun areThereOutstandingEventsInListeners(): Boolean = listeners.any { it.areThereEventsOutsideOfEventHandler() }

  /**
   * Await zero outstanding events outside of event handler.
   *
   * ### Implementation Notes:
   * - [[EventListener._protectedAwait]] internally calls [[EventListener.awaitZeroOutstandingEventsOutOfHandler]].
   * - This method uses the extension function [[awaitAllInParallelShareTimeout]] to wait for all
   *   [[EventListener]] instances that have events outside the event handler to process them.
   * - The timeout is shared across all listeners:
   *   - We do **not** reset the timeout for each listener.
   *   - Instead, the remaining time is progressively reduced as we wait for each listener.
   *   - This ensures that the total wait time does not exceed the original timeout.
   */
  override suspend fun awaitZeroOutstandingEvents(timeout: Duration) {
    listeners.awaitAllInParallelShareTimeout(timeout)
  }

  override suspend fun _protectedAwait() {
    awaitZeroOutstandingEvents(Duration.INFINITE)
  }
}
