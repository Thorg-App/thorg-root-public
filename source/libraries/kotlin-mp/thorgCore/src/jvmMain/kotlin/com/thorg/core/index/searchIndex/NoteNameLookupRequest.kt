package com.thorg.core.index.searchIndex

import com.thorg.core.data.request.DateFilter
import kotlinx.serialization.Serializable

/**
 * Simplified request for name-only lookup, designed for auto-completion use cases.
 *
 * Unlike [WildcardLookupRequest], this request:
 * - Does not depend on UI-layer types (no LookupRequestUI)
 * - Uses a single lookup string instead of a list
 * - Is focused solely on note name matching
 */
@Serializable
data class NoteNameLookupRequest(
  val lookupString: String,
  override val maxResultCount: Int? = null,
  override val visitedDateFilter: DateFilter? = null,
  override val updateDateFilter: DateFilter? = null,
) : CommonRetrieveRequest {
  /**
   * Always null for auto-completion - subtree filtering is not needed.
   */
  override val inSubtreeNameFilter: String? = null

  override fun isEmptyOfQueryStrings(): Boolean = lookupString.isBlank()
}
