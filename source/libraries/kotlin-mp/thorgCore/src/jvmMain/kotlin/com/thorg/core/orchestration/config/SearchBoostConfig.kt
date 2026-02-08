package com.thorg.core.orchestration.config

import com.asgard.core.annotation.AnchorPoint
import kotlinx.serialization.Serializable

/**
 * Configuration for Lucene search field boost values.
 *
 * Boost values affect how scores are weighted across different fields during search.
 * Higher boost values give that field more importance in the overall relevance score.
 *
 * Note: This config creates knowledge duplication with
 * IndexDocumentFieldName enum (ref.anchor_point.EJMmTPjCzeaUatgmS3gmN5nU.E).
 * Trade-off: Compile-time safety (exhaustive when) over perfect DRY.
 */
@AnchorPoint("anchor_point.LKmYoxFirStSZLUUDcAtyrFM.E")
@Serializable
data class SearchBoostConfig(
  val noteIdBoost: Float = 1.0f,
  val contentBoost: Float = 1.0f,
  val contentExactBoost: Float = 1.0f,
  val titleBoost: Float = 1.5f,
  val titleExactBoost: Float = 1.5f,
  // Let's make it so the boost for the ancestor titles is in between the content and title boosts.
  val titleWithAncestorsBoost: Float = (contentBoost + titleBoost) / 2,
  val titleWithAncestorsExactBoost: Float = (contentExactBoost + titleExactBoost) / 2,
  val noteNameForSearchBoost: Float = 1.6f,
  val noteNameForLookupBoost: Float = 1.0f,
  val vaultNameForSearchBoost: Float = 0.5f,
  val descriptionBoost: Float = 1.0f,
  val descriptionExactBoost: Float = 1.0f,
  val updatedMillisBoost: Float = 1.0f,
  val osUpdatedMillisBoost: Float = 1.0f,
  val visitedMillisBoost: Float = 1.0f,
) {
  /**
   * Creates a new config with values from [override] where non-null, keeping original values otherwise.
   *
   * @param override Optional partial override. If null, returns this instance unchanged.
   * @return A new [SearchBoostConfig] with merged values, or this instance if override is null.
   */
  fun copyWithOverrides(override: SearchBoostConfigOverride?): SearchBoostConfig {
    if (override == null) return this

    return copy(
      noteIdBoost = override.noteIdBoost ?: noteIdBoost,
      titleBoost = override.titleBoost ?: titleBoost,
      titleExactBoost = override.titleExactBoost ?: titleExactBoost,
      contentBoost = override.contentBoost ?: contentBoost,
      contentExactBoost = override.contentExactBoost ?: contentExactBoost,
      noteNameForSearchBoost = override.noteNameForSearchBoost ?: noteNameForSearchBoost,
      noteNameForLookupBoost = override.noteNameForLookupBoost ?: noteNameForLookupBoost,
      vaultNameForSearchBoost = override.vaultNameForSearchBoost ?: vaultNameForSearchBoost,
      descriptionBoost = override.descriptionBoost ?: descriptionBoost,
      descriptionExactBoost = override.descriptionExactBoost ?: descriptionExactBoost,
      updatedMillisBoost = override.updatedMillisBoost ?: updatedMillisBoost,
      osUpdatedMillisBoost = override.osUpdatedMillisBoost ?: osUpdatedMillisBoost,
      visitedMillisBoost = override.visitedMillisBoost ?: visitedMillisBoost,
    )
  }

  companion object {
    /**
     * Standard boost configuration with reasonable defaults.
     * Exact match fields use 1.0f instead of legacy 0.01f values.
     */
    fun standard(): SearchBoostConfig = SearchBoostConfig()

    /**
     * Legacy boost configuration matching the original enum defaultBoost values.
     * Use this in tests to maintain pre-existing result ordering.
     */
    fun legacy(): SearchBoostConfig =
      SearchBoostConfig(
        titleExactBoost = 0.01f,
        contentExactBoost = 0.01f,
        descriptionExactBoost = 0.01f,
        vaultNameForSearchBoost = 0.5f,
      )
  }
}
