package com.thorg.core.markdown.impl.flexmark

import com.asgard.core.annotation.AnchorPoint
import com.asgard.testTools.AsgardAssertions
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.thorg.core.markdown.impl.flexmark.data.MarkdownTestDataProvider
import com.thorg.core.markdown.parse.data.WikiLinkStyle
import com.thorg.core.markdown.parse.impl.flexmark.extensions.getWikiNodes
import com.thorg.core.markdown.parse.impl.flexmark.extensions.toParsedLink
import com.thorg.core.markdown.parse.impl.flexmark.factory.FlexmarkFactory
import io.kotest.assertions.withClue

val TEST_DATA = MarkdownTestDataProvider.testData()

/** These tests aim to cover the following spec
 * [Dendron Wikilink Structure Specification - For Thorg](thorg://notes/2cvcymxa0jxggfo8tjqo1db)
 ** */
@AnchorPoint("anchor_point.l6jjewyMdHPGLKrxPMftgEXw")
class MarkdownParsingWithWikiLinkExtractionTest :
  AsgardDescribeSpec({
    describe("WikiLinkExtractionTest -") {

      WikiLinkStyle.entries.forEach { wikiLinkStyle ->
        describe("WikiLinkStyle=[$wikiLinkStyle]") {
          TEST_DATA.forEach {
            val descriptionTestSet = it.key
            val testCases = it.value

            describe("[$descriptionTestSet]") {
              testCases.forEach { singleTestData ->
                val parser = FlexmarkFactory().parserWithWikiLinkExtension(wikiLinkStyle)
                val formatter = FlexmarkFactory().formatterWithWikiLinkExtension(wikiLinkStyle)
                val originalMarkdown = singleTestData.inputMarkdown.getMarkdown(wikiLinkStyle)
                val document = parser.parse(originalMarkdown)

                // Parsing is going from raw markdown to AST.
                it("[Parse][${singleTestData.description}][$wikiLinkStyle]") {
                  singleTestData.assertMatchesExpectedWikiLinks(document.getWikiNodes())
                }

                // Parsing is going from raw markdown to AST.
                it("[Parse][${singleTestData.description}/convert to commonMain Data without throwing][$wikiLinkStyle]") {
                  document.getWikiNodes().forEach { node ->
                    // assert does not throw.
                    node.toParsedLink()
                  }
                }

                // Flexmark formatting [Formatter](thorg://notes/q75h9djxrapklbex18v4h5k)
                // is the process of going from AST back into Markdown.
                it("[Format][${singleTestData.description}][$wikiLinkStyle]") {
                  val renderedMarkdown = formatter.render(document)

                  val expectedMarkdown =
                    if (singleTestData.expectedMarkdown == null) {
                      originalMarkdown
                    } else {
                      singleTestData.expectedMarkdown.getMarkdown(wikiLinkStyle)
                    }

                  // We aren't diving too deep into aligning then number of starting and
                  // trailing lines with input yet, as it's a bit of a rabit hole with
                  // Markdown formatting. And we very well likely could lean into reformatting
                  // the users markdown into more structured markdown, when editing it.
                  withClue("Trimmed-Start/End Rendered markdown should be the same as input before") {
                    AsgardAssertions.assertEqualProvideDiffIfNot(
                      expectedMarkdown.trimStart().trimEnd(),
                      renderedMarkdown.trimStart().trimEnd(),
                    )
                  }
                }
              }
            }
          }
        }
      }
    }
  })
