package com.thorg.core.kernel.lifecycle.init.timing

import com.asgard.core.annotation.SingleUse
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.out.OutFactory
import com.asgard.core.util.time.MainStartTimeMark // Import MainStartTimeMark
import com.thorg.core.orchestration.events.EventListener
import com.thorg.core.orchestration.events.EventSystem
import com.thorg.core.orchestration.events.EventType
import com.thorg.core.orchestration.events.data.Event

/**
 * Waits to receive an event of the given type.
 * Once it receives the event of the desired type:
 * - calculates the duration since the provided MainStartTimeMark.
 * - outputs the message with the calculated duration.
 * - unregisters itself from the event system.
 *
 * Unlike StopwatchUntilReceiveEventType, this class does not start its own timer/stopwatch.
 * Instead, it measures the time elapsed from a pre-defined starting point (MainStartTimeMark).
 */
@SingleUse(
  whySingleUse = "This object will unregister itself when it receives the event type it is waiting for.",
)
class TimerUntilReceiveEventType(
  private val msgToOutput: String,
  private val eventType: EventType,
  private val eventSystem: EventSystem,
  private val mainStartTimeMark: MainStartTimeMark,
  outFactory: OutFactory,
) : EventListener {
  private val out = outFactory.getOutForClass(TimerUntilReceiveEventType::class)

  // No internal stopwatch needed

  override suspend fun areThereEventsOutsideOfEventHandler(): Boolean = false

  override val sourceComponentName: String
    get() = "TimerUntilReceiveEventType-for-${eventType.name}" // Updated class name in component name

  override val eventTypes: Set<EventType>
    get() = setOf(eventType)

  override val eventHandler: suspend (rawEvent: Event) -> Unit
    get() = {
      // Calculate duration from the main start time mark when the event is received
      val elapsedDuration = mainStartTimeMark.elapsedSinceMainStart()

      out.infoHighlight(
        msgToOutput,
        // Use the elapsed duration from the MainStartTimeMark
        Val(elapsedDuration.inWholeMilliseconds, ValType.METRIC_MILLIS),
      )

      eventSystem.unregisterEventListener(this)
    }
}
