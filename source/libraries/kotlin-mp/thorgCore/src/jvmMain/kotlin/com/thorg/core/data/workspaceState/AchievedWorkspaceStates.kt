package com.thorg.core.data.workspaceState

/** Holds states that have been achieved, primary purpose is refactoring
 *  workspace state into workspace state marker to replace logging of workspace state with this. */
data class AchievedWorkspaceStates(
  val markers: Set<WorkspaceStateMarker>,
)
