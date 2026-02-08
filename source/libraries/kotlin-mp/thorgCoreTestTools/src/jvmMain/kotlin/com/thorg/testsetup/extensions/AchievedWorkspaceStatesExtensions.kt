package com.thorg.testsetup.extensions

import com.thorg.core.data.workspaceState.AchievedWorkspaceStates
import com.thorg.core.data.workspaceState.WorkspaceStateMarker

fun AchievedWorkspaceStates.shouldContain(workspaceStateMarker: WorkspaceStateMarker) {
  if (!markers.contains(workspaceStateMarker)) {
    throw AssertionError(
      "Expected workspace state marker [$workspaceStateMarker] to be in [$markers]",
    )
  }
}

fun AchievedWorkspaceStates.shouldNotContain(workspaceStateMarker: WorkspaceStateMarker) {
  if (markers.contains(workspaceStateMarker)) {
    throw AssertionError(
      "Expected workspace state marker [$workspaceStateMarker] to not be in [$markers]",
    )
  }
}
