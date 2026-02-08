package com.thorg.serverInterface.data.request

import com.thorg.core.graph.traverserL1.data.JourneyDepths
import io.micronaut.core.annotation.Introspected
import io.micronaut.serde.annotation.Serdeable

/**
 * API request representation of journey depths configuration.
 * Maps to internal JourneyDepths class.
 *
 */
@Introspected
@Serdeable
data class JourneyDepthsRequest(
  val embed: Int? = null,
  val hierarchyDown: Int? = null,
  val hierarchyUpForOrigins: Int? = null,
  val namedWikiLink: Int? = null,
  val unnamedWikiLink: Int? = null,
  val incomingEmbed: Int? = null,
  val incomingNamedWikiLink: Int? = null,
  val incomingUnnamedWikiLink: Int? = null,
) {
  /**
   * Converts API request to internal JourneyDepths.
   *
   * TODO: have the defaults come from configuration instead of being hardcoded.
   *
   */
  fun toJourneyDepths(): JourneyDepths =
    JourneyDepths(
      embed = embed ?: Int.MAX_VALUE,
      hierarchyDown = hierarchyDown ?: 1,
      hierarchyUpForOrigins = hierarchyUpForOrigins ?: Int.MAX_VALUE,
      namedWikiLink = namedWikiLink ?: 1,
      unnamedWikiLink = unnamedWikiLink ?: 1,
      incomingEmbed = incomingEmbed ?: 1,
      incomingNamedWikiLink = incomingNamedWikiLink ?: 1,
      incomingUnnamedWikiLink = incomingUnnamedWikiLink ?: 1,
    )
}
