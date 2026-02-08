package com.thorg.core.index.searchIndex.impl.data

import com.asgard.core.annotation.AnchorPoint
import org.apache.lucene.search.Query
import org.apache.lucene.search.Sort

@AnchorPoint("anchor_point.KdQVfzFZVXw4iQjlDQWQuEtI")
data class QueryWithMetadata(
  val value: Query,
  /**
   * When search/lookup is provided without any string values but with
   * a date filter we will want to keep zero score docs. This is because
   * at this time we are using FILTER for date filtering and FILTER does
   * not affect the scoring of documents (getting a score of 0 when they
   * are filtered by date filter only without string matching).
   * */
  val shouldKeepZeroScoreDocs: Boolean,
  val sort: Sort? = null,
)
