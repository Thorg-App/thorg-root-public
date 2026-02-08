package com.thorg.core.data.workspaceState

interface WorkspaceStateCalculator {
  suspend fun getAchievedWorkspaceStates(): AchievedWorkspaceStates

  suspend fun doesEncompassState(state: WorkspaceStateMarker): Boolean
}
