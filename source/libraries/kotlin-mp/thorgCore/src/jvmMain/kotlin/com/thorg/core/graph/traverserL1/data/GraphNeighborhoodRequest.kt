package com.thorg.core.graph.traverserL1.data

import com.asgard.core.annotation.AnchorPoint
import com.thorg.core.data.core.NoteId

/**
 * Represents an exploration request for a specific origin node with its journey depths.
 */
data class OriginExplorationRequest(
  val originNoteId: NoteId,
  val allowedJourneyDepths: JourneyDepths = JourneyDepths(),
)

/** Traversal request to gather the Neighborhood nodes of the origin ids. */
data class GraphNeighborhoodRequest(
  // Primary constructor - per-origin exploration requests
  val originExplorationRequests: List<OriginExplorationRequest>,
) {
  // Secondary constructor for backward compatibility
  constructor(
    originNoteIds: List<NoteId>,
    allowedJourneyDepths: JourneyDepths = JourneyDepths(),
  ) : this(
    originExplorationRequests =
      originNoteIds.map { originId ->
        OriginExplorationRequest(
          originNoteId = originId,
          allowedJourneyDepths = allowedJourneyDepths,
        )
      },
  )

  // Convenience property for backward compatibility
  val originNoteIds: List<NoteId>
    get() = originExplorationRequests.map { it.originNoteId }
}

/**
 * [JourneyDepths](thorg://notes/g54lvk1xdu9f13p1tz7l932)
 *
 * Configures maximum traversal depth for each relationship type during graph exploration.
 *
 * Depth represents the number of "hops" allowed through each link type. Depth 0 = no traversal,
 * depth 1 = immediate neighbors only, Int.MAX_VALUE = no limit.
 *
 * Defaults favor deep embed exploration (content inclusion) while limiting wiki links
 * (prevents graph explosion). Hierarchy up collection only applies to origin nodes.
 */
@AnchorPoint("anchor_point.g54lvk1xdu9f13p1tz7l932")
data class JourneyDepths(
  val embed: Int = Int.MAX_VALUE,
  val hierarchyDown: Int = 1,
  val hierarchyUpForOrigins: Int = Int.MAX_VALUE,
  val namedWikiLink: Int = 1,
  val unnamedWikiLink: Int = 1,
  val incomingEmbed: Int = 1,
  val incomingNamedWikiLink: Int = 1,
  val incomingUnnamedWikiLink: Int = 1,
) {
  /**
   * Helper builder for builder [JourneyDepths] from ZEROed out values
   * instead of default values. */
  class ZeroedOutBuilder {
    var embed: Int = 0
    var hierarchyDown: Int = 0
    var hierarchyUpForOrigins: Int = 0
    var namedWikiLink: Int = 0
    var unnamedWikiLink: Int = 0
    var incomingEmbed: Int = 0
    var incomingNamedWikiLink: Int = 0
    var incomingUnnamedWikiLink: Int = 0

    fun build() =
      JourneyDepths(
        embed = embed,
        hierarchyDown = hierarchyDown,
        hierarchyUpForOrigins = hierarchyUpForOrigins,
        namedWikiLink = namedWikiLink,
        unnamedWikiLink = unnamedWikiLink,
        incomingEmbed = incomingEmbed,
        incomingNamedWikiLink = incomingNamedWikiLink,
        incomingUnnamedWikiLink = incomingUnnamedWikiLink,
      )
  }

  companion object {
    /** Build [JourneyDepths] from ZERO values at each depth instead of default values at each depth. */
    inline fun buildFromZeroedOut(block: ZeroedOutBuilder.() -> Unit): JourneyDepths = ZeroedOutBuilder().apply(block).build()
  }
}
