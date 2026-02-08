package com.thorg.core.markdown.impl.flexmark.offsetTest

import com.asgard.core.annotation.AnchorPoint
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.thorg.core.markdown.parse.data.WikiLinkStyle
import com.thorg.core.markdown.parse.impl.flexmark.extensions.getWikiNodes
import com.thorg.core.markdown.parse.impl.flexmark.factory.FlexmarkFactory
import io.kotest.assertions.withClue
import io.kotest.matchers.shouldBe

/**
 * These tests focus on verifying the correct start and end offsets of parsed
 * markdown elements like wiki links, embeds, and tags.
 * It specifically uses Dendron-style wiki links ([[alias|link]]) for parsing.
 */
@AnchorPoint("anchor_point.markdown_offset_test_K8sPq2X") // Example new anchor point
class MarkdownParsingOffsetTest :
  AsgardDescribeSpec({

    describe("MarkdownLinkOffsetExtractionTest - Focusing on Dendron Style Offsets") {

      // Using Dendron style: [[alias|link]] (where LINK_FIRST_SYNTAX is false)
      val wikiLinkStyle = WikiLinkStyle.ALIAS_FIRST_DENDRON
      val parser = FlexmarkFactory().parserWithWikiLinkExtension(wikiLinkStyle)

      val offsetTestCases = MarkdownOffsetTestDataProvider.offsetTestData()

      offsetTestCases.forEach { testData ->
        it("should correctly identify offsets for: ${testData.description} - markdown: \"${testData.markdown}\"") {
          val document = parser.parse(testData.markdown)
          // getWikiNodes() returns List<WikiNode>, where WikiNode is the base for WikiLink, WikiEmbed, WikiTag
          val wikiNodes = document.getWikiNodes()

          withClue(
            """
            Mismatch in the number of detected links/tags.
            Markdown:
            "${testData.markdown}"
            Expected ${testData.expectedOffsets.size} elements, but found ${wikiNodes.size}.
            Expected: ${testData.expectedOffsets.map { it.fullMatchText }}
            Found: ${wikiNodes.map { it.chars.toString() }}
            """.trimIndent(),
          ) {
            wikiNodes.size shouldBe testData.expectedOffsets.size
          }

          wikiNodes.zip(testData.expectedOffsets).forEachIndexed { index, (node, expected) ->
            val nodeChars = node.chars // This is a BasedSequence representing the full node text

            withClue(
              """
              Error in offset or text for element #${index + 1}.
              Markdown:
              "${testData.markdown}"
              Element under test: "$nodeChars"
              Expected full text: "${expected.fullMatchText}"
                (expected-start: ${expected.startOffset}, expected-end: ${expected.endOffset})
              Actual full text  : "$nodeChars"
                (actual-start: ${nodeChars.startOffset}, actual-end: ${nodeChars.endOffset})
              """.trimIndent(),
            ) {
              nodeChars.toString() shouldBe expected.fullMatchText
              nodeChars.startOffset shouldBe expected.startOffset
              nodeChars.endOffset shouldBe expected.endOffset
            }
          }
        }
      }
    }
  })
