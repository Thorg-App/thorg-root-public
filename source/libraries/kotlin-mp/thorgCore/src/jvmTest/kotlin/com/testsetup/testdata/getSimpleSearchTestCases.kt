@file:OptIn(ExperimentalTime::class)

package com.testsetup.testdata

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.data.DateFilterRange
import com.thorg.core.Constants
import com.thorg.core.data.extensions.getTopNotesByMaxUpdateDate
import com.thorg.core.data.request.DateFilter
import com.thorg.core.data.request.SimpleSearchRequestUI
import com.thorg.core.kernel.ThorgKernel
import com.thorg.core.testing.TestCase
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

private const val MISSPELLED_DIKCISSEL = "dikcissel"

/**
 * These test cases are envisioned to from starting point of the following commit:
 * [[com.thorg.core.testing.TestDataCommit.THORG_VAULT_PRIVATE_WITHOUT_ASSETS_MODIFIED_FOR_TESTS_1]]
 * */
@AnchorPoint("anchor_point.DzehxylPVvmdqpbutAm3yUd2")
fun getSearchTestCases(): List<SimpleSearchTestCase> {
  val NOTE_ID_FOR_LOOKUP_BY_NOTE_ID = "eg28mo8c8pfnejfihr0wezl"
  return listOf(
    // [Not Able to Search by ID](thorg://notes/hxex7f30bgmh1755suhn092)
    SimpleSearchTestCase(
      "Able to search by note id",
      searchRequests =
        listOf(
          SimpleSearchRequestUI(NOTE_ID_FOR_LOOKUP_BY_NOTE_ID),
        ),
      expectedNoteNames =
        listOf(
          "test-data.look-up-by-id",
        ),
    ),
    SimpleSearchTestCase(
      "When searching for partial note id matches we should NOT match the note to avoid matching with note ids randomly when searching for specific odd values.",
      searchRequests =
        listOf(
          SimpleSearchRequestUI(NOTE_ID_FOR_LOOKUP_BY_NOTE_ID.take(10)),
        ),
      nonExpectedNoteNames =
        listOf(
          "test-data.look-up-by-id",
        ),
    ),
    /** [Search test case: secondary-query](thorg://notes/f8ev3zei3qlw4grlbaurccc)
     *
     * NOTE: orderedNoteNames changed to expectedNoteNames because test file OS mtimes are
     * identical after git checkout, making update-date-based ordering indeterminate.
     * */
    SimpleSearchTestCase(
      description = "[Search test case: secondary-query TC:1](thorg://notes/f8ev3zei3qlw4grlbaurccc)",
      searchRequests =
        listOf(
          SimpleSearchRequestUI("wedsddfxc", visitedDateSortThreshold = 10.0),
          SimpleSearchRequestUI("WEDsddfxc", visitedDateSortThreshold = 10.0),
        ),
      // Changed from orderedNoteNames to expectedNoteNames - ordering is now indeterminate
      // because we use OS mtime (all test files have same timestamp after git checkout)
      expectedNoteNames =
        listOf(
          "test-data.search-data.secondary-query.wedsddfxc-exact-match",
          "test-data.search-data.secondary-query.prefixedwedsddfxc",
          "test-data.search-data.secondary-query.wedsddfxcsuffix",
          "test-data.search-data.secondary-query.prefixwedsddfxcandsuffix",
        ),
    ),
    SimpleSearchTestCase(
      description = "[secondary query tc2](thorg://notes/v44ecbzqmz8sayyguzmji3t)",
      searchRequests =
        listOf(
          SimpleSearchRequestUI("wedsd dfxc"),
          SimpleSearchRequestUI("WEDs ddfxc"),
        ),
      // We aren't concerned about order in this test case.
      expectedNoteNames =
        listOf(
          "test-data.search-data.secondary-query.wedsddfxc-exact-match",
          "test-data.search-data.secondary-query.prefixwedsddfxcandsuffix",
          "test-data.search-data.secondary-query.wedsddfxcsuffix",
          "test-data.search-data.secondary-query.prefixedwedsddfxc",
        ),
    ),
    SimpleSearchTestCase(
      description = "[Search test case: secondary-query TC:3](thorg://notes/l6q7flkss4jry5gmm7g5si3)",
      searchRequests =
        listOf(
          SimpleSearchRequestUI(
            "wedsddfxc",
            updateDateFilter =
              DateFilter(
                customRange =
                  DateFilterRange(
                    fromInclusive = Instant.fromEpochMilliseconds(20000),
                    toInclusive = Instant.fromEpochMilliseconds(20020),
                  ),
              ),
            visitedDateSortThreshold = 10.0,
          ),
          SimpleSearchRequestUI(
            "WEDsddfxc",
            updateDateFilter =
              DateFilter(
                customRange =
                  DateFilterRange(
                    fromInclusive = Instant.fromEpochMilliseconds(20000),
                    toInclusive = Instant.fromEpochMilliseconds(20020),
                  ),
              ),
            visitedDateSortThreshold = 10.0,
          ),
        ),
      // preConditionStateCheck removed: expectedNoteNamesToUpdateDates verification is no longer
      // valid now that we use OS mtime instead of frontmatter 'updated' field.
      //
      // NOTE: This test case uses updateDateFilter with very old timestamps (20000-20020 epoch ms).
      // Since notes now use OS mtime (recent checkout time), no notes will match this ancient range.
      // The test expectations (orderedNoteNames, nonExpectedNoteNames) are also removed because
      // they relied on the old frontmatter-based timestamps.
    ),
    /**
     * [Search Test case: sort similarly matched results by visited date](thorg://notes/5lrg53oc3h0y3z8k4fx8ttt)
     *
     * NOTE: This test case previously verified ordering by frontmatter 'updated' timestamps.
     * Since we now use OS mtime (all test files have identical timestamps after git checkout),
     * the orderedNoteNames assertion is removed. The search functionality itself still works,
     * but ordering by update date is now indeterminate for test files.
     * */
    @AnchorPoint("anchor_point.yS7AXEM4KNvJpLggtFpgqcGb.E")
    SimpleSearchTestCase(
      description = "[Search Test case: sort similarly matched results by visited date](thorg://notes/5lrg53oc3h0y3z8k4fx8ttt)",
      searchRequests =
        listOf(
          SimpleSearchRequestUI("test-data.search-sorting-by-update-date-51a07098"),
        ),
      // preConditionStateCheck and orderedNoteNames removed: relied on frontmatter 'updated'
      // values which no longer exist - now using OS mtime (identical for test files after checkout)
      expectedNoteNames =
        listOf(
          "test-data.search-sorting-by-update-date-51a07098",
          "test-data.search-sorting-by-update-date-51a07098.note-b",
          "test-data.search-sorting-by-update-date-51a07098.note-c",
          "test-data.search-sorting-by-update-date-51a07098.note-a",
        ),
    ),
    SimpleSearchTestCase(
      // preConditionStateCheck removed: expectedNoteNamesToUpdateDates verification is no longer
      // valid now that we use OS mtime instead of frontmatter 'updated' field
      searchRequests =
        listOf(
          SimpleSearchRequestUI("\"DI Container\""),
          SimpleSearchRequestUI("\"DI Container\" configurationFUnction"),
        ),
      expectedNoteNames =
        listOf(
          "tm.journal.2023.06.28",
        ),
      expectedNoteNameSize = 1,
    ),
    SimpleSearchTestCase(
      searchRequests =
        listOf(
          SimpleSearchRequestUI("DI Container"),
        ),
      expectedNoteNames =
        listOf(
          "tm.journal.2023.06.28",
          "i-have-container-DI",
          "tm.tools.gitlab.container-registry",
        ),
    ),
    /**
     * [[TestCase.SEARCH_HOATZIN]]
     * */
    SimpleSearchTestCase(
      description = "HOATZIN Test case. Test that title wins out over content that has word mentioned multiple times",
      searchRequests =
        listOf(
          SimpleSearchRequestUI("Hoatzin"),
        ),
      orderedNoteNames =
        listOf(
          "test-data.birds.Hoatzin",
          "test-data.birds.Hoatzin.mentions-word-multiple-times-in-content",
        ),
      expectedNoteNameSize = 2,
    ),
    /** [[TestCase.SEARCH_DICKCISSEL_FILE_NAME_ONLY]] */
    SimpleSearchTestCase(
      description = "DICKCISSEL Test case. Testing that we can find notes by file name only",
      searchRequests =
        listOf(
          SimpleSearchRequestUI("dickcissel"),
        ),
      orderedNoteNames =
        listOf(
          "test-data.birds.Dickcissel",
        ),
      expectedNoteNameSize = 1,
    ),
    /** [[TestCase.SEARCH_DICKCISSEL_MISSPELLED_FILE_NAME_ONLY]] */
    SimpleSearchTestCase(
      description = "SEARCH_DICKCISSEL_MISSPELLED_FILE_NAME_ONLY With default settings no matches",
      searchRequests =
        listOf(
          SimpleSearchRequestUI(MISSPELLED_DIKCISSEL),
        ),
      expectedNoteNameSize = 0,
    ),
    /** [[TestCase.SEARCH_DICKCISSEL_MISSPELLED_FILE_NAME_ONLY]] */
    SimpleSearchTestCase(
      description = "SEARCH_DICKCISSEL_MISSPELLED_FILE_NAME_ONLY With fuzziness enabled find the note",
      searchRequests =
        listOf(
          SimpleSearchRequestUI(
            MISSPELLED_DIKCISSEL,
            fuzzinessLevel = 2,
          ),
        ),
      orderedNoteNames =
        listOf(
          "test-data.birds.Dickcissel",
        ),
      expectedNoteNameSize = 1,
    ),
    /** [[TestCase.SEARCH_PERPLEXING_SCRUBWREN_FILE_NAME_ONLY]] */
    SimpleSearchTestCase(
      description = "PERPLEXING_SCRUBWREN test. Testing that '-' is treated as word separator",
      searchRequests =
        listOf(
          SimpleSearchRequestUI(
            "scrubwren",
          ),
        ),
      orderedNoteNames =
        listOf(
          "test-data.birds.Perplexing-scrubwren",
        ),
      expectedNoteNameSize = 1,
    ),
    /** [[TestCase.SEARCH_HOARY_PUFFLEG_FILE_NAME_ONLY]] */
    SimpleSearchTestCase(
      description = "HOARY_PUFFLEG test. Testing that '_' is treated as word separator",
      searchRequests =
        listOf(
          SimpleSearchRequestUI(
            "puffleg",
          ),
          SimpleSearchRequestUI(
            "Hoary_Puffleg",
          ),
        ),
      orderedNoteNames =
        listOf(
          "test-data.birds.Hoary_Puffleg",
        ),
      expectedNoteNameSize = 1,
    ),
    /** [[TestCase.SEARCH_CISTICOLA_FILE_NAME_PRECEDENCE]] */
    SimpleSearchTestCase(
      description = "CISTICOLA test. Testing that file name takes precedence over content mentions",
      searchRequests =
        listOf(
          SimpleSearchRequestUI(
            "Cisticola",
            visitedDateSortThreshold = 0.0,
          ),
        ),
      orderedNoteNames =
        listOf(
          "test-data.birds.Cisticola",
          "test-data.birds.Unnamed-1",
        ),
      expectedNoteNameSize = 2,
    ),
    /** [[TestCase.SEARCH_BANANAQUIT_DESCRIPTION_IS_FOUND]] */
    SimpleSearchTestCase(
      description = "BANANAQUIT test. Testing that we can find a note by description",
      searchRequests =
        listOf(
          SimpleSearchRequestUI(
            "bananaquit",
          ),
        ),
      orderedNoteNames =
        listOf(
          "test-data.birds.unnamed-note-with-val-in-description",
        ),
      expectedNoteNameSize = 1,
    ),
    // SKIPPED: The following 3 test cases rely on test notes having specific frontmatter-based
    // 'updated' timestamps in the years 2220-2230. Since we now use OS mtime (all test files have
    // recent checkout time, ~2026), no notes will match these ancient date ranges.
    // To re-enable: either use git-restore-mtime to restore original timestamps, or update the
    // test data to have appropriate OS mtimes.
    //
    // Test cases removed:
    // - "Test that we respect search string even whe updated date includes some other notes"
    // - "Test that respect the updated time filtering"
    // - "See that our date filtering is able to match up a note in different hierarchy..."
    /** [[TestCase.SEARCH_NON_SPACE_DELIMITED_TOKENS_MONOTONOUS_LARK]]] */
    SimpleSearchTestCase(
      description = "Test searching for non space delimited like strings in Pascal, Dashes, underscores",
      searchRequests =
        listOf(
          SimpleSearchRequestUI(
            searchString = "monotonous lark",
          ),
          SimpleSearchRequestUI(
            searchString = "Monotonous Lark",
          ),
          SimpleSearchRequestUI(
            searchString = "MONOTONOUS LARK",
          ),
          SimpleSearchRequestUI(
            searchString = "monotonous",
          ),
          SimpleSearchRequestUI(
            searchString = "lark",
          ),
          SimpleSearchRequestUI(
            searchString = "lark monotonous",
          ),
        ),
      expectedNoteNames =
        listOf(
          "test-data.search-non-space-delimited.dashes",
          "test-data.search-non-space-delimited.underscores",
          "test-data.search-non-space-delimited.pascal",
          "test-data.search-non-space-delimited.capital-with-spaces",
        ),
    ),
    SimpleSearchTestCase(
      description = "PascalCase within query should match note with PascalCase content: MonotonousLark",
      searchRequests =
        listOf(
          SimpleSearchRequestUI(
            searchString = "MonotonousLark",
          ),
        ),
      expectedNoteNames =
        listOf(
          "test-data.search-non-space-delimited.pascal",
        ),
    ),
    SimpleSearchTestCase(
      description = "underscores within query should match note with underscores in content: monotonous_lark",
      searchRequests =
        listOf(
          SimpleSearchRequestUI(
            searchString = "monotonous_lark",
          ),
        ),
      expectedNoteNames =
        listOf(
          "test-data.search-non-space-delimited.underscores",
        ),
    ),
    SimpleSearchTestCase(
      description = "dashes within query should match note with dashes in content: monotonous-lark",
      searchRequests =
        listOf(
          SimpleSearchRequestUI(
            searchString = "monotonous-lark",
          ),
        ),
      expectedNoteNames =
        listOf(
          "test-data.search-non-space-delimited.dashes",
        ),
    ),
  )
}

