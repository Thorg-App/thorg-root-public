package com.thorg.core.index.searchIndex.impl.queryExecutor

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.out.Out
import com.asgard.core.out.OutFactory
import com.thorg.core.data.core.Note
import com.thorg.core.data.response.FoundNoteBundle
import com.thorg.core.data.response.LookupReply
import com.thorg.core.data.response.MatchType
import com.thorg.core.data.response.ScoreDetail
import com.thorg.core.data.response.SearchReply
import com.thorg.core.data.response.SearchResult
import com.thorg.core.index.NoteIdIndex
import com.thorg.core.index.searchIndex.LuceneSearchExecutor
import com.thorg.core.index.searchIndex.NoteNameLookupRequest
import com.thorg.core.index.searchIndex.SimpleSearchRequest
import com.thorg.core.index.searchIndex.WildcardLookupRequest
import com.thorg.core.index.searchIndex.impl.NewNoteInSearchEligibilityChecker
import com.thorg.core.index.searchIndex.impl.SimpleSearchRequestImpl
import com.thorg.core.index.searchIndex.impl.data.IdAndScorePair
import com.thorg.core.index.searchIndex.impl.data.IndexDocumentFieldName
import com.thorg.core.index.searchIndex.impl.data.InnerSearchQuery
import com.thorg.core.index.searchIndex.impl.data.QueryWithMetadata
import com.thorg.core.serialization.JsonUtil
import org.apache.lucene.search.MatchAllDocsQuery
import org.apache.lucene.search.Sort
import org.apache.lucene.search.SortField
import kotlin.system.measureTimeMillis

