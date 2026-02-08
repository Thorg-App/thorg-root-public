package com.thorg.core.data.impl

import com.asgard.core.out.Out
import com.asgard.core.out.OutFactory
import com.asgard.core.threading.collections.MutableSynchronizedSet
import com.thorg.core.data.workspaceState.AchievedWorkspaceStates
import com.thorg.core.data.workspaceState.WorkspaceStateMachine
import com.thorg.core.data.workspaceState.WorkspaceStateMarker
import com.thorg.core.orchestration.events.EventListener
import com.thorg.core.orchestration.events.EventType
import com.thorg.core.orchestration.events.data.Event

data class CurrentStateAndNewEvent(
  val currentState: WorkspaceStateMarker,
  val inputEventType: EventType,
) {
  override fun equals(other: Any?): Boolean =
    if (other is CurrentStateAndNewEvent) {
      currentState == other.currentState && inputEventType == other.inputEventType
    } else {
      false
    }

  override fun hashCode(): Int = (currentState.toString() + inputEventType.toString()).hashCode()
}

// TODO: Rename to something like Workspace States Achieved Aggregator
class WorkspaceStateMachineImpl(
  initialState: WorkspaceStateMarker,
  val outFactory: OutFactory,
) : WorkspaceStateMachine,
  EventListener {
  private val out: Out = outFactory.getOutForClass(WorkspaceStateMachineImpl::class)

  private val achievedWorkspaceStates: MutableSynchronizedSet<WorkspaceStateMarker> =
    MutableSynchronizedSet(listOf(initialState))

  private val eventTypeToWorkspaceMarker =
    WorkspaceStateMarker.entries
      .filter { it.eventSignifyingThisState != null }
      .map { it.eventSignifyingThisState!! to it }
      .toMap()

  override val sourceComponentName: String = "workspaceStateMachine"

  override val eventTypes: Set<EventType> = eventTypeToWorkspaceMarker.keys

  override suspend fun areThereEventsOutsideOfEventHandler(): Boolean = false

  override suspend fun getAchievedWorkspaceStates(): AchievedWorkspaceStates = AchievedWorkspaceStates(achievedWorkspaceStates.toSet())

  override suspend fun doesEncompassState(state: WorkspaceStateMarker): Boolean = achievedWorkspaceStates.contains(state)

  override val eventHandler: suspend (rawEvent: Event) -> Unit = { rawEvent ->

    eventTypeToWorkspaceMarker[rawEvent.eventType]?.let {
      achievedWorkspaceStates.add(it)
    }
  }
}
