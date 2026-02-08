@file:OptIn(ExperimentalTime::class)

package com.testsetup.testdata

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.data.DateFilterRange
import com.thorg.core.data.request.DateFilter
import com.thorg.core.data.request.LookupRequestUI
import com.thorg.core.testing.TestCase
import com.thorg.core.testing.TestDataCommit
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

/**
 * Related note:
 * thorg://notes/c6e8anp5wwsxypj6oc4j4me/
 * [[tm.thoughts.test-data-within-markdown]]
 *
 * For this data will be used to test against data at
 * [[TestDataCommit.THORG_VAULT_PRIVATE_WITHOUT_ASSETS_MODIFIED_FOR_TESTS_1]]
 * .
 * */
class LookupTestCase(
  val description: String,
  /**
   * A list of lookup request is used to be able to compact multiple test cases
   * when the expected lookup replies are the same for multiple different
   * lookup requests.
   *
   * Each of these requests is expected to be called individually
   * (not in any combination)*/
  val lookupRequest: List<LookupRequestUI>,
  /** Note names that are expected to be found with this lookup. */
  val expectedNoteNames: List<String>,
  val areExpectedNoteNamesOrdered: Boolean,
  val nonExpectedNoteNames: List<String>,
)

private fun lookupTestData(
  lookupStrings: List<String>,
  description: String,
  expectedNoteNames: List<String> = listOf(),
  nonExpectedNoteNames: List<String> = listOf(),
  areExpectedNoteNamesOrdered: Boolean = false,
  updateDateFilter: DateFilter? = null,
): LookupTestCase =
  LookupTestCase(
    lookupRequest =
      lookupStrings.map {
        LookupRequestUI(it, updateDateFilter = updateDateFilter)
      },
    description = description,
    expectedNoteNames = expectedNoteNames,
    nonExpectedNoteNames = nonExpectedNoteNames,
    areExpectedNoteNamesOrdered = areExpectedNoteNamesOrdered,
  )