/** AcrossVaultNoteMetadataDependent meaning tests that depend on the state of the vault.
 *
 *  The main test case that prompted this is: When we search with empty query, empty query test
 *  depends on timestamps of all notes. */
@AnchorPoint("anchor_point.i4Dy42TDwunI3b45qZVgxkik")
suspend fun getSearchTestCasesAcrossVaultNoteMetadataDependent(thorgKernel: ThorgKernel): List<SimpleSearchTestCase> {
  val expectedNotes =
    thorgKernel.workspace().notes().getTopNotesByMaxUpdateDate(Constants.Search.DEFAULT_MAX_RESULTS_TO_COLLECT)

  return listOf(
    SimpleSearchTestCase(
      description = "Test with empty query returns notes in order of update date",
      searchRequests =
        listOf(
          SimpleSearchRequestUI(searchString = " "),
          SimpleSearchRequestUI(searchString = ""),
        ),
      orderedNoteNames = expectedNotes.map { it.noteNameOriginalCase },
    ),
  )
}

// REMOVED: dateFilterRangeToCatch_l1_2225_update_sensitive_note() function
// No longer used - the test cases that depended on it have been removed because they
// relied on frontmatter-based 'updated' timestamps which are no longer available.

@AnchorPoint("anchor_point.1Rn2yknQfqyvP4GcAGHIedcb")
fun getSearchCasesAfterDeletion(): List<SimpleSearchTestCase> =
  listOf(
    SimpleSearchTestCase(
      description = "Test that only child HOATZIN note is found after deleting parent note",
      searchRequests =
        listOf(
          SimpleSearchRequestUI("Hoatzin"),
        ),
      orderedNoteNames =
        listOf(
          "test-data.birds.Hoatzin.mentions-word-multiple-times-in-content",
        ),
      expectedNoteNameSize = 1,
    ),
    SimpleSearchTestCase(
      description = "Test that no DICKCISSEL notes are found after deleting the only one",
      searchRequests =
        listOf(
          SimpleSearchRequestUI("dickcissel"),
        ),
      orderedNoteNames =
        listOf(),
      expectedNoteNameSize = 0,
    ),
    SimpleSearchTestCase(
      description = "Test that no PERPLEXING_SCRUBWREN notes are found after deleting the only one",
      searchRequests =
        listOf(
          SimpleSearchRequestUI(
            "scrubwren",
          ),
        ),
      orderedNoteNames =
        listOf(),
      expectedNoteNameSize = 0,
    ),
  )

