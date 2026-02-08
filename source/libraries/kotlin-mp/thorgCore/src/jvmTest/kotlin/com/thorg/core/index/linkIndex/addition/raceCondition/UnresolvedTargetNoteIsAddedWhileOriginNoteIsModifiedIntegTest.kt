package com.thorg.core.index.linkIndex.addition.raceCondition

import com.asgard.core.annotation.AnchorPoint
import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.markdown.parse.data.ParsedNoteLink
import com.thorg.core.testing.chaos.ChaosSnail.InteractionPointWithNoteId.*
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import com.thorg.test.integsetup.kernelForTest.getByIdOrThrow
import com.thorg.testsetup.chaos.BlockOnCertainNoteIdsSnail
import com.thorg.testsetup.linkIndex.LinkTestNoteFactory
import io.kotest.assertions.withClue
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

private val factory =
  LinkTestNoteFactory.standard(
    vaultNamesToPrecreate = listOf("vault-1"),
  )

private val chaosSnail = BlockOnCertainNoteIdsSnail()

/** [Race Prev Unresolved Target Is Added While Origin Is Modified](thorg://notes/m766q64bvw6vcy3f20rg1uo) */
@OptIn(ExperimentalKotest::class)
@AnchorPoint("anchor_point.yoiMzeWjAktBoNzqEocWFKfj")
class UnresolvedTargetNoteIsAddedWhileOriginNoteIsModifiedIntegTest :
  ThorgKernelDescribeSpec(
    {

      describe("[Race Prev Unresolved Target Is Added While Origin Is Modified](thorg://notes/m766q64bvw6vcy3f20rg1uo) ").config(
        isIntegTestEnabled(),
      ) {

        // First we create the origin note that will have unresolved link
        val originNote =
          factory.newTestNote(
            noteName = "A",
            vaultName = "vault-1",
          )
        originNote.addUnresolvedVaultLessLink("B", ParsedNoteLink.Type.WIKI)
        kernel.awaitZeroOutstandingEventsWithMinDelay()

        listOf(
          MARKDOWN_UNRESOLVED_PROCESSING_PRE_UNRESOLVED_LINK_GET,
          MARKDOWN_UNRESOLVED_PROCESSING_POST_UNRESOLVED_LINK_GET,
          MARKDOWN_RESOLUTION_PRE_CLEAR_PREVIOUS_LINKS,
          MARKDOWN_RESOLUTION_POST_CLEAR_PREVIOUS_LINKS,
        ).forEach {
          chaosSnail.blockOn(it, originNote.id)
        }

        // Ok now we are ready to modify the origin note and add the target note.
        val destinationNote =
          factory.newTestNote(
            noteName = "B",
            vaultName = "vault-1",
          )
        originNote.appendLine("Hello world")
        kernel.fileChangesEventEmitter.emitFilesModified(listOf(originNote.file.path))
        kernel.fileChangesEventEmitter.emitFilesCreated(listOf(destinationNote.file.path))

        // Give some time for events to reach the processing states that we desire.
        delay(50.milliseconds)

        // First we want to allow the link to get grabbed in unresolved processing
        // (from B's perspective)
        chaosSnail.release(MARKDOWN_UNRESOLVED_PROCESSING_PRE_UNRESOLVED_LINK_GET, originNote.id)
        delay(50.milliseconds)

        // Now we can clear the links from A's perspective.
        chaosSnail.release(MARKDOWN_RESOLUTION_PRE_CLEAR_PREVIOUS_LINKS, originNote.id)
        delay(50.milliseconds)

        // Once we are past the clearing we can allow the two threads to keep going
        chaosSnail.release(MARKDOWN_RESOLUTION_POST_CLEAR_PREVIOUS_LINKS, originNote.id)
        chaosSnail.release(MARKDOWN_UNRESOLVED_PROCESSING_POST_UNRESOLVED_LINK_GET, originNote.id)

        it("main test with chaos snail") {
          val note = kernel.getByIdOrThrow(originNote.id)

          // There should be one link but we are able to capture a race condition with two links
          // being created.
          val outgoingLinks = note.outgoingLinks()

          withClue("There should be a single resolved outgoing link. If there are 2 that is because of a race condition.") {
            outgoingLinks.resolved.size shouldBe 1
          }
          outgoingLinks.unresolved.size shouldBe 0
        }
      }
    },
    config =
      ThorgKernelDescribeSpecConfig.forIntegTestForWorkspace(
        factory.workspaceDir,
        chaosSnail = chaosSnail,
      ),
  )
