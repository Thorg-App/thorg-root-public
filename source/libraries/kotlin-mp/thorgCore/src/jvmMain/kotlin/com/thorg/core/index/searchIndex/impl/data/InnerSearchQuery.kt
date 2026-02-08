package com.thorg.core.index.searchIndex.impl.data

import com.asgard.core.annotation.AnchorPoint
import com.thorg.core.Constants
import com.thorg.core.data.response.MatchType
import com.thorg.core.index.searchIndex.impl.data.QueryWithMetadata
import org.apache.lucene.search.Query
import org.apache.lucene.search.Sort

@AnchorPoint("anchor_point.oL7Iab173zkBOgZgHyNDM9gd")
class InnerSearchQuery {
  val query: Query

  /**
   * In most cases sort is going to be 'null' which will cause lucene to sort
   * by the relevance scores. In special cases such as querying without a query
   * string (empty query) we will use sort to get the most relevant results.
   *
   * For example sorting by update date or by visitation date for empty query. */
  val sort: Sort?
  val metricName: String
  val maxResultCount: Int?
  val matchType: MatchType

  /**
   * Refer to [[QueryWithMetadata.shouldKeepZeroScoreDocs]] */
  val shouldKeepZeroScoreDocs: Boolean

  /**
   * [visitedDateSortThreshold](thorg://notes/vlmnvb2tpg9shwalt2wvarg)
   *
   * If not specified will fall back to default value.
   * */
  val visitedDateSortThreshold: Double?

  constructor(
    query: QueryWithMetadata,
    metricName: String,
    matchType: MatchType,
    maxResultCount: Int? = null,
    visitedDateSortThreshold: Double? = null,
  ) {
    this.query = query.value
    this.metricName = metricName
    this.matchType = matchType
    this.maxResultCount = maxResultCount
    this.shouldKeepZeroScoreDocs = query.shouldKeepZeroScoreDocs
    this.visitedDateSortThreshold = visitedDateSortThreshold
    this.sort = query.sort
  }

  // getter for max results with fall back
  val maxResultCountWithFallback: Int
    get() = maxResultCount ?: Constants.Search.Companion.DEFAULT_MAX_RESULTS_TO_COLLECT

  override fun toString(): String =
    "InnerSearchQuery(query=$query, sort=$sort, metricName='$metricName', maxResultCount=$maxResultCount, matchType=$matchType, shouldKeepZeroScoreDocs=$shouldKeepZeroScoreDocs, visitedDateSortThreshold=$visitedDateSortThreshold)"
}
