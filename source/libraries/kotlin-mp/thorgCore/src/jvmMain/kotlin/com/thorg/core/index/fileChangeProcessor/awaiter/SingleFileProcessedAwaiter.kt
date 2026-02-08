package com.thorg.core.index.fileChangeProcessor.awaiter

import com.asgard.core.file.FilePath
import com.asgard.core.threading.coordination.FlagLatch
import com.thorg.core.orchestration.events.EventListener
import com.thorg.core.orchestration.events.EventType
import com.thorg.core.orchestration.events.data.Event
import com.thorg.core.orchestration.events.data.StagedEntryProcessedEvent

/**
 * Event listener that waits for a specific file to be processed.
 *
 * Listens for StagedEntryProcessedEvent and sets a flag when the target file is processed.
 */
class SingleFileProcessedAwaiter(
  private val targetFilePath: FilePath,
) : EventListener {
  private val processedFlag = FlagLatch(initialState = false)

  private var processedEvent: StagedEntryProcessedEvent? = null
  override val sourceComponentName = "SingleFileProcessedAwaiter"
  override val eventTypes = setOf(EventType.StagedEntryProcessed)

  override suspend fun areThereEventsOutsideOfEventHandler() = false

  override suspend fun _protectedAwait() {
    processedFlag.awaitForTrue()
  }

  override val eventHandler: suspend (Event) -> Unit = { rawEvent ->
    val event = rawEvent as StagedEntryProcessedEvent

    if (event.processed.filePath == targetFilePath) {
      processedEvent = event
      processedFlag.setValue(true)
    }
  }

  fun getProcessedEvent(): StagedEntryProcessedEvent =
    processedEvent
      ?: throw IllegalStateException(
        "No processed event available yet. You must only call this method when sure the event has been processed.",
      )
}
