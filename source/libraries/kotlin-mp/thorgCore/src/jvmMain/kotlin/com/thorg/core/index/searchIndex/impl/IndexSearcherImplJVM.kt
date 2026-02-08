package com.thorg.core.index.searchIndex.impl

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.out.Out
import com.asgard.core.out.OutFactory
import com.thorg.core.index.searchIndex.LuceneSearchExecutor
import com.thorg.core.index.searchIndex.impl.data.IdAndScorePair
import com.thorg.core.index.searchIndex.impl.data.IndexDocumentFieldName
import com.thorg.core.index.searchIndex.impl.data.InnerSearchQuery
import com.thorg.core.index.searchIndex.impl.serialization.QuerySerializer
import org.apache.lucene.search.*
import org.apache.lucene.search.IndexSearcher
import org.apache.lucene.search.IndexSearcher as LuceneLibIndexSearcher

// TODO: Rename file to match class (not renaming right now due to changes in flight)
@AnchorPoint("anchor_point.E1faHQi7L9617CfMe54yFjqy")
class LuceneSearchExecutorImpl : LuceneSearchExecutor {
  private val searcherManager: SearcherManager
  private val out: Out
  private val querySerializer: QuerySerializer

  constructor(searcherManager: SearcherManager, outFactory: OutFactory) {
    this.searcherManager = searcherManager
    this.out = outFactory.getOutForClass(LuceneSearchExecutorImpl::class)
    this.querySerializer = QuerySerializer(outFactory)
  }

  override suspend fun executeSearch(
    innerSearchQuery: InnerSearchQuery,
    maxResultsToCollect: Int,
  ): List<IdAndScorePair> {
    val searcher = searcherManager.acquire()

    try {
      val topDocs = getTopDocs(searcher, innerSearchQuery)

      val scoredResults = toIdScorePairs(topDocs, searcher)
      return scoredResults
    } finally {
      searcherManager.release(searcher)
    }
  }

  private fun getTopDocs(
    searcher: IndexSearcher,
    innerSearchQuery: InnerSearchQuery,
  ): TopDocs =
    if (innerSearchQuery.sort != null) {
      searcher.search(innerSearchQuery.query, innerSearchQuery.maxResultCountWithFallback, innerSearchQuery.sort)
    } else {
      searcher.search(innerSearchQuery.query, innerSearchQuery.maxResultCountWithFallback)
    }

  override fun refresh() {
    searcherManager.maybeRefreshBlocking()
  }

  override suspend fun close() {
    searcherManager.close()
  }

  fun toIdScorePairs(
    hits: TopDocs,
    searcher: LuceneLibIndexSearcher,
  ): List<IdAndScorePair> {
    val storedFields = searcher.storedFields()
    val results =
      hits.scoreDocs.map { scoreDoc ->
        val doc = storedFields.document(scoreDoc.doc)

        IdAndScorePair(
          doc.get(IndexDocumentFieldName.NOTE_ID.fieldName),
          score = scoreDoc.score.toDouble(),
        )
      }

    return results
  }
}
