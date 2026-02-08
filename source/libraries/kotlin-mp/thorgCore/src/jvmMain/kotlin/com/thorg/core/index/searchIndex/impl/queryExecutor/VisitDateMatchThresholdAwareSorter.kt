package com.thorg.core.index.searchIndex.impl.queryExecutor

import com.asgard.core.annotation.AnchorPoint
import com.thorg.core.data.response.SearchResult
import kotlin.math.abs

/**
 * [visitedDateSortThreshold](thorg://notes/vlmnvb2tpg9shwalt2wvarg)
 * */
@AnchorPoint("anchor_point.a4Nx2KKmEV1TJPAJcKVJIKuQ.E")
class VisitDateMatchThresholdAwareSorter(
  private val defaultSimilarityThreshold: Double,
) {
  /**
   * Re-sorts the results that have similar match scores by visit date.
   *
   * Groups results based on similarity threshold and then sorts each group by visit date.
   */
  suspend fun sortResultsByVisitDateWithinThreshold(
    searchResults: List<SearchResult>,
    visitDateSortThreshold: Double?,
  ): List<SearchResult> {
    // Step 1: Group results based on similarity threshold
    val groupedResults = groupResultsByScoreThreshold(searchResults, visitDateSortThreshold)

    // Step 2: Sort each group by visited millis and then flatten the
    // results back into a list.
    return groupedResults.flatMap { group ->
      sortGroupByVisitDate(group)
    }
  }

  /**
   * Groups results by their score, grouping results that are within the similarity threshold.
   * The comparison is done with the first score in the current group.
   */
  private fun groupResultsByScoreThreshold(
    searchResults: List<SearchResult>,
    visitDateSortThreshold: Double?,
  ): List<List<SearchResult>> {
    val sortedByScore = searchResults.sortedByDescending { it.score.score }
    val groupedResults = mutableListOf<List<SearchResult>>()
    var currentGroup = mutableListOf<SearchResult>()

    sortedByScore.forEach { result ->
      if (doesFitIntoCurrentGroup(currentGroup, result, visitDateSortThreshold)) {
        currentGroup.add(result)
      } else {
        groupedResults.add(currentGroup)
        currentGroup = mutableListOf(result)
      }
    }

    // Add the last group if not empty
    if (currentGroup.isNotEmpty()) {
      groupedResults.add(currentGroup)
    }

    return groupedResults
  }

  private fun doesFitIntoCurrentGroup(
    currentGroup: MutableList<SearchResult>,
    result: SearchResult,
    visitDateSortThreshold: Double?,
  ): Boolean =
    currentGroup.isEmpty() ||
      isWithinSimilarityThreshold(
        currentGroup.first().score.score,
        result.score.score,
        visitDateSortThreshold,
      )

  /**
   * Sorts a group of results by their last visited in descending order.
   */
  private suspend fun sortGroupByVisitDate(group: List<SearchResult>): List<SearchResult> =
    group
      .map { ResultWithVisitedCached(it, it.note.lastVisitedMillis()) }
      .sortedByDescending { it.lastVisitedMillis }
      .map { it.searchResult }

  private fun isWithinSimilarityThreshold(
    score1: Double,
    score2: Double,
    visitDateSortThreshold: Double?,
  ): Boolean {
    val similarityThreshold = visitDateSortThreshold ?: defaultSimilarityThreshold

    return abs(score1 - score2) <= similarityThreshold
  }
}

data class ResultWithVisitedCached(
  val searchResult: SearchResult,
  val lastVisitedMillis: Long,
)
