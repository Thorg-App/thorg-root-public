package com.thorg.serverInterface.data.request

import com.thorg.core.data.core.NoteId
import com.thorg.core.graph.traverserL1.data.OriginExplorationRequest
import io.micronaut.core.annotation.Introspected
import io.micronaut.serde.annotation.Serdeable

/**
 * Represents a single origin node with its journey depth configuration.
 * Maps to OriginExplorationRequest internally.
 */
@Introspected
@Serdeable
data class OriginWithDepth(
  val noteId: NoteId,
  val journeyDepths: JourneyDepthsRequest,
) {
  /**
   * Converts API request to internal OriginExplorationRequest.
   */
  fun toOriginExplorationRequest(): OriginExplorationRequest =
    OriginExplorationRequest(
      originNoteId = noteId,
      allowedJourneyDepths = journeyDepths.toJourneyDepths(),
    )
}
