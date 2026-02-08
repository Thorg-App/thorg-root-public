package com.thorg.core.search.autocomplete

import com.asgard.core.annotation.AnchorPoint

/**
 * Provides auto-completion search functionality for wiki-links.
 *
 * Executes multiple parallel queries with different time filters and priority tiers
 * to provide the most relevant suggestions.
 *
 * ## Timeout Behavior
 * The implementation uses a 5-second timeout for the overall parallel query execution.
 * If the timeout is reached, empty results are returned rather than partial results.
 *
 * **Future Enhancement**: Consider preserving partial results when timeout occurs.
 * Currently, if 13 of 14 queries complete but one times out, all results are discarded.
 * This is acceptable for Phase 01 given the generous 5-second timeout, but could be
 * improved in future iterations to return completed query results before timeout.
 */
@AnchorPoint("anchor_point.sT9mWqXpN4sRhYzLcVbE8KdJ")
interface AutoCompletionSearcher {
  /**
   * Search for auto-completion suggestions.
   *
   * Executes 14 parallel queries:
   * - Tier 1 (queries 1-7): Name-only lookup (matches note names)
   * - Tier 2 (queries 8-14): Full content search (matches names and content)
   *
   * Results are:
   * - Deduplicated by note name (case-insensitive), keeping first occurrence
   * - Ordered by priority (Tier 1 results before Tier 2)
   * - Truncated to [maxResults]
   *
   * @param query The search query string (can be empty for recently visited notes)
   * @param maxResults Maximum number of results to return
   * @return Auto-completion results
   */
  suspend fun search(
    query: String,
    maxResults: Int = DEFAULT_MAX_RESULTS,
  ): AutoCompletionResult

  companion object {
    const val DEFAULT_MAX_RESULTS = 20
  }
}
