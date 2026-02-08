package com.thorg.core.index.searchIndex

import com.thorg.core.data.request.LookupRequestUI
import com.thorg.core.data.request.SimpleSearchRequestUI

interface SearchRequestConverter {
  /**
   * [[tm.doc.internal.file-lookup-query]]
   * thorg://notes/2xbub9o0zy24306c1cs7m5c/
   * */
  suspend fun convertLookupRequestIgnoreCase(lookupRequest: LookupRequestUI): WildcardLookupRequest

  fun convertToSimpleSearchRequest(searchRequest: SimpleSearchRequestUI): SimpleSearchRequest
}
