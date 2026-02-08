package com.thorg.core.index.searchIndex

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.lifecycle.AsgardCloseable
import com.thorg.core.index.searchIndex.impl.data.IdAndScorePair
import com.thorg.core.index.searchIndex.impl.data.InnerSearchQuery

@AnchorPoint("anchor_point.wCQqx6aSdFRKxjeEzCqAv6RO")
interface LuceneSearchExecutor : AsgardCloseable {
  suspend fun executeSearch(
    innerSearchQuery: InnerSearchQuery,
    maxResultsToCollect: Int,
  ): List<IdAndScorePair>

  /**
   * See [Have to Refresh Reader](thorg://notes/r1casmjb4n92yok4baorx7d/)
   */
  fun refresh()
}
