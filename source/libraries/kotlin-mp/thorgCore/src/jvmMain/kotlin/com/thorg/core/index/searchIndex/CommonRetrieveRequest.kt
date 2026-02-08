package com.thorg.core.index.searchIndex

import com.asgard.core.annotation.AnchorPoint
import com.thorg.core.data.request.DateFilter

fun isEmptyOfStringQuery(strings: List<String>): Boolean = strings.isEmpty() || strings.all { it.isBlank() }

interface CommonRetrieveRequest {
  val maxResultCount: Int?
  val updateDateFilter: DateFilter?

  /** Data for this filter comes from [Visit History](thorg://notes/8ibs0piy6rnlh33tewcgoby) */
  val visitedDateFilter: DateFilter?

  fun isEmptyOfQueryStrings(): Boolean

  /**
   * [CommonRetrieveRequest.inSubtreeNameFilter](thorg://notes/seugcbwy1w89rxypnnhmblg)
   * */
  @AnchorPoint("anchor_point.hIH15pQhcD9VjtS0St3i3lUV")
  val inSubtreeNameFilter: String?
}