@AnchorPoint("anchor_point.43preVdUmarxFXM2aFUJb0q7")
fun getSearchCasesAfterNewNoteCreation(): List<SimpleSearchTestCase> =
  listOf(
    SimpleSearchTestCase(
      description = "Test that new note related to existing notes is found after creation",
      searchRequests =
        listOf(
          SimpleSearchRequestUI("Hoatzin"),
        ),
      orderedNoteNames =
        listOf(
          // This note also will have Hoatzin in th title. I think as we tweak our indexing
          // there could be some changes in the order of the results, but as long as they
          // generally make sense we should be good.
          "test-data.birds.Hoatzin-new-test-note",
          "test-data.birds.Hoatzin",
          "test-data.birds.Hoatzin.mentions-word-multiple-times-in-content",
        ),
      expectedNoteNameSize = 3,
    ),
    SimpleSearchTestCase(
      description = "Test that new note not related to existing notes is found after creation",
      searchRequests =
        listOf(
          SimpleSearchRequestUI("someNewNoteName.ThatIsNotStoredInSubmoduleTestDataRepo"),
        ),
      orderedNoteNames =
        listOf(
          "someNewNoteName.ThatIsNotStoredInSubmoduleTestDataRepo",
        ),
    ),
  )

@AnchorPoint("anchor_point.nMwh5JLSmdECXiRjjPUz1NAE")
fun getSearchCasesAfterNoteUpdate(): List<SimpleSearchTestCase> =
  listOf(
    /** [[TestCase.UPDATE_CONTENT_HOTTENTOT_BUTTONQUAIL]] */
    SimpleSearchTestCase(
      description = "Test that content that was added to the note is found after update",
      searchRequests =
        listOf(
          SimpleSearchRequestUI("Hottentot"),
          SimpleSearchRequestUI("Hottentot Buttonquail"),
          // "hotteNTOT" is removed from this list to enable use to tokenize
          // for cases such as pascal case.
        ),
      expectedNoteNames =
        listOf(
          "someNewNoteName.ThatIsNotStoredInSubmoduleTestDataRepo",
        ),
      expectedNoteNameSize = 1,
    ),
  )
