@file:OptIn(ExperimentalTime::class)

package com.thorg.core.index.searchIndex.impl.queryExecutor

import com.thorg.core.data.request.DateFilter
import com.thorg.core.index.searchIndex.impl.data.IndexDocumentFieldName
import org.apache.lucene.document.LongPoint
import org.apache.lucene.search.BooleanClause
import org.apache.lucene.search.BooleanQuery
import kotlin.time.ExperimentalTime

fun BooleanQuery.Builder.addDateFilter(
  dateFilter: DateFilter,
  dateFilterIndexDocumentFieldName: IndexDocumentFieldName,
) {
  val dateRange = dateFilter.toDateFilterRange()
  val isEitherBoundaryPresent = dateRange.fromInclusive != null || dateRange.toInclusive != null

  if (isEitherBoundaryPresent) {
    val fromMillis = dateRange.fromInclusive?.toEpochMilliseconds() ?: Long.MIN_VALUE
    val toMillis = dateRange.toInclusive?.toEpochMilliseconds() ?: Long.MAX_VALUE

    // This range query is inclusive.
    val dateRangeQuery =
      LongPoint.newRangeQuery(
        dateFilterIndexDocumentFieldName.fieldName,
        fromMillis,
        toMillis,
      )

    // FILTER: This clause is used for filtering purposes only. It does not affect the
    // scoring of documents; it only determines whether a document should be included
    // based on the filtering criteria. This is useful when you want to apply a criteria
    // that segments your data but isn’t directly related to the relevance or importance
    // of the document in terms of search results.
    this.add(dateRangeQuery, BooleanClause.Occur.FILTER)
  }
}
