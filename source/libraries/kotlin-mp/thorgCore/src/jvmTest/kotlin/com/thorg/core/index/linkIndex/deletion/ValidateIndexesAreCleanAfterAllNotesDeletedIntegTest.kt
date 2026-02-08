package com.thorg.core.index.linkIndex.deletion

import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.data.core.Note
import com.thorg.core.markdown.parse.data.ParsedNoteLink
import com.thorg.core.testsetup.extensions.awaitKernelAndGetActualNote
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import com.thorg.testsetup.linkIndex.LinkTestNoteFactory
import io.kotest.assertions.withClue
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.maps.shouldHaveSize
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

private val factory =
  LinkTestNoteFactory.standard(
    vaultNamesToPrecreate = listOf("vault-1"),
  )

@OptIn(ExperimentalKotest::class)
class ValidateIndexesAreCleanAfterAllNotesDeletedIntegTest :
  ThorgKernelDescribeSpec(
    {
      describe("Make sure indexes that had something get cleaned up when notes are deleted.").config(isIntegTestEnabled()) {

        factory.registerEventEmitter(
          kernel.fileChangesEventEmitter,
        )

        describe("FIRST we made sure indexes had something in them, THEN we deleted all notes") {

          val noteA =
            factory
              .newTestNote("A")
              .addLinkWithoutModifyingExpectedDataGetTestNoteBack("B", ParsedNoteLink.Type.WIKI)
              .awaitKernelAndGetActualNote(kernel)

          withClue("Verify that UNRESOLVED index has something") {
            kernel.internalObjects().unresolvedLinksIndex.toMap() shouldHaveSize 1
          }

          val noteB =
            factory
              .newTestNote("B")
              .awaitKernelAndGetActualNote(kernel)

          kernel.awaitZeroOutstandingEventsWithoutDelay()

          it("Verify unresolved index is empty post addition of missing note") {
            assertUnresolvedIndexIsEmpty(
              WhenUnresolvedIndexShouldBeEmpty.POST_ADDITION_OF_MISSING_NOTE,
              noteA,
              noteB,
            )
          }

          withClue("Verify that outgoing index has something") {
            kernel.internalObjects().outgoingLinksIndex.toMap() shouldHaveSize 1
          }

          withClue("Verify that incoming index has something") {
            kernel.internalObjects().incomingBacklinksIndex.toMap() shouldHaveSize 1
          }

          kernel.workspace().noteMutator.deleteNote(noteA)
          delay(
            kernel.configManager().fileChangeProcessorConfig().minTimeToPassBetweenFlushes +
              1.milliseconds,
          )
          kernel.workspace().noteMutator.deleteNote(noteB)

          kernel.awaitZeroOutstandingEventsWithoutDelay()

          it("Verify outgoing index is empty") {
            kernel.internalObjects().outgoingLinksIndex.toMap() shouldHaveSize 0
          }

          it("Verify incoming index is empty") {
            kernel.internalObjects().incomingBacklinksIndex.toMap() shouldHaveSize 0
          }

          it("Verify unresolved index is empty post deletion") {
            assertUnresolvedIndexIsEmpty(
              whenUnresolvedIndexShouldBeEmpty = WhenUnresolvedIndexShouldBeEmpty.POST_DELETION,
              noteA = noteA,
              noteB = noteB,
            )
          }
        }
      }
    },
    config =
      ThorgKernelDescribeSpecConfig.forIntegTestForWorkspace(
        factory.workspaceDir,
      ),
  )

private suspend fun ThorgKernelDescribeSpec.assertUnresolvedIndexIsEmpty(
  whenUnresolvedIndexShouldBeEmpty: WhenUnresolvedIndexShouldBeEmpty,
  noteA: Note,
  noteB: Note,
) {
  val unresolvedIndex = kernel.internalObjects().unresolvedLinksIndex.toMap()

  if (unresolvedIndex.size != 0) {
    throw AssertionError(
      "Unresolved index should be empty at=[$whenUnresolvedIndexShouldBeEmpty], but it has ${unresolvedIndex.size} entries: $unresolvedIndex.  \n" +
        "NoteA/${noteA.id} had markdown (already deleted):\n" +
        "--------------------------------------------------------------------------------\n" +
        "${noteA.markdownContentRaw()}\n" +
        "--------------------------------------------------------------------------------\n" +
        "NoteB/${noteB.id} had markdown (already deleted):\n" +
        "--------------------------------------------------------------------------------\n" +
        "${noteB.markdownContentRaw()}\n" +
        "--------------------------------------------------------------------------------\n",
    )
  }
}

private enum class WhenUnresolvedIndexShouldBeEmpty {
  POST_DELETION,
  POST_ADDITION_OF_MISSING_NOTE,
}
