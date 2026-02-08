package com.thorg.core.orchestration.events

import com.thorg.core.orchestration.events.data.Event

class EventListenerImpl(
  override val sourceComponentName: String,
  override val eventTypes: Set<EventType>,
  override val eventHandler: suspend (rawEvent: Event) -> Unit,
) : EventListener {
  override suspend fun areThereEventsOutsideOfEventHandler(): Boolean = false
}
