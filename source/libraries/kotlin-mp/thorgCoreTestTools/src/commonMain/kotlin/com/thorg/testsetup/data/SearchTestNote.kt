package com.thorg.testsetup.data

import com.asgard.core.extensions.joinLines
import com.asgard.core.extensions.splitLines
import com.asgard.core.file.File
import com.asgard.core.util.verifyWithFailMsg
import com.thorg.core.data.impl.NoteUtil
import com.thorg.core.data.request.SimpleSearchRequestUI
import com.thorg.core.markdown.shallowParse.data.ShallowParsedData

/**
 * Data about the content of the test note.
 *
 * We aim to have this test data pre-parsed.
 * By pre-parsed in this context we mean: Separating markdown from front matter
 * and pre-creating search queries PRIOR to indexing of this data.
 *
 * A simple use case goes as follows:
 * 1. We pre-parse the test note content data which allows us to have 'queryString'
 *    available in memory.
 * 2. We add this file to a folder that the index is watching.
 * 3. We use the `queryString` to issue a search query against the index.
 *
 * In above example by already having the query string ready to go we do not need
 * to spend any extra time per note in our tests (after the index says it's ready),
 * prior to issuing the search query.
 *
 * Being able to query as soon as index says it's ready (without having to wait for extra
 * parsing of test data) is envisioned to make the testing more robust, as we
 * aren't giving index more time while waiting to parse the notes.
 *
 * @param markdownContent The content of the note in markdown format.
 * @param quotedSearch The search query with a string that is "quoted" (exact match).
 * */
data class TestNoteContentData(
  val markdownContent: String,
  val shallowParsedData: ShallowParsedData,
  val quotedSearch: SimpleSearchRequestUI,
) {
  companion object {
    /** How many words from the content of the note are enough to form a search query that
     *  should result in that note appearing as the top search result.  */
    val DEFAULT_HOW_MANY_WORDS_ARE_ENOUGH_TO_FORM_SEARCH_QUERY = 8

    fun create(
      shallowParsedData: ShallowParsedData,
      /** How many words from the content of the note are enough to form a search query that
       *  should result in that note appearing as the top search result.  */
      howManyWordsRequiredForQueryString: Int = TestNoteContentData.Companion.DEFAULT_HOW_MANY_WORDS_ARE_ENOUGH_TO_FORM_SEARCH_QUERY,
    ): TestNoteContentData {
      val markdownContent = shallowParsedData.markdownContentRaw

      val quotedQueryString =
        getQuotedQueryString(
          markdownContent,
          extractQueryStringFromMarkdown(
            markdownContent,
            shallowParsedData,
            howManyWordsRequiredForQueryString,
          ),
        )

      return TestNoteContentData(
        markdownContent,
        shallowParsedData,
        SimpleSearchRequestUI(
          // We aren't testing search optimizations in this assert, we are testing whether we can
          // search. And using exact matching is much more predictable.
          searchString = quotedQueryString,
        ),
      )
    }

    private fun getQuotedQueryString(
      markdownContent: String,
      queryString: String,
    ): String {
      // Quoted query strings mean exact match. Hence, we need to make sure the query string
      // is fully present in the content.
      verifyWithFailMsg(markdownContent.contains(queryString)) {
        "Markdown content does not contain the query string. Query string: $queryString"
      }

      return "\"" + queryString + "\""
    }

    // Go to first non-empty string, and take the first 5 words,
    private fun extractQueryStringFromMarkdown(
      markdownContentRaw: String,
      shallowParsedData: ShallowParsedData,
      howManyWordsRequiredForQueryString: Int,
    ): String {
      val words =
        markdownContentRaw
          .splitLines()
          .filter { it.isNotBlank() }
          .filter { !it.startsWith("#") }
          .map {
            com.thorg.testsetup.data
              .Line(it)
          }
          // We will use the query string to construct the exact query string (quoted query string).
          // Hence, for now we need the query string to present in content as a whole on the
          // same line.
          .filter { it.words.size >= howManyWordsRequiredForQueryString }
          .map { it.line }
          .joinLines()
          .split(" ")

      verifyWithFailMsg(words.isNotEmpty()) {
        "No lines were found that matched our filtering criteria. " +
          "In ${shallowParsedData.fullFilePath}"
      }

      val firstXWords = words.take(howManyWordsRequiredForQueryString)
      val firstXWordsString = firstXWords.joinToString(" ")
      return firstXWordsString
    }
  }
}

private data class Line(
  val line: String,
) {
  val words = line.split(" ")
}

/**
 *  Class represents a file that is used for testing tests related to
 *  note handling (primarily search).
 *
 *  Primary initial use case: load testing the search index.
 * */
data class SearchTestNote(
  /** Note file in its vault destination. */
  val file: File,
  val contentData: TestNoteContentData,
  val noteName: String = NoteUtil.extractNoteNameFromFilePath(file.path),
)

fun SearchTestNote.id(): String = this.contentData.shallowParsedData.fmId

fun SearchTestNote.reverseID(): String =
  this.contentData.shallowParsedData.fmId
    .reversed()
