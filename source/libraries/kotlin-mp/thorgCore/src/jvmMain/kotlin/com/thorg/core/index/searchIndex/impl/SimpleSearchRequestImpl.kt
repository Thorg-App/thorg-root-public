package com.thorg.core.index.searchIndex.impl

import com.thorg.core.Constants
import com.thorg.core.data.request.DateFilter
import com.thorg.core.data.request.SimpleSearchRequestUI
import com.thorg.core.index.searchIndex.SimpleSearchRequest
import com.thorg.core.index.searchIndex.isEmptyOfStringQuery
import com.thorg.core.orchestration.config.SearchBoostConfigOverride
import kotlinx.serialization.Serializable

@Serializable
class SimpleSearchRequestImpl(
  override val valuesToMatch: List<String> = emptyList(),
  override val secondaryQueryWildcardValues: List<String> = emptyList(),
  override val fuzzinessLevel: Int = 0,
  override val maxResultCount: Int? = null,
  override val updateDateFilter: DateFilter?,
  override val visitedDateFilter: DateFilter?,
  override val visitedDateSortThreshold: Double? = null,
  override val secondaryQueryResultThreshold: Int = Constants.Search.DEFAULT_SECONDARY_QUERY_RESULT_THRESHOLD,
  override val originalSearchRequest: SimpleSearchRequestUI,
  override val inSubtreeNameFilter: String? = null,
  override val searchBoostConfigOverride: SearchBoostConfigOverride? = null,
) : SimpleSearchRequest {
  override fun isEmptyOfQueryStrings(): Boolean = isEmptyOfStringQuery(valuesToMatch)
}
