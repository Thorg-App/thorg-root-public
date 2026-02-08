package com.thorg.core.index.searchIndex.impl

import com.asgard.test.mock.Mocker
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.thorg.core.data.response.MatchType
import com.thorg.core.data.response.ScoreDetail
import com.thorg.core.data.response.SearchResult
import com.thorg.core.index.searchIndex.impl.queryExecutor.VisitDateMatchThresholdAwareSorter
import com.thorg.testsetup.NoteMocker
import io.kotest.matchers.shouldBe

private const val LARGE_THRESHOLD = 10.0
private const val SAME_SCORE = 5.0
private const val SAME_VISIT_DATE = 1000L

/** Creates a [SearchResult] with the given score and lastVisitedMillis. */
private fun createSearchResultWithVisitDate(
  noteName: String,
  score: Double,
  lastVisitedMillis: Long,
): SearchResult {
  val mockNote = NoteMocker.mockNoteWithName(noteName)
  Mocker.coEvery { mockNote.lastVisitedMillis() } returns lastVisitedMillis
  return SearchResult(
    note = mockNote,
    score = ScoreDetail(score = score, matchType = MatchType.SEARCH_KEYWORD),
  )
}

class VisitDateMatchThresholdAwareSorterTest :
  AsgardDescribeSpec({
    val sorter = VisitDateMatchThresholdAwareSorter(defaultSimilarityThreshold = LARGE_THRESHOLD)

    describe("sortResultsByVisitDateWithinThreshold") {

      describe("GIVEN results with the same score AND the same visit date") {
        val resultA = createSearchResultWithVisitDate("noteA", SAME_SCORE, SAME_VISIT_DATE)
        val resultB = createSearchResultWithVisitDate("noteB", SAME_SCORE, SAME_VISIT_DATE)
        val resultC = createSearchResultWithVisitDate("noteC", SAME_SCORE, SAME_VISIT_DATE)

        val inputOrder = listOf(resultA, resultB, resultC)

        describe("WHEN sorted") {
          val sorted = sorter.sortResultsByVisitDateWithinThreshold(
            searchResults = inputOrder,
            visitDateSortThreshold = null,
          )

          it("THEN the original order is preserved (stable sort)") {
            sorted.map { it.note.noteNameOriginalCase } shouldBe
              listOf("noteA", "noteB", "noteC")
          }
        }
      }

      describe("GIVEN results with the same score but DIFFERENT visit dates") {
        val resultOldest = createSearchResultWithVisitDate("noteOldest", SAME_SCORE, 1000L)
        val resultNewest = createSearchResultWithVisitDate("noteNewest", SAME_SCORE, 3000L)
        val resultMiddle = createSearchResultWithVisitDate("noteMiddle", SAME_SCORE, 2000L)

        val inputOrder = listOf(resultOldest, resultNewest, resultMiddle)

        describe("WHEN sorted") {
          val sorted = sorter.sortResultsByVisitDateWithinThreshold(
            searchResults = inputOrder,
            visitDateSortThreshold = null,
          )

          it("THEN results are ordered by visit date descending (most recently visited first)") {
            sorted.map { it.note.noteNameOriginalCase } shouldBe
              listOf("noteNewest", "noteMiddle", "noteOldest")
          }
        }
      }

      describe("GIVEN results with DIFFERENT scores outside threshold") {
        val highScoreOldVisit = createSearchResultWithVisitDate("highScore", 10.0, 1000L)
        val lowScoreFreshVisit = createSearchResultWithVisitDate("lowScore", 1.0, 3000L)

        val inputOrder = listOf(highScoreOldVisit, lowScoreFreshVisit)

        describe("WHEN sorted with a small threshold") {
          val smallThresholdSorter = VisitDateMatchThresholdAwareSorter(defaultSimilarityThreshold = 0.1)
          val sorted = smallThresholdSorter.sortResultsByVisitDateWithinThreshold(
            searchResults = inputOrder,
            visitDateSortThreshold = null,
          )

          it("THEN score order is preserved because items are in different groups") {
            sorted.map { it.note.noteNameOriginalCase } shouldBe
              listOf("highScore", "lowScore")
          }
        }
      }
    }
  })
