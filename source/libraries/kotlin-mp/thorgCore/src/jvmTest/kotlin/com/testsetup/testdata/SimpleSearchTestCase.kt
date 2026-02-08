package com.testsetup.testdata

import com.thorg.core.data.request.SimpleSearchRequestUI

class SimpleSearchTestCase(
  val description: String = "",
  val preConditionStateCheck: PreTestCaseExpectedState? = null,
  /**
   * A list of search requests is used to be able to compact multiple test cases
   * when the expected search replies are the same for multiple different
   * search requests.
   *
   * Each of these requests is expected to be called individually
   * (not in any combination)*/
  val searchRequests: List<SimpleSearchRequestUI>,
  /** Note names that are expected to be found with this search. */
  val expectedNoteNames: List<String> = listOf(),
  val expectedTopResultNoteName: String? = null,
  val expectedNoteNameSize: Int? = null,
  val orderedNoteNames: List<String> = listOf(),
  val nonExpectedNoteNames: List<String> = listOf(),
  val fuzziness: Int = 0,
)
