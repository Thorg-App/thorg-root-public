package com.thorg.core.index.linkIndex.modification

import com.asgard.core.extensions.joinLines
import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.markdown.parse.data.ParsedNoteLink
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import com.thorg.test.integsetup.kernelForTest.getByIdOrThrow
import com.thorg.testsetup.extensions.assertNoOutgoingLinksTo
import com.thorg.testsetup.extensions.shouldHaveIncomingLinkFrom
import com.thorg.testsetup.extensions.shouldHaveOutgoingLinkTo
import com.thorg.testsetup.extensions.shouldNotHaveIncomingLinksFrom
import com.thorg.testsetup.linkIndex.AppendType
import com.thorg.testsetup.linkIndex.LinkTestNoteFactory
import io.kotest.assertions.withClue
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.collections.shouldHaveSize

private val factory =
  LinkTestNoteFactory.standard(
    vaultNamesToPrecreate = listOf("vault-1", "vault-2"),
  )

@OptIn(ExperimentalKotest::class)
class RemoveLinkFromOriginContentIntegTest :
  ThorgKernelDescribeSpec(
    {
      val out = outFactory.getOutForClass(RemoveLinkFromOriginContentIntegTest::class)

      describe(RemoveLinkFromOriginContentIntegTest::class.simpleName!!).config(isIntegTestEnabled()) {

        factory.registerEventEmitter(
          kernel.fileChangesEventEmitter,
        )

        describe("WHEN we remove a link from origin NOTE") {
          val testNoteA = factory.newTestNote("A", "vault-1")
          val noteNameB = "B"
          val testNoteBV1 = factory.newTestNote(noteNameB, "vault-1")
          val testNoteBV2 = factory.newTestNote(noteNameB, "vault-2")
          val noteNameC = "C"
          val testNoteC = factory.newTestNote(noteNameC, "vault-2")

          testNoteA.addLinkWithoutModifyingExpectedData(
            noteNameC,
            ParsedNoteLink.Type.WIKI,
            appendType = AppendType.NEWLINE,
          )
          testNoteA.addLinkWithoutModifyingExpectedData(
            noteNameB,
            ParsedNoteLink.Type.WIKI,
            appendType = AppendType.NEWLINE,
          )

          kernel.awaitZeroOutstandingEventsWithoutDelay()
          val noteA = kernel.getByIdOrThrow(testNoteA.id)
          val noteBV1 = kernel.getByIdOrThrow(testNoteBV1.id)
          val noteBV2 = kernel.getByIdOrThrow(testNoteBV2.id)
          val noteC = kernel.getByIdOrThrow(testNoteC.id)

          withClue("Sanity check that there are connections to both notes, through a single link") {
            noteA.shouldHaveOutgoingLinkTo(noteBV1)
            noteA.shouldHaveOutgoingLinkTo(noteBV2)
            noteA.shouldHaveOutgoingLinkTo(noteC)
            noteA.outgoingLinks().unsortedLinks shouldHaveSize 2

            noteBV1.shouldHaveIncomingLinkFrom(noteA)
            noteBV2.shouldHaveIncomingLinkFrom(noteA)
          }

          // Now let's remove B
          val noteAFile = noteA.file
          noteAFile.writeText(
            noteAFile
              .readLines()
              .filter {
                !it.contains("[[B]]")
              }.joinLines(),
          )
          kernel.fileChangesEventEmitter.emitFilesModified(listOf(noteAFile.path))

          kernel.awaitZeroOutstandingEventsWithoutDelay()

          it("THEN connections associated with removed link are removed") {
            withClue("Validate that B connection were removed") {
              noteA.assertNoOutgoingLinksTo(noteBV1)
              noteA.assertNoOutgoingLinksTo(noteBV2)

              noteBV1.shouldNotHaveIncomingLinksFrom(noteA)
              noteBV2.shouldNotHaveIncomingLinksFrom(noteA)
            }
          }

          it("THEN connection associated with another link that stayed in the note remain") {
            withClue("Validate C connections remained") {
              noteA.shouldHaveOutgoingLinkTo(noteC)

              noteC.shouldHaveIncomingLinkFrom(noteA)

              noteA.outgoingLinks().unsortedLinks shouldHaveSize 1
            }
          }
        }
      }
    },
    config = ThorgKernelDescribeSpecConfig.forIntegTestForWorkspace(factory.workspaceDir),
  )
