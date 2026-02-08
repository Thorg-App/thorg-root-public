package com.thorg.core.data.workspaceState

import com.asgard.core.annotation.AnchorPoint
import com.thorg.core.orchestration.events.EventListener

/**
 * [WorkspaceStateMachine](thorg://notes/68cz3kadsf9vm3qo6tq8hln)
 *  */
@AnchorPoint("anchor_point.6RNTxC5n53gcN7kACjJlDLWf")
interface WorkspaceStateMachine : EventListener {
  suspend fun getAchievedWorkspaceStates(): AchievedWorkspaceStates

  suspend fun doesEncompassState(state: WorkspaceStateMarker): Boolean
}
