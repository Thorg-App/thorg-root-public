package com.thorg.core.index.searchIndex

import com.asgard.core.annotation.AnchorPoint
import com.thorg.core.data.request.LookupRequestUI
import com.thorg.core.data.request.SimpleSearchRequestUI
import com.thorg.core.data.response.LookupReply
import com.thorg.core.data.response.SearchReply

/**
 * Search request processor will be in charge of performing any of the massaging
 * of the request prior to firing off the search request like splitting
 * using a helper class to format the search request from a string that user has given.
 *   */
@AnchorPoint("anchor_point.EsgzCFti22gzr7PdSULyTC1B")
interface SearchRequestProcessor {
  /**
   * Lookup a string, case-insensitive.
   * */
  suspend fun lookupIgnoreCase(lookupRequest: LookupRequestUI): LookupReply

  suspend fun lookupIgnoreCase(lookupString: String): LookupReply = lookupIgnoreCase(LookupRequestUI(lookupString))

  suspend fun search(searchRequest: SimpleSearchRequestUI): SearchReply
}
