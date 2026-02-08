package com.thorg.core.index.searchIndex

import com.thorg.core.data.request.SimpleSearchRequestUI
import com.thorg.core.orchestration.config.SearchBoostConfigOverride

/**
 * Simple search request is envisioned to power simple UI search, where a user
 * isn't specifying what fields to search, but rather just a string to match against.
 *
 * As we add advanced search request we will allow the user to choose fields to search,
 * as well as allowing to search across fields. When we add advanced search request
 * the simple request will be mapped to an advanced search request prior to searching.
 *
 * Also, don't forget to look at [CommonRetrieveRequest] for some of the fields,
 * that you would expect to find here.
 * */
interface SimpleSearchRequest : CommonRetrieveRequest {
  /**
   * Values to match against.
   *
   * Values within a single string are expected to appear in the given order.
   * While individual strings can be matched in any order.
   * */
  val valuesToMatch: List<String>

  /** Related to [Secondary Query](thorg://notes/89ipihnou0xz1dwmz38s7js) */
  val secondaryQueryWildcardValues: List<String>

  /** Related to [Secondary Query](thorg://notes/89ipihnou0xz1dwmz38s7js)
   *
   *  You can set this value to 0 to disable secondary query. */
  val secondaryQueryResultThreshold: Int

  /** Set to 0 to have a non-fuzzy request. */
  val fuzzinessLevel: Int

  val hasPositiveFuzzinessLevel: Boolean get() = fuzzinessLevel > 0

  /**
   * [visitedDateSortThreshold](thorg://notes/vlmnvb2tpg9shwalt2wvarg)
   * */
  val visitedDateSortThreshold: Double?

  val originalSearchRequest: SimpleSearchRequestUI

  /**
   * Optional boost overrides for this search request.
   *
   * When set, these values override the corresponding fields in SearchBoostConfig
   * for this request only.
   */
  val searchBoostConfigOverride: SearchBoostConfigOverride?

  fun isTimeFiltered(): Boolean = originalSearchRequest.isTimeFiltered()
}
