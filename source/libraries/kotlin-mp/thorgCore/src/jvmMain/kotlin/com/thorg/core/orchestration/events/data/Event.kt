package com.thorg.core.orchestration.events.data

import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.serialization.AsgardSerializable
import com.thorg.core.orchestration.events.EventSystem
import com.thorg.core.orchestration.events.EventType
import com.thorg.core.serialization.JsonUtil
import kotlinx.atomicfu.atomic
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Creation counter which will be incremented on each instantiation of Event.
 *
 * It's important to pass LONG (0L) as the parameter to
 * atomic as that determines whether the counter is AtomicLong or AtomicInt */
private val eventSequenceNumCounter = atomic(0L)

/**
 * Represents events that can be emitted by [[EventSystem]].
 *
 * All subclasses must be defined in this package to satisfy sealed class requirements.
 *
 * @see DirectoriesAreNowBeingMonitoredEvent
 * @see ErrorLoggedEvent
 * @see FileNotificationEvent
 * @see FocusedNoteChangedEvent
 * @see HierarchyIsReadyEvent
 * @see IndexChangeRequestEvent
 * @see InstantiationErrorEvent
 * @see LookupReadyEvent
 * @see SearchReadyEvent
 * @see StagedEntryProcessedEvent
 * @see TestFromJSSide
 * @see UnitTestEvent
 */
@Serializable
sealed class Event(
  val eventType: EventType,
  /**
   *  Sequence number assigned at creation of event.
   *
   *  ### Properties:
   *  - Sequential.
   *    - Each new event will have a eventSequenceNum that is 1 more than the previous.
   *  - Starts at 0.
   *  - Unique within a process for newly created events.
   *    - NOT globally Unique.
   *    - Deserializing any previously serialized event's will result in eventSequenceNum
   *      clashes. Deserializing events from different processes is NOT a use case
   *      in mind right now.
   *
   * ### Implementation notes:
   *  Will expect to use atomic global counter that increments on creation of
   *  each event. Choosing a long instead of UUID for the following reasons:
   *  - We do not need global uniqueness
   *  - Sequential counters are more useful for debugging in this case
   *    (to see order of event creation)
   *  - AtomicCounter is about 10x faster than UUID.randomUUID() in P90 case.
   *    See [atomic-counter-vs-UUID-creation](thorg://notes/atozflzwp8jiunskpt5zq1g)
   *
   * ### Annotations:
   * - [[SerialName]] added as without it Kotlin Serialization was not able to process
   *  the field, which had default value as we do from counter.
   *  */
  @SerialName("eventSequenceNum") val eventSequenceNum: EventSequenceNum = EventSequenceNum(eventSequenceNumCounter.getAndIncrement()),
) : AsgardSerializable {
  override fun toJson(): String = JsonUtil.toJson(serializer(), this)
}

fun Event.toVal(description: String? = null): Val = Val(this, ValType.EVENT, description)
