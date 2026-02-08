package com.thorg.core.index.linkIndex.modification.rename

import com.asgard.core.extensions.joinLines
import com.asgard.core.extensions.splitLines
import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.index.linkIndex.shouldBeEmpty
import com.thorg.core.markdown.parse.data.ParsedNoteLink
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import com.thorg.test.integsetup.kernelForTest.getByIdOrThrow
import com.thorg.testsetup.extensions.shouldHaveIncomingLinkFrom
import com.thorg.testsetup.extensions.shouldHaveSingleOutgoingLinkToSingleTarget
import com.thorg.testsetup.extensions.shouldNotHaveIncomingLinks
import com.thorg.testsetup.linkIndex.LinkTestNoteFactory
import io.kotest.common.ExperimentalKotest

private val factory =
  LinkTestNoteFactory.standard(
    vaultNamesToPrecreate = listOf("vault-1"),
  )

@OptIn(ExperimentalKotest::class)
class RenameVaultLessLinkIntegTest :
  ThorgKernelDescribeSpec(
    {
      describe("We start out with one note pointing to a target").config(isIntegTestEnabled()) {

        factory.registerEventEmitter(
          kernel.fileChangesEventEmitter,
        )

        val testOriginNote = factory.newTestNote("origin-note")
        val testTarget1 = factory.newTestNote("target-1")
        val testTarget2 = factory.newTestNote("target-2")

        testOriginNote.addResolvedVaultLessLinkTo(
          testTarget1,
          typeOfLink = ParsedNoteLink.Type.WIKI,
        )

        kernel.awaitZeroOutstandingEventsWithoutDelay()

        val originNote = kernel.getByIdOrThrow(testOriginNote.id)
        val targetNote1 = kernel.getByIdOrThrow(testTarget1.id)
        val targetNote2 = kernel.getByIdOrThrow(testTarget2.id)

        it("sanity check that links are as expected") {
          originNote.shouldHaveSingleOutgoingLinkToSingleTarget(targetNote1)
          targetNote1.shouldHaveIncomingLinkFrom(originNote)
          targetNote2.shouldNotHaveIncomingLinks()
        }

        describe("WHEN we rename the link") {
          val updatedContent =
            (
              originNote.markdownContentRaw().splitLines().filter {
                !it.contains(targetNote1.noteNameOriginalCase)
              } +
                listOf(
                  "[[${targetNote2.noteNameOriginalCase}]]",
                )
            ).joinLines()

          originNote.setMarkdownContentRawInMemory(updatedContent)
          kernel.noteMutator.writeToFile(originNote)
          kernel.awaitZeroOutstandingEventsWithoutDelay()

          it("We should point to updated target") {
            originNote.shouldHaveSingleOutgoingLinkToSingleTarget(targetNote2)
            targetNote2.shouldHaveIncomingLinkFrom(originNote)
          }

          it("Previous target should not have backlinks") {
            targetNote1.shouldNotHaveIncomingLinks()
          }

          it("There should be no unresovled entries") {
            kernel.internalObjects().unresolvedLinksIndex.shouldBeEmpty()
          }
        }
      }
    },
    config =
      ThorgKernelDescribeSpecConfig.forIntegTestForWorkspace(
        factory.workspaceDir,
      ),
  )
