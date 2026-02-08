package com.thorg.core.data.response

import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.thorg.testsetup.SearchResultMockInput
import com.thorg.testsetup.SearchResultMocker
import com.thorg.testsetup.extensions.shouldHaveNoteNamesInOrder
import com.thorg.testsetup.extensions.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe

/**
 * [TODO: move-FoundNoteBundleTest](thorg://notes/9nhud6vbhqn6bclsq68bmph) */
class FoundNoteBundleTest :
  AsgardDescribeSpec({
    describe("addDeduplicating") {
      it("WHEN note already exists (same reference) THEN deduplicate") {
        val duplicatedResult = SearchResultMocker.mockSearchResult(SearchResultMockInput("a1"))
        val searchResults1 =
          listOf(
            duplicatedResult,
            SearchResultMocker.mockSearchResult(SearchResultMockInput("b2")),
          )

        val searchResults2 =
          listOf(
            duplicatedResult,
            SearchResultMocker.mockSearchResult(SearchResultMockInput("a3")),
          )

        val bundle1 = FoundNoteBundle(searchResults1)
        val bundle2 = FoundNoteBundle(searchResults2)

        val combinedBundle = bundle1.addDeduplicating(bundle2)

        combinedBundle shouldHaveSize 3
        combinedBundle shouldHaveNoteNamesInOrder
          listOf(
            "a1",
            "b2",
            "a3",
          )
      }

      it("WHEN different instances with same note ID THEN deduplicate based on note ID") {
        // Create two SearchResults with SAME note ID but different instances
        // Use same note name to ensure same ID (ID is derived from name via SHA256)
        val noteName = "test-note"

        // Create first SearchResult with keyword match
        val result1 =
          SearchResultMocker.mockSearchResult(
            SearchResultMockInput(
              noteNamesOriginalCase = noteName,
              scoreDetail =
                ScoreDetail(
                  score = 0.5,
                  matchType = MatchType.SEARCH_KEYWORD,
                ),
            ),
          )

        // Create second SearchResult with wildcard match (different instance, same name/ID)
        val result2 =
          SearchResultMocker.mockSearchResult(
            SearchResultMockInput(
              noteNamesOriginalCase = noteName,
              scoreDetail =
                ScoreDetail(
                  score = 4.0,
                  matchType = MatchType.SEARCH_WILDCARD,
                ),
            ),
          )

        // Verify they're different instances but same ID
        result1.note shouldNotBe result2.note // Different objects (reference inequality)
        result1.note.id shouldBe result2.note.id // Same ID (logical equality)

        val bundle1 = FoundNoteBundle(listOf(result1))
        val bundle2 = FoundNoteBundle(listOf(result2))

        val combined = bundle1.addDeduplicating(bundle2)

        // Should have only 1 result (result1 takes precedence)
        combined shouldHaveSize 1
        combined.searchResults
          .first()
          .score.matchType shouldBe MatchType.SEARCH_KEYWORD
      }
    }
  })
