package com.thorg.core.data.impl

import com.asgard.core.out.OutFactory
import com.thorg.core.data.workspaceState.AchievedWorkspaceStates
import com.thorg.core.data.workspaceState.WorkspaceStateCalculator
import com.thorg.core.data.workspaceState.WorkspaceStateMachine
import com.thorg.core.data.workspaceState.WorkspaceStateMarker
import com.thorg.core.orchestration.events.EventSystem

/** Use [[WorkspaceStateCalculatorImpl.create]] to get instance of this class. */
class WorkspaceStateCalculatorImpl private constructor(
  private val workspaceStateMachine: WorkspaceStateMachine,
) : WorkspaceStateCalculator {
  companion object {
    suspend fun create(
      initialState: WorkspaceStateMarker,
      eventSystem: EventSystem,
      outFactory: OutFactory,
    ): WorkspaceStateCalculator {
      val workspaceStateMachine: WorkspaceStateMachine =
        WorkspaceStateMachineImpl(initialState, outFactory)

      eventSystem.registerToListenForEvent(workspaceStateMachine)

      return WorkspaceStateCalculatorImpl(workspaceStateMachine)
    }
  }

  override suspend fun getAchievedWorkspaceStates(): AchievedWorkspaceStates = workspaceStateMachine.getAchievedWorkspaceStates()

  override suspend fun doesEncompassState(state: WorkspaceStateMarker): Boolean = workspaceStateMachine.doesEncompassState(state)
}
