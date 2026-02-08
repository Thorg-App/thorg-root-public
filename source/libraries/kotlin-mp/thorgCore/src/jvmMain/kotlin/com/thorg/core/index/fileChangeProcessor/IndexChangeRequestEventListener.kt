package com.thorg.core.index.fileChangeProcessor

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.out.OutFactory
import com.thorg.core.index.fileChangeProcessor.data.StagedEntrySource
import com.thorg.core.orchestration.events.EventListener
import com.thorg.core.orchestration.events.EventSystem
import com.thorg.core.orchestration.events.EventType
import com.thorg.core.orchestration.events.data.Event
import com.thorg.core.orchestration.events.data.IndexChangeRequestEvent

/**
 * Listens for [EventType.IndexChangeRequest] events and routes them to the staging area.
 *
 * Mirrors [FileChangeEventListener] but for explicit index requests.
 *
 * This class is an EventListener. It needs to be registered via an [EventSystem] to receive events.
 *
 * This listener enables explicit index/de-index requests that do not depend on
 * file system watcher events. Both this listener and [FileChangeEventListener] share
 * the same staging area and outstanding events counter, ensuring consistent deduplication
 * and event tracking.
 */
@AnchorPoint("anchor_point.IndexChangeRequestEventListener")
class IndexChangeRequestEventListener(
  outFactory: OutFactory,
  val stagingArea: FileChangeStagingArea,
  val fileChangeOutstandingEventsCounter: FileChangeOutstandingEventsCounter,
) : EventListener {
  override val sourceComponentName = "IndexChangeRequestEventListener"
  override val eventTypes: Set<EventType> = setOf(EventType.IndexChangeRequest)

  override suspend fun areThereEventsOutsideOfEventHandler(): Boolean =
    fileChangeOutstandingEventsCounter.areThereOutstandingEvents()

  override suspend fun awaitZeroOutstandingEventsOutOfHandler() {
    fileChangeOutstandingEventsCounter.awaitZeroOutstandingEvents()
  }

  private val out = outFactory.getOutForClass(IndexChangeRequestEventListener::class)

  override val eventHandler: suspend (rawEvent: Event) -> Unit = { rawEvent ->
    out.debug("about_to_add_index_change_request_to_staging_area") {
      listOf(Val(rawEvent, ValType.EVENT))
    }

    // Cast the raw event, we expect it to be correct type due to filtering
    // by our 'eventTypes'.
    val event = rawEvent as IndexChangeRequestEvent

    stagingArea.addSource(StagedEntrySource.FromExplicitRequest(event))
  }
}
