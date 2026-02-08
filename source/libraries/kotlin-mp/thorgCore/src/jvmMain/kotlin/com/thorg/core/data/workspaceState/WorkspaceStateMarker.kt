package com.thorg.core.data.workspaceState

import com.asgard.core.annotation.AnchorPoint
import com.thorg.core.orchestration.events.EventType

/**
 * [[tm.diagram.open-app-data-flow-sequence]]/v5ul5xsjirppn1ck0vtdbek
 */
@AnchorPoint("anchor_point.tCI2KeNEmCFBvCbIzTBUO3iw")
enum class WorkspaceStateMarker(
  val eventSignifyingThisState: EventType?,
) {
  /**
   * Convenience value for [WorkspaceStateMachine] to represent a state transition regardless of the current state.
   * The workspace should NEVER actually be in this state.
   */
  Any(null),
  NoNotesAreParsed(null),
  ReadyForNoteCreation(EventType.HierarchyIsReady),
  LookupIsReady(EventType.LookupReady),
  SearchIsReady(EventType.SearchReady),
  DirectoriesAreBeingMonitored(EventType.DirectoriesAreNowBeingMonitored),
}
