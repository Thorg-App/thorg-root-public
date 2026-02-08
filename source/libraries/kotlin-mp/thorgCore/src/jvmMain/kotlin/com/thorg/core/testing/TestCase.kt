package com.thorg.core.testing

private val STANDARD_INTEG_TEST_COMMIT = TestDataCommit.THORG_VAULT_PRIVATE_WITHOUT_ASSETS_MODIFIED_FOR_TESTS_1

/**
 * This enum within namespace `testing` is within commonMain on purpose:
 * To allow linking from code to test cases that are most relevant to that code.
 * To make it easier to find relevant test cases.
 *
 * Note for search test cases I think it would be good to sett up test cases around
 * words that are unlikely to be used in someone else's test cases. To lower the amount of test
 * modifications we will need as we tweak search and default settings of search.
 *
 * Additionally, we should aim to limit the re-use of the words we use between test cases
 * such that it would make it easier to find the test data and the particular test
 * cases that related to it based off of the rare words.
 *
 * @param testDataCommit Optional: commit that is meant to house the data for this test. */
enum class TestCase(
  val testDataCommit: TestDataCommit? = null,
) {
  /**
   * Test case for making sure TITLE boost gives more precedence than CONTENT boost.
   *
   * Expected test setup
   *
   * Search word: Hoatzin
   *
   * Note for this setup:
   * - test-data.birds.Hoatzin
   *    - mentions word in title
   *    - does not mention in content.
   *    - word is mentioned in file name.
   * - test-data.birds.Hoatzin.mentions-word-multiple-times-in-content
   *    - mentions the word in content many times.
   *    - does not mention in title
   *    - word is mentioned in file name.
   *
   * Hoatzin is an interesting looking bird: https://en.wikipedia.org/wiki/Hoatzin
   * */
  SEARCH_HOATZIN(STANDARD_INTEG_TEST_COMMIT),

  /**
   * This test case is to make sure we can find strings that use other separators than spaces.
   *
   * Cases such as:
   * - note: test-data.search-non-space-delimited.dashes
   *   content: dashes-case-monotonous-lark-we-mostly-care-about-previous-word
   * - note: test-data.search-non-space-delimited.underscores
   *   content: underscores_case_monotonous_lark_we_mostly_care_about_previous_word
   * - note: test-data.search-non-space-delimited.pascal
   *   content: PascalCaseMonotonousLarkWeMostlyCareAboutPreviousWord
   * - note: test-data.search-non-space-delimited.capital-with-spaces-with-spaces
   *   content: Here we test that capital case MONOTONOUS can-still-work LARK and does
   *            not get weirdly tokenized out.
   * */
  SEARCH_NON_SPACE_DELIMITED_TOKENS_MONOTONOUS_LARK(STANDARD_INTEG_TEST_COMMIT),

  /**
   * Test case for making sure we can search by file name.
   *
   * Note:
   *  test-data.birds.Dickcissel
   *
   * Search Word: Dickcissel
   *
   * There should be no mention of this word in this note besides the file name.
   * */
  SEARCH_DICKCISSEL_FILE_NAME_ONLY(STANDARD_INTEG_TEST_COMMIT),

  /** Test case for seeing how we react to misspells on searches,
   * with and without fuzzy match setting enable.d */
  SEARCH_DICKCISSEL_MISSPELLED_FILE_NAME_ONLY(STANDARD_INTEG_TEST_COMMIT),

  /**
   * Test case for making sure '-' are treated as word separators within file names.
   *
   * Note:
   *  test-data.birds.Perplexing-scrubwren
   *
   * Search Word: scrubwren
   **/
  SEARCH_PERPLEXING_SCRUBWREN_FILE_NAME_ONLY(STANDARD_INTEG_TEST_COMMIT),

  /**
   * This test is to represent a note being updated and that updated data is
   * correctly indexed by our different indexes.
   *
   * Hottentot Buttonquail
   * */
  UPDATE_CONTENT_HOTTENTOT_BUTTONQUAIL(STANDARD_INTEG_TEST_COMMIT),

  /**
   * Test case for making sure '_' are treated as word separators in file names.
   * As well as using this case for making sure we search by combined term like Hoary_Puffleg.
   *
   * Note:
   *  test-data.birds.Hoary_Puffleg
   *      Should have no mention of search words in content, title or description.
   *
   * Search words:
   * 1) Hoary
   * 2) Hoary_Puffleg
   * */
  SEARCH_HOARY_PUFFLEG_FILE_NAME_ONLY(STANDARD_INTEG_TEST_COMMIT),

  /**
   * Test case for making sure file name takes precedence in search over content mentions.
   *
   * Note:
   * - test-data.birds.Cisticola
   * - test-data.birds.Unnamed-1
   *
   * Search word: Cisticola
   *
   * test-data.birds.Unnamed-1 note will not contain the word "Cisticola" in the filename nor title.
   * But will have it mentioned multiple times in the content. While test-data.birds.Cisticola will
   * only mention the search word in the file name.
   *
   *  */
  SEARCH_CISTICOLA_FILE_NAME_PRECEDENCE(STANDARD_INTEG_TEST_COMMIT),

  /** Test case for making sure we can find a value in description.
   *
   * Note:
   * - test-data.birds.unnamed-note-with-val-in-description
   *
   * Search Word: bananaquit */
  SEARCH_BANANAQUIT_DESCRIPTION_IS_FOUND(STANDARD_INTEG_TEST_COMMIT),

  /**
   * Test case for making sure we can look up notes using file names and filter using hierarchy.
   *
   * Meant to work on data under `test-data.hierarchy.l1-one`:
   *
   * - test-data.hierarchy.l1-one.l2-a.l3-z.md
   * - test-data.hierarchy.l1-one.l2-a.md
   * - test-data.hierarchy.l1-one.l2-b.l3-z.md
   * - test-data.hierarchy.l1-one.l2-b.md
   * - test-data.hierarchy.l1-one.md
   *
   * Some other notes to point out related to this test case:
   * - l1-one.i-exist-for-caret-match
   * - test-data.some-note.l3-z
   * */
  LOOKUP_HIERARCHY_ONE(STANDARD_INTEG_TEST_COMMIT),

  /**
   * These test cases are for testing looked up notes that are time sensitive.
   *
   * If you touch these notes while browsing Dendron make sure their update times align.
   *
   * The naming reflects the years when the update time should be set for the note.
   *
   * - test-data.hierarchy.update-sensitive.l1-2224
   * - test-data.hierarchy.update-sensitive.l1-2225
   * - test-data.hierarchy.update-sensitive.l1-2226
   * - test-data.hierarchy.update-sensitive.l1-2227
   *
   * Reference timestamps used:
   *
   * mac> tmp.generate_timestamps_in_millis_since_epoch.py
   * 2224-06-06T00:00:00Z -> 8028979200000
   * 2225-06-06T00:00:00Z -> 8060515200000
   * 2226-06-06T00:00:00Z -> 8092051200000
   * 2227-06-06T00:00:00Z -> 8123587200000
   * */
  LOOKUP_HIERARCHY_UPDATE_STAMP_SENSITIVE(
    STANDARD_INTEG_TEST_COMMIT,
  ),
}
