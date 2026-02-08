package com.thorg.core.index.fileChangeProcessor

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.out.OutFactory
import com.thorg.core.orchestration.events.EventListener
import com.thorg.core.orchestration.events.EventSystem
import com.thorg.core.orchestration.events.EventType
import com.thorg.core.orchestration.events.data.Event
import com.thorg.core.orchestration.events.data.FileNotificationEvent
import com.thorg.core.orchestration.file.FileChangeEventEmitter

/**
 * [FileChangeEventListener](thorg://notes/s3g5ywpjjmvogvv2j8k7pe8)
 *
 * Intended to be used alongside a [[FileChangeEventEmitter]]:
 * - Will listen for [[EventType.FileNotification]] events and add them to the [[FileChangeStagingArea]].
 *    - Look at how [[FileChangeStagingArea]] is used to see how to process the events.
 *
 * This class is an EventListener. It needs to be registered via an [[EventSystem]] to receive events.
 *
 * This class is envisioned to be very simple, as it's an event listener, the real processing should
 * reside in [FileChangeEventProcessorL1]
 * */
@AnchorPoint("anchor_point.VRZbiBJSSMdREt0xliKoyrZz")
class FileChangeEventListener(
  outFactory: OutFactory,
  val stagingArea: FileChangeStagingArea,
  val fileChangeOutstandingEventsCounter: FileChangeOutstandingEventsCounter,
) : EventListener {
  override val sourceComponentName = "FileChangeEventListener"
  override val eventTypes: Set<EventType> = setOf(EventType.FileNotification)

  override suspend fun areThereEventsOutsideOfEventHandler(): Boolean = fileChangeOutstandingEventsCounter.areThereOutstandingEvents()

  override suspend fun awaitZeroOutstandingEventsOutOfHandler() {
    fileChangeOutstandingEventsCounter.awaitZeroOutstandingEvents()
  }

  private val out = outFactory.getOutForClass(FileChangeEventListener::class)

  override val eventHandler: suspend (rawEvent: Event) -> Unit = { rawEvent ->
    out.debug("about_to_add_event_to_staging_area") {
      listOf(Val(rawEvent, ValType.EVENT))
    }

    // Cast the raw event, we expect it to be correct type due to filtering
    // by our 'eventTypes'.
    val event = rawEvent as FileNotificationEvent

    stagingArea.add(event)
  }
}
