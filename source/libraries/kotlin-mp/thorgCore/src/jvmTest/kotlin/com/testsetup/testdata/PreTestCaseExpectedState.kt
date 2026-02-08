@file:OptIn(ExperimentalTime::class)

package com.testsetup.testdata

import kotlin.time.ExperimentalTime
import kotlin.time.Instant

data class NameAndDate(
  val noteName: String,
  val updatedDate: Instant,
)

/**
 *  This is used to for checking whether the repository is in expected state,
 *  for particular test.
 *
 *  Primary use case is to verify that update dates are actually what they are
 *  expected to be as they can accidentally be modified by browsing in the test
 *  repository and for some tests these dates can be quite important
 *  (like ordering same matches results by update date).
 *
 *  We can also consider setting the dates during testing into the repository.
 *  However, then we don't have the same state of the repository if we open it
 *  outside the test cases, to try things out. Hence, the next step could be some
 *  script that aligns test repository to be in the expected pre-condition state.
 *  But having these pre-conditions assertions likely gets us 80% there and is
 *  a simple approach.
 *  */
data class PreTestCaseExpectedState(
  val expectedNoteNamesToUpdateDates: List<NameAndDate>?,
)
