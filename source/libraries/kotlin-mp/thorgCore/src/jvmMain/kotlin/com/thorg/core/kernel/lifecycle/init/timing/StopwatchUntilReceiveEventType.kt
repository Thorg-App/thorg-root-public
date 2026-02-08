package com.thorg.core.kernel.lifecycle.init.timing

import com.asgard.core.annotation.SingleUse
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.out.OutFactory
import com.asgard.core.util.time.Stopwatch
import com.thorg.core.orchestration.events.EventListener
import com.thorg.core.orchestration.events.EventSystem
import com.thorg.core.orchestration.events.EventType
import com.thorg.core.orchestration.events.data.Event

/**
 * Starts the stopwatch on creation.
 * Waits to receive an event of the given type.
 * Once receives the event of desired type:
 * - stops the stopwatch.
 * - outputs the message with duration.
 * - unregisters itself from event system.
 * */
@SingleUse(
  whySingleUse = "This object will unregister itself when it receives the event type it is waiting for.",
)
class StopwatchUntilReceiveEventType(
  private val msgToOutput: String,
  private val eventType: EventType,
  private val eventSystem: EventSystem,
  outFactory: OutFactory,
) : EventListener {
  private val stopwatch = Stopwatch().start()

  private val out = outFactory.getOutForClass(StopwatchUntilReceiveEventType::class)

  override suspend fun areThereEventsOutsideOfEventHandler(): Boolean = false

  override val sourceComponentName: String
    get() = "StopwatchUntilReceiveEventType-for-${eventType.name}"

  override val eventTypes: Set<EventType>
    get() = setOf(eventType)

  override val eventHandler: suspend (rawEvent: Event) -> Unit
    get() = {
      out.infoHighlight(
        msgToOutput,
        Val(stopwatch.stop().elapsedMillis(), ValType.METRIC_MILLIS),
      )

      eventSystem.unregisterEventListener(this)
    }
}
