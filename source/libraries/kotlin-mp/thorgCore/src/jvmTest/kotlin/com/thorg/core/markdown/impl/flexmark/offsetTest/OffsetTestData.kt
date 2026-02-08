package com.thorg.core.markdown.impl.flexmark.offsetTest

import io.kotest.assertions.withClue
import io.kotest.matchers.string.shouldHaveLength

// Data class defining the structure for each test case related to offsets
data class OffsetTestData(
  val description: String,
  val markdown: String,
  val expectedOffsets: List<ExpectedOffset>,
)

// Data class defining the expected offset and full text for a parsed link/tag
data class ExpectedOffset(
  val fullMatchText: String, // The exact text of the markdown element, e.g., "[[link]]" or "#tag"
  val startOffset: Int, // 0-based inclusive start offset
  val endOffset: Int, // 0-based exclusive end offset
)

private const val s = "Multiple links and tags"

/**
 * Provides test data specifically for verifying the start and end offsets of
 * parsed markdown links (wikilinks, embeds) and tags.
 * Focuses on Dendron-style wiki links: [[alias|link]].
 */
object MarkdownOffsetTestDataProvider {
  fun offsetTestData(): List<OffsetTestData> {
    val data = privateDataGen()

    sanityCheck(data)

    return data
  }

  private fun sanityCheck(dataList: List<OffsetTestData>) {
    dataList.forEach {
      it.expectedOffsets.forEach { offset ->
        withClue("Error in data=$it") {
          offset.fullMatchText shouldHaveLength (offset.endOffset - offset.startOffset)
        }
      }
    }
  }

  private fun privateDataGen() =
    listOf(
      OffsetTestData(
        description = "Simple wiki link",
        markdown = "This is a [[simple-link]].",
        expectedOffsets =
          listOf(
            ExpectedOffset("[[simple-link]]", 10, 25),
          ),
      ),
      OffsetTestData(
        description = "Simple wiki link on new line",
        markdown = "This is a \n[[simple-link]].",
        expectedOffsets =
          listOf(
            ExpectedOffset("[[simple-link]]", 11, 26),
          ),
      ),
      OffsetTestData(
        description = "Wiki link with alias (Dendron style: alias|link)",
        markdown = "A [[cool alias|actual-link]].",
        expectedOffsets =
          listOf(
            ExpectedOffset("[[cool alias|actual-link]]", 2, 28),
          ),
      ),
      OffsetTestData(
        description = "Embed link",
        markdown = "Embed: ![[embedded-resource]].",
        expectedOffsets =
          listOf(
            ExpectedOffset("![[embedded-resource]]", 7, 29),
          ),
      ),
      OffsetTestData(
        description = "Embed link with alias (Dendron style: alias|link)",
        markdown = "Embed with alias: ![[alt text|resource-name]].",
        expectedOffsets =
          listOf(
            ExpectedOffset("![[alt text|resource-name]]", 18, 45),
          ),
      ),
      OffsetTestData(
        description = "Simple tag within text (space after tag)",
        markdown = "This has a #tag and some text.",
        expectedOffsets =
          listOf(
            ExpectedOffset("#tag", 11, 15),
          ),
      ),
      OffsetTestData(
        description = "Tag with comma at the end",
        markdown = "This has a #tag, some words.",
        expectedOffsets =
          listOf(
            ExpectedOffset("#tag", 11, 15),
          ),
      ),
      OffsetTestData(
        description = "Tag with dot at the end",
        markdown = "This has a #tag. Some sentence.",
        expectedOffsets =
          listOf(
            ExpectedOffset("#tag", 11, 15),
          ),
      ),
      OffsetTestData(
        description = "Tag with forward slash at the end",
        markdown = "Another #tag/some/path here.",
        expectedOffsets =
          listOf(
            ExpectedOffset("#tag", 8, 12),
          ),
      ),
      OffsetTestData(
        description = "Multiple links and tags",
        markdown = "[[link1]] and #tag1 then ![[embed2]].",
        expectedOffsets =
          listOf(
            ExpectedOffset("[[link1]]", 0, 9),
            ExpectedOffset("#tag1", 14, 19),
            ExpectedOffset("![[embed2]]", 25, 36),
          ),
      ),
      OffsetTestData(
        description = "Link with special characters in alias or link (Dendron: alias|link)",
        markdown = "Test: [[alias with spaces|link-with-hyphens]]. More text.",
        expectedOffsets =
          listOf(
            ExpectedOffset("[[alias with spaces|link-with-hyphens]]", 6, 45),
          ),
      ),
      OffsetTestData(
        description = "Tag at the very beginning",
        markdown = "#startTag then text",
        expectedOffsets =
          listOf(
            ExpectedOffset("#startTag", 0, 9),
          ),
      ),
      OffsetTestData(
        description = "WikiLink at the very beginning",
        markdown = "[[veryStartLink]] then text",
        expectedOffsets =
          listOf(
            ExpectedOffset("[[veryStartLink]]", 0, 17),
          ),
      ),
      OffsetTestData(
        description = "Embed at the very beginning",
        markdown = "![[veryStartEmbed]] then text",
        expectedOffsets =
          listOf(
            ExpectedOffset("![[veryStartEmbed]]", 0, 19),
          ),
      ),
      OffsetTestData(
        description = "No links",
        markdown = "Just plain text here.",
        expectedOffsets = emptyList(),
      ),
      OffsetTestData(
        description = "Adjacent links, tags, embeds",
        markdown = "[[link1]]:[[link2]] #tag1 ![[embed1]]",
        expectedOffsets =
          listOf(
            ExpectedOffset("[[link1]]", 0, 9),
            ExpectedOffset("[[link2]]", 10, 19),
            ExpectedOffset("#tag1", 20, 25),
            ExpectedOffset("![[embed1]]", 26, 37),
          ),
      ),
      OffsetTestData(
        description = "Links and tags mixed with CJK characters",
        markdown = "文本 [[链接1]] 和 #标签1 然后 ![[嵌入2]]。",
        expectedOffsets =
          listOf(
            ExpectedOffset("[[链接1]]", 3, 10),
            ExpectedOffset("#标签1", 13, 17),
            ExpectedOffset("![[嵌入2]]", 21, 29),
          ),
      ),
      OffsetTestData(
        description = "Tag at end of string",
        markdown = "Ends with #endtag",
        expectedOffsets =
          listOf(
            ExpectedOffset("#endtag", 10, 17),
          ),
      ),
      OffsetTestData(
        description = "Link with alias",
        markdown = "Obsidian: [[alias|link]].",
        expectedOffsets =
          listOf(
            ExpectedOffset("[[alias|link]]", 10, 24),
          ),
      ),
    )
}
