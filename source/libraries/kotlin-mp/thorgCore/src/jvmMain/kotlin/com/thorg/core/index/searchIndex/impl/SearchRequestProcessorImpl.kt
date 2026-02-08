package com.thorg.core.index.searchIndex.impl

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.out.Out
import com.asgard.core.out.OutFactory
import com.thorg.core.data.request.LookupRequestUI
import com.thorg.core.data.request.SimpleSearchRequestUI
import com.thorg.core.data.response.LookupReply
import com.thorg.core.data.response.SearchReply
import com.thorg.core.index.searchIndex.SearchIndex
import com.thorg.core.index.searchIndex.SearchRequestProcessor

@AnchorPoint("anchor_point.bwF2OWHNTPo3ygmptLiqZQ9E")
class SearchRequestProcessorImpl(
  private val searchIndex: SearchIndex,
  private val outFactory: OutFactory,
) : SearchRequestProcessor {
  private val out: Out = outFactory.getOutForClass(SearchRequestProcessorImpl::class)

  val searchRequestConverter =
    SearchRequestConverterImpl(outFactory)

  override suspend fun lookupIgnoreCase(lookupRequest: LookupRequestUI): LookupReply {
    val convertedLookupRequest = searchRequestConverter.convertLookupRequestIgnoreCase(lookupRequest)
    return searchIndex.lookup(convertedLookupRequest)
  }

  override suspend fun search(searchRequest: SimpleSearchRequestUI): SearchReply {
    val convertedSearchRequest = searchRequestConverter.convertToSimpleSearchRequest(searchRequest)
    return searchIndex.search(convertedSearchRequest)
  }
}