class SearchQueryExecutorImpl(
  private val newNoteInSearchEligibilityChecker: NewNoteInSearchEligibilityChecker,
  private val searcher: LuceneSearchExecutor,
  private val queryFactory: QueryFactory,
  private val noteIdIndex: NoteIdIndex,
  private val outFactory: OutFactory,
) : SearchQueryExecutor {
  companion object {
    /**
     * Default threshold for grouping search results by score similarity before sorting by visit date.
     *
     * Results with scores within this threshold of each other are considered "similar enough"
     * that visit date should be the tiebreaker rather than the minor score difference.
     *
     * Related concept note:
     * [visitedDateSortThreshold](thorg://notes/vlmnvb2tpg9shwalt2wvarg)
     *
     * TODO: Make it configurable, and do more experimentation of what value makes
     * sense for setting this.
     * Related note:
     * [Make Search Boosts Configurable](thorg://notes/t5rugufv0s7wwgd4o7keof0)
     */
    const val DEFAULT_VISIT_DATE_SIMILARITY_THRESHOLD = 0.3

    val LOG_MESSAGE_WHEN_SEARCH_INDEXED_NOTE_ID_NOT_FOUND =
      "Note NOT found for id that we got from indexed search result. Not expected in regular operation but could come up in endurance testing. See [move-forward-if-noteid-not-found-after-search](thorg://notes/t0kvtq8q0u1guympflrca8q)"
  }

  private val out: Out = outFactory.getOutForClass(SearchQueryExecutorImpl::class)

  private val visitDateMatchThresholdAwareSorter =
    VisitDateMatchThresholdAwareSorter(
      DEFAULT_VISIT_DATE_SIMILARITY_THRESHOLD,
    )

  @AnchorPoint("anchor_point.nKaSUwGFA3SOK5misRU7uVY9")
  private suspend fun performSearch(innerSearchQuery: InnerSearchQuery): FoundNoteBundle {
    logPriorToSearch(innerSearchQuery)

    val unsortedResults = performSearchImplWithFiltering(innerSearchQuery)

    val sortedResults =
      visitDateMatchThresholdAwareSorter.sortResultsByVisitDateWithinThreshold(
        toSearchResults(unsortedResults, innerSearchQuery.matchType, innerSearchQuery),
        innerSearchQuery.visitedDateSortThreshold,
      )

    val foundBundle = FoundNoteBundle(sortedResults)

    logPostSearch(foundBundle, innerSearchQuery)

    return foundBundle
  }

  override suspend fun lookupInternal(lookupRequest: WildcardLookupRequest): LookupReply {
    // Note: This method may return stale data if called during or immediately after a write
    // operation (before the searcher refresh completes). This is an intentional design trade-off
    // for better read/write concurrency - see removal of waitForWriteToFinish() synchronization.

    return LookupReply(
      performSearch(
        InnerSearchQuery(
          queryFactory.buildLookupQuery(lookupRequest),
          metricName = "lookup_time",
          matchType = MatchType.LOOKUP_WILDCARD,
          maxResultCount = lookupRequest.maxResultCount,
        ),
      ),
    )
  }

  override suspend fun lookupNoteNameOnlyInternal(request: NoteNameLookupRequest): LookupReply {
    // Note: This method may return stale data if called during or immediately after a write
    // operation (before the searcher refresh completes). This is an intentional design trade-off
    // for better read/write concurrency.

    return LookupReply(
      performSearch(
        InnerSearchQuery(
          queryFactory.buildNoteNameLookupQuery(request),
          metricName = "lookup_note_name_only_time",
          matchType = MatchType.LOOKUP_WILDCARD,
          maxResultCount = request.maxResultCount,
        ),
      ),
    )
  }

  private suspend fun logPostSearch(
    foundBundle: FoundNoteBundle,
    innerSearchQuery: InnerSearchQuery,
  ) {
    out.debug(
      "performed_single_search_${innerSearchQuery.matchType}",
      values = {
        listOf(
          Val(innerSearchQuery.query.toString(), ValType.SEARCH_QUERY),
          Val(innerSearchQuery.matchType, ValType.MATCH_TYPE),
        )
      },
    )
  }

  @AnchorPoint("anchor_point.a0SWB8OH233oZAVIlnXpbljJ")
  private suspend fun performSearchImplWithFiltering(innerSearchQuery: InnerSearchQuery): List<IdAndScorePair> {
    val idAndScorePairs: List<IdAndScorePair>
    val timeTaken =
      measureTimeMillis {
        val maxResultsToCollect = innerSearchQuery.maxResultCountWithFallback

        // Perform the actual search on the Lucene index.
        idAndScorePairs = searcher.executeSearch(innerSearchQuery, maxResultsToCollect)
      }

    // Related bug note id that we are resolving with this filtering.
    // [[...search-with-update-range-throws-off-match-score]]/oesugltk4a625sgnjw5dmtg
    // Posted question regarding whether we can make the query account for this
    // case instead of filtering the results: https://stackoverflow.com/questions/78400260
    // for now filtering seems like a sufficient solution.
    val nonZeroScoredResults = idAndScorePairs.filter { it.score > 0.0 }

    // Apply additional sorting if scores are within the similarity threshold
    val finalResults =
      if (innerSearchQuery.shouldKeepZeroScoreDocs) {
        out.info("Keeping zero score docs.")
        idAndScorePairs
      } else {
        out.info("Filtering out zero score docs.")
        nonZeroScoredResults
      }

    out.info(
      "search_completed",
      Val(timeTaken, ValType.METRIC_MILLIS, name = innerSearchQuery.metricName),
      Val(idAndScorePairs.size.toLong(), ValType.SEARCH_HITS_COUNT, name = "search_hits_count_all"),
      Val(innerSearchQuery.query.toString(), ValType.SEARCH_QUERY),
      Val(
        nonZeroScoredResults.size.toLong(),
        ValType.NON_ZERO_SCORED_SEARCH_HIT_COUNT,
        name = "search_hits_count_non_zero_scored",
      ),
    )

    return finalResults
  }

  @AnchorPoint("anchor_point.bTnqqemPghXqf8635s0PbZTh")
  private suspend fun toSearchResults(
    idAndScorePairs: List<IdAndScorePair>,
    matchType: MatchType,
    innerSearchQuery: InnerSearchQuery,
  ): List<SearchResult> =
    idAndScorePairs
      .map { result ->
        toSearchResult(result, matchType, innerSearchQuery)
      }.filterNotNull()

  /**
   * Ran into NaN score when using MatchAllDocsQuery() query.
   * More context in https://chatgpt.com/share/6720f43f-dcb0-800d-ac45-a4553c79ce6d*/
  private fun safeScore(score: Double): Double = if (score.isNaN()) 0.0 else score

  @AnchorPoint("anchor_point.ifDzSDJrzT5LQ3rvRc0VJMnk")
  private suspend fun toSearchResult(
    result: IdAndScorePair,
    matchType: MatchType,
    innerSearchQuery: InnerSearchQuery,
  ): SearchResult? {
    val note = getNoteForResult(result, innerSearchQuery)

    if (note == null) {
      return null
    }

    return SearchResult(
      note = note,
      score =
        ScoreDetail(
          // Use safeScore to avoid NaN values
          score = safeScore(result.score),
          matchType = innerSearchQuery.matchType,
        ),
    )
  }

  private suspend fun logPriorToSearch(innerSearchQuery: InnerSearchQuery) {
    out.debug(
      // User agnostic values should be ok to log within the string descriptions.
      "starting_search_with_query match_type=${innerSearchQuery.matchType}",
      values = {
        listOf(
          Val(innerSearchQuery.query.toString(), ValType.SEARCH_QUERY),
          Val(innerSearchQuery.matchType, ValType.MATCH_TYPE),
        )
      },
    )
  }

  private suspend fun getNoteForResult(
    result: IdAndScorePair,
    innerSearchQuery: InnerSearchQuery,
  ): Note? {
    val note = this.noteIdIndex.getById(result.id)

    if (note == null) {
      // [move-forward-if-noteid-not-found-after-search](thorg://notes/t0kvtq8q0u1guympflrca8q)
      // @AnchorPoint("anchor_point.Wmz3EmwhxwuweIQWCjO7J4ql.E")
      out.error(
        LOG_MESSAGE_WHEN_SEARCH_INDEXED_NOTE_ID_NOT_FOUND,
        Val(result.id, ValType.NOTE_ID),
        Val(innerSearchQuery, ValType.INNER_SEARCH_QUERY),
      )
    }

    return note
  }

  override suspend fun searchInternal(simpleSearchRequest: SimpleSearchRequest): SearchReply {
    // Note: This method may return stale data if called during or immediately after a write
    // operation (before the searcher refresh completes). This is an intentional design trade-off
    // for better read/write concurrency - see removal of waitForWriteToFinish() synchronization.

    // Primary query: matching by keywords.
    var finalResult: FoundNoteBundle = performPrimarySearchQuery(simpleSearchRequest)

    // [Secondary Query](thorg://notes/89ipihnou0xz1dwmz38s7js)
    if (shouldPerformSecondaryQuery(finalResult, simpleSearchRequest)) {
      val matchingByWildcards = performSecondarySearchQuery(simpleSearchRequest)

      finalResult = finalResult.addDeduplicating(matchingByWildcards)
    } else {
      logSecondaryQueryNotPerformed(finalResult, simpleSearchRequest)
    }

    finalResult = finalResult.truncate(simpleSearchRequest.maxResultCount)

    return SearchReply(
      finalResult,
      simpleSearchRequest.originalSearchRequest,
      newNoteInSearchEligibilityChecker.checkEligibility(simpleSearchRequest),
    )
  }

  @AnchorPoint("anchor_point.HkCY8imHoyCA2ZxHw5iiNXnq")
  private suspend fun performPrimarySearchQuery(simpleSearchRequest: SimpleSearchRequest): FoundNoteBundle {
    out.debug("about_to_perform_primary_search", values = {
      listOf(
        Val(
          JsonUtil.Companion.toJson(
            SimpleSearchRequestImpl.serializer(),
            simpleSearchRequest as SimpleSearchRequestImpl,
          ),
          ValType.SEARCH_REQUEST_AS_JSON,
        ),
      )
    })

    return performSearch(
      InnerSearchQuery(
        queryFactory.buildSearchQuery(simpleSearchRequest),
        metricName = "search_time__search_keyword",
        matchType = MatchType.SEARCH_KEYWORD,
        maxResultCount = simpleSearchRequest.maxResultCount,
        visitedDateSortThreshold = simpleSearchRequest.visitedDateSortThreshold,
      ),
    )
  }

  /** [Secondary Query](thorg://notes/89ipihnou0xz1dwmz38s7js) */
  @AnchorPoint("anchor_point.m3Rw5xQnclmmUfKSAeRRugmM")
  private suspend fun performSecondarySearchQuery(simpleSearchRequest: SimpleSearchRequest): FoundNoteBundle {
    val secondaryQuery = queryFactory.buildSecondarySearchQuery(simpleSearchRequest)

    val matchingByWildcards =
      performSearch(
        InnerSearchQuery(
          secondaryQuery,
          metricName = "search_time__search_wildcard",
          matchType = MatchType.SEARCH_WILDCARD,
          maxResultCount = simpleSearchRequest.maxResultCount,
          visitedDateSortThreshold = simpleSearchRequest.visitedDateSortThreshold,
        ),
      )
    return matchingByWildcards
  }

  /** [Secondary Query](thorg://notes/89ipihnou0xz1dwmz38s7js) */
  @AnchorPoint("anchor_point.PFO97b2uylX3ZwrESnHXKn5l")
  private fun shouldPerformSecondaryQuery(
    previousQueryResults: FoundNoteBundle,
    simpleSearchRequest: SimpleSearchRequest,
  ): Boolean {
    if (simpleSearchRequest.isEmptyOfQueryStrings()) {
      // We do not perform secondary query if the primary query is empty as we already
      // would be matching all the docs we can with initial query in case of emtpy query.
      // so there is no point of attempting to perform secondary query.
      return false
    }

    return previousQueryResults.size < simpleSearchRequest.secondaryQueryResultThreshold
  }

  private suspend fun logSecondaryQueryNotPerformed(
    matchingByKeywords: FoundNoteBundle,
    simpleSearchRequest: SimpleSearchRequest,
  ) {
    out.info(
      "Secondary query not performed as primary query had results above secondary query threshold.",
      Val(matchingByKeywords.size, ValType.COUNT, name = "matching_by_keywords_count"),
      Val(
        simpleSearchRequest.secondaryQueryResultThreshold,
        ValType.COUNT,
        name = "secondary_query_result_threshold",
      ),
    )
  }

  override suspend fun recentlyUsedNotesInternal(count: Int): List<Note> {
    val query = MatchAllDocsQuery()
    val sort = Sort(SortField(IndexDocumentFieldName.VISITED_MILLIS.fieldName, SortField.Type.LONG, true))

    val innerSearchQuery =
      InnerSearchQuery(
        QueryWithMetadata(query, sort = sort, shouldKeepZeroScoreDocs = true),
        metricName = "recently_used_notes_query_time",
        matchType = MatchType.RECENTLY_USED,
        maxResultCount = count,
      )

    val idAndScorePairs = performSearchImplWithFiltering(innerSearchQuery)

    return idAndScorePairs.mapNotNull { result ->
      noteIdIndex.getById(result.id)
    }
  }
}
