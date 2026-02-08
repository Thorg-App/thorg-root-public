package com.thorg.core.index.searchIndex

import com.thorg.core.data.request.DateFilter
import com.thorg.core.data.request.LookupRequestUI
import kotlinx.serialization.Serializable

@Serializable
data class WildcardLookupRequest(
  val wildLookupStrings: List<String>,
  val originalLookupRequest: LookupRequestUI,
  override val maxResultCount: Int? = null,
  override val inSubtreeNameFilter: String? = null,
  override val updateDateFilter: DateFilter?,
  override val visitedDateFilter: DateFilter? = null,
) : CommonRetrieveRequest {
  override fun isEmptyOfQueryStrings(): Boolean = isEmptyOfStringQuery(wildLookupStrings)
}