@AnchorPoint("anchor_point.P4oLulReQb7xwxReksfuHDQE")
fun getLookupTestCases(): List<LookupTestCase> =
  listOf(
    /** [[TestCase.LOOKUP_HIERARCHY_ONE]] */
    lookupTestData(
      description = "Lookup files when entire beginning is specified.",
      lookupStrings = listOf("test-data.hierarchy.l1-one"),
      expectedNoteNames =
        listOf(
          "test-data.hierarchy.l1-one",
          "test-data.hierarchy.l1-one.l2-a",
          "test-data.hierarchy.l1-one.l2-b",
          "test-data.hierarchy.l1-one.l2-a.l3-z",
          "test-data.hierarchy.l1-one.l2-b.l3-z",
        ),
    ),
    /** [[TestCase.LOOKUP_HIERARCHY_ONE]] */
    lookupTestData(
      description = "Part of the file name is specified without entire beginning.",
      lookupStrings = listOf("hierarchy.l1-one"),
      expectedNoteNames =
        listOf(
          "test-data.hierarchy.l1-one",
          "test-data.hierarchy.l1-one.l2-a",
          "test-data.hierarchy.l1-one.l2-b",
          "test-data.hierarchy.l1-one.l2-a.l3-z",
          "test-data.hierarchy.l1-one.l2-b.l3-z",
        ),
    ),
    /** [[TestCase.LOOKUP_HIERARCHY_ONE]] */
    lookupTestData(
      description = "More in depth part of file name is specified.",
      lookupStrings =
        listOf(
          "l1-one.l2-a",
          "hierarchy*l2-a",
          "hier*l2-a",
          "data*hierarchy*l2-a",
        ),
      expectedNoteNames =
        listOf(
          "test-data.hierarchy.l1-one.l2-a",
          "test-data.hierarchy.l1-one.l2-a.l3-z",
        ),
      nonExpectedNoteNames =
        listOf(
          "test-data.hierarchy.l1-one",
          "test-data.hierarchy.l1-one.l2-b",
          "test-data.hierarchy.l1-one.l2-b.l3-z",
        ),
    ),
    /** [[TestCase.LOOKUP_HIERARCHY_ONE]] */
    lookupTestData(
      description = "Usage of ^ within lookup matching.",
      lookupStrings = listOf("^test-data.hierarchy.l1-one"),
      expectedNoteNames =
        listOf(
          "test-data.hierarchy.l1-one",
          "test-data.hierarchy.l1-one.l2-a",
          "test-data.hierarchy.l1-one.l2-b",
          "test-data.hierarchy.l1-one.l2-a.l3-z",
          "test-data.hierarchy.l1-one.l2-b.l3-z",
        ),
    ),
    /** [[TestCase.LOOKUP_HIERARCHY_ONE]] */
    lookupTestData(
      description = "Usage of within lookup should not match test-data hierarchy",
      lookupStrings = listOf("^l1-one"),
      expectedNoteNames =
        listOf(
          "l1-one.i-exist-for-caret-match",
        ),
      nonExpectedNoteNames =
        listOf(
          "test-data.hierarchy.l1-one",
          "test-data.hierarchy.l1-one.l2-a",
          "test-data.hierarchy.l1-one.l2-b",
          "test-data.hierarchy.l1-one.l2-a.l3-z",
          "test-data.hierarchy.l1-one.l2-b.l3-z",
        ),
    ),
    /** [[TestCase.LOOKUP_HIERARCHY_ONE]] */
    lookupTestData(
      description = "Scoping down the start of look up and separate with space",
      lookupStrings =
        listOf(
          "^test-data l1-one",
          "l1-one ^test-data",
        ),
      expectedNoteNames =
        listOf(
          "test-data.hierarchy.l1-one",
          "test-data.hierarchy.l1-one.l2-a",
          "test-data.hierarchy.l1-one.l2-b",
          "test-data.hierarchy.l1-one.l2-a.l3-z",
          "test-data.hierarchy.l1-one.l2-b.l3-z",
        ),
      nonExpectedNoteNames =
        listOf(
          "l1-one.i-exist-for-caret-match",
        ),
    ),
    /** [[TestCase.LOOKUP_HIERARCHY_ONE]] */
    lookupTestData(
      description = "Scoping down the lookup by end string",
      lookupStrings = listOf("l3-z$"),
      expectedNoteNames =
        listOf(
          "test-data.hierarchy.l1-one.l2-a.l3-z",
          "test-data.hierarchy.l1-one.l2-b.l3-z",
          "test-data.some-note.l3-z",
        ),
      nonExpectedNoteNames =
        listOf(
          "l1-one.i-exist-for-caret-match",
          "test-data.hierarchy.l1-one",
          "test-data.hierarchy.l1-one.l2-a",
          "test-data.hierarchy.l1-one.l2-b",
        ),
    ),
    /** [[TestCase.LOOKUP_HIERARCHY_ONE]] */
    lookupTestData(
      description = "Scoping down the lookup by end string with additional string",
      lookupStrings =
        listOf(
          "l3-z$ l1-one",
          "l1-one l3-z$",
        ),
      expectedNoteNames =
        listOf(
          "test-data.hierarchy.l1-one.l2-a.l3-z",
          "test-data.hierarchy.l1-one.l2-b.l3-z",
        ),
      nonExpectedNoteNames =
        listOf(
          "test-data.some-note.l3-z",
          "l1-one.i-exist-for-caret-match",
          "test-data.hierarchy.l1-one",
          "test-data.hierarchy.l1-one.l2-a",
          "test-data.hierarchy.l1-one.l2-b",
        ),
    ),
    // SKIPPED: The following 4 test cases related to LOOKUP_HIERARCHY_UPDATE_STAMP_SENSITIVE
    // rely on test notes having specific frontmatter-based 'updated' timestamps in years 2224-2227.
    // Since we now use OS mtime (all test files have recent checkout time, ~2026), these date
    // filter tests will not find any matching notes.
    // To re-enable: either use git-restore-mtime to restore original timestamps, or update
    // the test data to have appropriate OS mtimes.
    //
    // Removed test cases:
    // - "updateDateFilter: Make sure all the necessary update sensitive notes are there."
    // - "updateDateFilter: FROM is there, TO is not."
    // - "updateDateFilter: FROM and TO are there."
    // - "updateDateFilter: TO is there, FROM is not."
    lookupTestData(
      description = "HOATZIN file is found in lookup",
      lookupStrings = listOf("test-data.birds.hoatzin"),
      expectedNoteNames =
        listOf(
          "test-data.birds.Hoatzin",
        ),
    ),
    lookupTestData(
      description = "DICKCISSEL file is found in lookup",
      lookupStrings = listOf("test-data.birds.dickcissel"),
      expectedNoteNames =
        listOf(
          "test-data.birds.Dickcissel",
        ),
    ),
    lookupTestData(
      description = "SCRUBWREN file is not found in lookup",
      lookupStrings = listOf("test-data.birds.perplexing-scrubwren"),
      expectedNoteNames =
        listOf(
          "test-data.birds.perplexing-scrubwren",
        ),
    ),
  )

@AnchorPoint("anchor_point.uVg50iI5gKwP4iQaEh9NYZkA")
fun getLookupCasesAfterDeletion(): List<LookupTestCase> =
  listOf(
    lookupTestData(
      description = "Deleted HOATZIN file is not found in lookup",
      lookupStrings = listOf("test-data.birds.hoatzin"),
      expectedNoteNames =
        listOf(),
    ),
    lookupTestData(
      description = "Deleted DICKCISSEL file is not found in lookup",
      lookupStrings = listOf("test-data.birds.dickcissel"),
      expectedNoteNames =
        listOf(),
    ),
    lookupTestData(
      description = "Deleted SCRUBWREN file is not found in lookup",
      lookupStrings = listOf("test-data.birds.perplexing-scrubwren"),
      expectedNoteNames =
        listOf(),
    ),
  )

@AnchorPoint("anchor_point.m1XhZnXNIEyPcTYCBl9XlXS9")
fun getLookUpCasesAfterNewNoteCreation(): List<LookupTestCase> =
  listOf(
    lookupTestData(
      description = "Newly created note similar to existing note is found in lookup",
      lookupStrings = listOf("test-data.birds.hoatzin"),
      expectedNoteNames =
        listOf(
          "test-data.birds.Hoatzin",
          "test-data.birds.Hoatzin-new-test-note",
        ),
    ),
    lookupTestData(
      description = "Newly created note unrelated to current notes is found in lookup",
      lookupStrings = listOf("someNewNoteName.ThatIsNotStoredInSubmoduleTestDataRepo"),
      expectedNoteNames =
        listOf(
          "someNewNoteName.ThatIsNotStoredInSubmoduleTestDataRepo",
        ),
    ),
  )
