package com.thorg.core.search.autocomplete

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.out.Out
import com.asgard.core.out.OutFactory
import com.thorg.core.data.core.Note
import com.thorg.core.data.request.SimpleSearchRequestUI
import com.thorg.core.index.searchIndex.SearchIndex
import com.thorg.core.index.searchIndex.SearchRequestConverter
import com.thorg.core.orchestration.config.SearchBoostConfig
import com.thorg.core.orchestration.config.SearchBoostConfigOverride

/**
 * Implementation of [AutoCompletionSearcher] that performs a single search query
 * with boosted note name matching.
 *
 * Uses higher boost for note name field ([BOOST_MULTIPLIER]x default) to prioritize name matches,
 * and a higher visitedDateSortThreshold ([BOOST_MULTIPLIER]x default) to prefer recently visited notes
 * among similar scores.
 *
 * @param searchBoostConfig Base boost configuration to derive multiplied values from.
 * @param defaultVisitedDateSortThreshold Default threshold for visit date sorting (from SearchQueryExecutor).
 */
@AnchorPoint("anchor_point.uV0nXrYqO5tShZaM7cWeF9LeK")
class AutoCompletionSearcherImpl(
  private val searchIndex: SearchIndex,
  private val searchRequestConverter: SearchRequestConverter,
  private val searchBoostConfig: SearchBoostConfig,
  private val defaultVisitedDateSortThreshold: Double,
  private val outFactory: OutFactory,
) : AutoCompletionSearcher {

  private val out: Out = outFactory.getOutForClass(AutoCompletionSearcherImpl::class)

  /** Derived boost value for note name (BOOST_MULTIPLIER x base config value). */
  private val autoCompleteNoteNameBoost: Float =
    searchBoostConfig.noteNameForSearchBoost * BOOST_MULTIPLIER

  /** Derived threshold for visit date sorting (BOOST_MULTIPLIER x default threshold). */
  private val autoCompleteVisitedDateSortThreshold: Double =
    defaultVisitedDateSortThreshold * BOOST_MULTIPLIER

  companion object {
    /** Multiplier applied to boost values for auto-completion search. */
    const val BOOST_MULTIPLIER = 1.5f
  }

  override suspend fun search(query: String, maxResults: Int): AutoCompletionResult {
    out.info(
      "auto_completion_search_started",
      Val(query, ValType.SEARCH_QUERY),
      Val(maxResults, ValType.COUNT, name = "max_results"),
    )

    if (query.isBlank()) {
      return handleEmptyQuery(maxResults)
    }

    return executeSingleSearch(query, maxResults)
  }

  /**
   * For empty queries, return recently visited notes.
   */
  private suspend fun handleEmptyQuery(maxResults: Int): AutoCompletionResult {
    out.info("auto_completion_empty_query_returning_recent_notes")

    val recentNotes = searchIndex.recentlyUsedNotes(maxResults)
    val items = recentNotes.map { it.toAutoCompletionItem() }

    out.info(
      "auto_completion_empty_query_completed",
      Val(items.size, ValType.COUNT, name = "result_count"),
    )

    return AutoCompletionResult(items)
  }

  /**
   * Execute a single search with boosted note name matching.
   */
  private suspend fun executeSingleSearch(query: String, maxResults: Int): AutoCompletionResult {
    val uiRequest = SimpleSearchRequestUI(
      searchString = query,
      maxResultCount = maxResults,
      visitedDateSortThreshold = autoCompleteVisitedDateSortThreshold,
      searchBoostConfigOverride = SearchBoostConfigOverride(
        noteNameForSearchBoost = autoCompleteNoteNameBoost,
      ),
    )

    val request = searchRequestConverter.convertToSimpleSearchRequest(uiRequest)
    val reply = searchIndex.search(request)

    val items = reply.noteBundle.asNotes().map { it.toAutoCompletionItem() }

    out.info(
      "auto_completion_search_completed",
      Val(query, ValType.SEARCH_QUERY),
      Val(items.size, ValType.COUNT, name = "result_count"),
    )

    return AutoCompletionResult(items)
  }

  /**
   * Convert a Note to AutoCompletionItem.
   */
  private fun Note.toAutoCompletionItem(): AutoCompletionItem = AutoCompletionItem(
    noteName = this.noteNameOriginalCase,
    noteId = this.id,
    noteTitle = this.title,
    vaultName = this.vault.name,
    vaultPath = this.vault.directory.absoluteNormalizedPathStr,
  )
}
