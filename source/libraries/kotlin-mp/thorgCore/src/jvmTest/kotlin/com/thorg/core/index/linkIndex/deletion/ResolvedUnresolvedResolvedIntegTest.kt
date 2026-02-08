package com.thorg.core.index.linkIndex.deletion

import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.markdown.parse.data.ParsedNoteLink
import com.thorg.core.testsetup.extensions.awaitKernelAndGetActualNote
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import com.thorg.testsetup.extensions.shouldHaveOutgoingLinkTo
import com.thorg.testsetup.linkIndex.LinkTestNoteFactory
import io.kotest.assertions.withClue
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe

private val factory =
  LinkTestNoteFactory.standard(
    vaultNamesToPrecreate = listOf("vault-1", "vault-2"),
  )

/**
 * Tests ability for link to go through stages:
 * - resolved
 * - unresolved
 * - resolved
 *
 * This mainly tests that after the note was resolved and went into unresolved state
 * the link gets registered as unresolved in unresolved notes index.
 * */
@OptIn(ExperimentalKotest::class)
class ResolvedUnresolvedResolvedIntegTest :
  ThorgKernelDescribeSpec(
    {
      val out = outFactory.getOutForClass(ResolvedUnresolvedResolvedIntegTest::class)

      describe("UNRESOLVED -> RESOLVED -> UNRESOLVED -> RESOLVED scenario").config(isIntegTestEnabled()) {
        factory.registerEventEmitter(
          kernel.fileChangesEventEmitter,
        )

        val targetNoteName = "B"
        val noteA =
          factory
            .newTestNote("A")
            .addLinkWithoutModifyingExpectedDataGetTestNoteBack(
              targetNoteName,
              ParsedNoteLink.Type.WIKI,
            ).awaitKernelAndGetActualNote(kernel)

        // testOutManager.dumpAccumulatedLinesToTmpFile().openInIntellij(outFactory)

        it("When we just added an origin note with a link it should have unresolved link") {
          noteA.outgoingLinks().resolved shouldHaveSize 0
          noteA.outgoingLinks().unresolved shouldHaveSize 1
        }

        describe("WHEN we add target noteB") {
          val noteB =
            factory
              .newTestNote(targetNoteName)
              .awaitKernelAndGetActualNote(kernel)

          it("THEN links should resolve") {

            withClue("now we add the target note the origin note should resolve") {
              noteA.outgoingLinks().resolved shouldHaveSize 1
              noteA.outgoingLinks().unresolved shouldHaveSize 0

              noteA.shouldHaveOutgoingLinkTo(noteB)

              noteB.incomingBacklinks().links shouldHaveSize 1
            }
          }

          describe("AND WHEN later on we delete noteB") {
            kernel.workspace().noteMutator.deleteNote(noteB)
            kernel.awaitZeroOutstandingEventsWithoutDelay()

            it("THEN links from A should go into unresolved state") {
              noteA.outgoingLinks().resolved shouldHaveSize 0
              noteA.outgoingLinks().unresolved shouldHaveSize 1
            }

            it("THEN there should NOT be any links left over in backlink index") {
              kernel
                .internalObjects()
                .incomingBacklinksIndex
                .toMap()
                .size shouldBe 0
            }

            describe("NOW we add note B back (a different ID note B)") {
              val noteB2 =
                factory
                  .newTestNote(targetNoteName)
                  .awaitKernelAndGetActualNote(kernel)

              it("THEN links should resolve") {
                withClue("now we add the target note the origin note should resolve") {
                  noteA.outgoingLinks().resolved shouldHaveSize 1
                  noteA.outgoingLinks().unresolved shouldHaveSize 0

                  noteA.shouldHaveOutgoingLinkTo(noteB2)

                  noteB2.incomingBacklinks().links shouldHaveSize 1
                }
              }
            }
          }
        }
      }
    },
    config = ThorgKernelDescribeSpecConfig.forIntegTestForWorkspace(factory.workspaceDir),
  )
