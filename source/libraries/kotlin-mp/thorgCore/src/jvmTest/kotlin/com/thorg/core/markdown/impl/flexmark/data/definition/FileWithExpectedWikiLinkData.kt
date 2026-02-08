package com.thorg.core.markdown.impl.flexmark.data.definition

import com.thorg.core.markdown.parse.impl.flexmark.wikilink.data.WikiNode
import io.kotest.assertions.withClue
import io.kotest.matchers.shouldBe

data class FileWithExpectedWikiLinkData(
  val description: String,
  val inputMarkdown: Markdown,
  /** if this is not specified then the input markdown is expected as is. */
  val expectedMarkdown: Markdown? = null,
  val expectedLinks: List<ExpectedWikiLinkData>,
) {
  fun assertMatchesExpectedWikiLinks(actual: List<WikiNode>) {
    withClue("expected wiki-link count to match. When processing content\n$inputMarkdown") {
      actual.size shouldBe expectedLinks.size
    }

    expectedLinks.forEachIndexed { index, expected ->
      withClue("expected wiki-link at index $index to match. When processing content\n$inputMarkdown") {
        expected.assertMatches(actual[index])
      }
    }
  }
}
