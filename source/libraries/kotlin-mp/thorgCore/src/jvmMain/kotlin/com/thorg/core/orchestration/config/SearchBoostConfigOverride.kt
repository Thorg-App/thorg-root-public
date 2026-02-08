package com.thorg.core.orchestration.config

import kotlinx.serialization.Serializable

/**
 * Optional override for [SearchBoostConfig] fields on a per-request basis.
 *
 * All fields are nullable. Non-null values will override the corresponding
 * field in the base [SearchBoostConfig] when merged via [SearchBoostConfig.copyWithOverrides].
 *
 * Primary use case: Auto-completion search uses higher boost for note name field
 * to prioritize name matches over content matches.
 */
@Serializable
data class SearchBoostConfigOverride(
  val noteIdBoost: Float? = null,
  val titleBoost: Float? = null,
  val titleExactBoost: Float? = null,
  val contentBoost: Float? = null,
  val contentExactBoost: Float? = null,
  val noteNameForSearchBoost: Float? = null,
  val noteNameForLookupBoost: Float? = null,
  val vaultNameForSearchBoost: Float? = null,
  val descriptionBoost: Float? = null,
  val descriptionExactBoost: Float? = null,
  val updatedMillisBoost: Float? = null,
  val osUpdatedMillisBoost: Float? = null,
  val visitedMillisBoost: Float? = null,
)
