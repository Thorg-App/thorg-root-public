package com.thorg.test.integsetup.await.file_change_processed

import com.thorg.core.orchestration.events.EventListener
import com.thorg.core.orchestration.events.EventType
import com.thorg.core.orchestration.events.data.Event
import com.thorg.core.orchestration.events.data.StagedEntryProcessedEvent

abstract class FileChangeProcessedAwaiter : EventListener {
  override val sourceComponentName: String
    get() = this::class.simpleName!!

  override val eventTypes: Set<EventType>
    get() = setOf(EventType.StagedEntryProcessed)

  override suspend fun areThereEventsOutsideOfEventHandler(): Boolean = false

  override val eventHandler: suspend (rawEvent: Event) -> Unit
    get() {
      return { rawEvent ->
        fileChangeProcessedHandler(rawEvent as StagedEntryProcessedEvent)
      }
    }

  abstract suspend fun fileChangeProcessedHandler(event: StagedEntryProcessedEvent)
}
