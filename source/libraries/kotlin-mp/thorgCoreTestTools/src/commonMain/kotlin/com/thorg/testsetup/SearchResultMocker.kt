package com.thorg.testsetup

import com.thorg.core.data.response.MatchType
import com.thorg.core.data.response.ScoreDetail
import com.thorg.core.data.response.SearchResult

data class SearchResultMockInput(
  val noteNamesOriginalCase: String,
  val scoreDetail: ScoreDetail =
    ScoreDetail(
      score = 1.0,
      matchType = MatchType.SEARCH_KEYWORD,
    ),
)

class SearchResultMocker {
  companion object {
    fun mockSearchResults(inputList: List<SearchResultMockInput>): MutableList<SearchResult> =
      inputList.map { mockSearchResult(it) }.toMutableList()

    fun mockSearchResult(input: SearchResultMockInput): SearchResult =
      SearchResult(
        NoteMocker.mockNoteWithName(input.noteNamesOriginalCase),
        input.scoreDetail,
      )
  }
}
