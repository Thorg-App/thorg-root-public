package com.thorg.core.index.linkIndex.linkRobustness

import com.asgard.core.annotation.LLMAssisted
import com.asgard.core.data.LLMModel
import com.asgard.core.threading.dev_only.BreakpointActivator
import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.index.linkIndex.shouldBeEmpty // For UnresolvedLinksIndex.shouldBeEmpty()
import com.thorg.core.index.linkIndex.shouldBeEmtpy // For IncomingBacklinksIndex.shouldBeEmtpy()
import com.thorg.core.markdown.parse.data.ParsedNoteLink
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import com.thorg.test.integsetup.kernelForTest.getByIdOrThrow
import com.thorg.testsetup.linkIndex.LinkTestNoteFactory
import io.kotest.assertions.withClue
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.collections.shouldBeEmpty // For List/Set.shouldBeEmpty()
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe

// Factory setup outside the class for the config lambda
private val factory = LinkTestNoteFactory.standard(vaultNamesToPrecreate = listOf("vault1"))

@LLMAssisted([LLMModel.Gemini_2_5])
@OptIn(ExperimentalKotest::class)
class SelfReferentialHeadingLinkIntegTest :
  ThorgKernelDescribeSpec(
    {
      describe("Self-Referential Link self referenced heading: A.md contains [[#heading-link]]")
        .config(enabledIf = { isIntegTestEnabled() }) {
          factory.registerEventEmitter(kernel.fileChangesEventEmitter)

          // GIVEN: A.md exists and contains a heading and a link to that heading
          val noteNameA = "A"
          val vaultName = "vault1"
          val headingText = "Heading Link" // This will generate "heading-link" as anchor
          val headingAnchor = "heading-link" // The expected anchor generated from headingText
          val linkToHeading = "[[#$headingAnchor]]"

          val initialNoteMarkdownContent =
            """
            # $headingText
            
            This note links to its own heading: $linkToHeading
            """.trimIndent()

          // 1. Create the note A.md with the content
          val testNoteA_setup =
            factory.newTestNote(
              noteNameA,
              vaultName,
              markdownContent = initialNoteMarkdownContent,
            )
          // Ensure the note is created and initially processed by the kernel
          kernel.awaitZeroOutstandingEventsWithoutDelay()

          // THEN: Retrieve the actual Note object for A from the kernel
          val actualNoteA = kernel.getByIdOrThrow(testNoteA_setup.id)

          it("Link should resolve to A.md (itself) with the correct anchor") {
            withClue("Note A outgoing links: resolved count should be 1") {
              actualNoteA.outgoingLinks().resolved shouldHaveSize 1
            }
            withClue("Note A outgoing links: unresolved count should be 0") {
              actualNoteA.outgoingLinks().unresolved.shouldBeEmpty()
            }
          }

          it("A.md should have an outgoing link to itself with the correct anchor") {
            val outgoingLinkFromA = actualNoteA.outgoingLinks().resolved.single()

            withClue("Note A outgoing link should target Note A itself") {
              outgoingLinkFromA.directTargets.ids() shouldContainExactly setOf(actualNoteA.id)
            }
            withClue("Note A outgoing link's parsedLink should have the correct anchor part '$headingAnchor'") {
              outgoingLinkFromA.parsedLink.anchor!!.value shouldBe headingAnchor
            }
            withClue("Note A outgoing link's parsedLink should have an empty/null note name part for a '[[#anchor]]' style link") {
              val parsedNoteName = outgoingLinkFromA.parsedLink.pointsToAnchorlessLowercase.noteName()
              parsedNoteName.isNullOrEmpty() shouldBe true
            }
            withClue("Note A outgoing link's type should be WIKI") {
              outgoingLinkFromA.parsedLink.type shouldBe ParsedNoteLink.Type.WIKI
            }
          }

          it("A.md should have an incoming backlink from itself with the correct anchor") {
            withClue("Note A incoming backlinks: count should be 1") {
              actualNoteA.incomingBacklinks().links shouldHaveSize 1
            }

            val incomingBacklinkToA = actualNoteA.incomingBacklinks().links.single()
            withClue("Note A incoming backlink should originate from Note A itself") {
              incomingBacklinkToA.originId shouldBe actualNoteA.id
            }
            withClue("Note A incoming backlink's own targets (the link A->A#anchor) should be Note A itself") {
              incomingBacklinkToA.directTargets.ids() shouldContainExactly setOf(actualNoteA.id)
            }
            withClue("Note A incoming backlink's parsedLink should have the correct anchor part '$headingAnchor'") {
              incomingBacklinkToA.parsedLink.anchor!!.value shouldBe headingAnchor
            }
            withClue("Note A incoming backlink's parsedLink should have an empty/null note name part for a '[[#anchor]]' style link") {
              val parsedNoteName = incomingBacklinkToA.parsedLink.pointsToAnchorlessLowercase.noteName()
              parsedNoteName.isNullOrEmpty() shouldBe true
            }
            withClue("Note A incoming backlink's type should be WIKI") {
              incomingBacklinkToA.parsedLink.type shouldBe ParsedNoteLink.Type.WIKI
            }
          }

          it("UnresolvedLinksIndex should be empty after successful resolution") {
            kernel.internalObjects().unresolvedLinksIndex.shouldBeEmpty()
          }

          describe("WHEN the self-referential link is removed from A.md") {
            val contentWithoutLink =
              """
              # $headingText
              
              This note no longer links to its own heading.
              """.trimIndent()

            testNoteA_setup.setMarkdownContentRaw(contentWithoutLink)
            kernel.awaitZeroOutstandingEventsWithoutDelay()

            // Retrieve the note again to ensure we have the latest state
            val updatedActualNoteA = kernel.getByIdOrThrow(testNoteA_setup.id)

            it("THEN A.md should have no outgoing links") {
              withClue("Note A outgoing links: resolved count should be 0") {
                updatedActualNoteA.outgoingLinks().resolved.shouldBeEmpty()
              }
              withClue("Note A outgoing links: unresolved count should be 0") {
                updatedActualNoteA.outgoingLinks().unresolved.shouldBeEmpty()
              }
              withClue("Note A total outgoing links should be 0") {
                updatedActualNoteA.outgoingLinks().sortedLinks.shouldBeEmpty()
              }
            }

            it("THEN A.md should have no incoming backlinks (from itself for that link)") {
              withClue("Note A incoming backlinks: count should be 0") {
                updatedActualNoteA.incomingBacklinks().links.shouldBeEmpty()
              }
            }

            describe("THEN all relevant link indexes should be empty") {
              it("UnresolvedLinksIndex should be empty") {
                kernel.internalObjects().unresolvedLinksIndex.shouldBeEmpty()
              }
              it("OutgoingLinksIndex should be empty ") {
                kernel.internalObjects().outgoingLinksIndex.shouldBeEmtpy()
              }
              it("IncomingBacklinksIndex should be empty") {

                kernel.internalObjects().incomingBacklinksIndex.shouldBeEmtpy()
              }
            }
          }
        }
    },
    config = ThorgKernelDescribeSpecConfig.forIntegTestForWorkspace(factory.workspaceDir),
  )
