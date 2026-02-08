package com.thorg.core.index.linkIndex.deletion

import com.asgard.core.extensions.splitAt
import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.index.linkIndex.shouldBeEmpty
import com.thorg.core.index.linkIndex.shouldBeEmtpy
import com.thorg.core.markdown.parse.data.ParsedNoteLink
import com.thorg.core.testsetup.extensions.awaitKernelAndGetActualNote
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import com.thorg.test.integsetup.kernelForTest.getByIdOrThrow
import com.thorg.testsetup.linkIndex.LinkTestNoteFactory
import io.kotest.assertions.withClue
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe

private val numberOfInitialTargetNotes = 500
private val numberOfTargetsToDelete = numberOfInitialTargetNotes - 2
private val numberOfTargetsToRemain = numberOfInitialTargetNotes - numberOfTargetsToDelete

private val originVaultName = "origin-vault"
private val targetVaultNames = (1..numberOfInitialTargetNotes).map { targetVaultName(it) }
private val factory =
  LinkTestNoteFactory.standard(
    vaultNamesToPrecreate = listOf(originVaultName) + targetVaultNames,
  )

private fun willThisVaultNumberBeDeleted(number: Int): Boolean = number <= numberOfTargetsToDelete

private fun targetVaultName(it: Int): String {
  val suffix =
    if (willThisVaultNumberBeDeleted(it)) {
      "will-be-deleted"
    } else {
      "will-be-kept"
    }

  return "target-vault-$it-$suffix"
}

val targetNoteName = "target-note"

/**
 * In this test we validate what happens when there is one link that is pointing
 * to many targets, and most of those targets get deleted. */
@OptIn(ExperimentalKotest::class)
class DeletionOneToManyTyozkaCaseIntegTest :
  ThorgKernelDescribeSpec(
    {

      describe("We start out with origin note pointing to $numberOfInitialTargetNotes").config(isIntegTestEnabled()) {
        factory.registerEventEmitter(
          kernel.fileChangesEventEmitter,
        )

        it("Sanity check link indexes are empty at the start") {
          kernel.internalObjects().outgoingLinksIndex.shouldBeEmtpy()
          kernel.internalObjects().incomingBacklinksIndex.shouldBeEmtpy()
          kernel.internalObjects().unresolvedLinksIndex.shouldBeEmpty()
        }

        val originTestNote =
          factory.newTestNote(
            "origin-note",
            vaultName = originVaultName,
          )
        originTestNote.addUnresolvedVaultLessLink(
          targetNoteName,
          ParsedNoteLink.Type.WIKI,
        )
        val originNote = originTestNote.awaitKernelAndGetActualNote(kernel)

        val allTargetTestNotes =
          targetVaultNames.map {
            factory.newTestNote(
              targetNoteName,
              vaultName = it,
            )
          }

        kernel.awaitZeroOutstandingEventsWithoutDelay()

        val allTargetNotes =
          allTargetTestNotes.map { kernel.getByIdOrThrow(it.id) }

        describe("First let's just sanity check that we have setup test case to point to all expected notes") {
          it("Verify outgoing links are as expected") {
            originNote.outgoingLinks().resolved shouldHaveSize 1
            val directTargets =
              originNote
                .outgoingLinks()
                .resolved
                .single()
                .directTargets

            directTargets.ids() shouldHaveSize targetVaultNames.size
            directTargets.ids().toSet() shouldBe allTargetTestNotes.map { it.id }.toSet()
          }

          it("Verify incoming links are as expected") {
            allTargetNotes.forEach { targetNote ->
              val incomingLinks = targetNote.incomingBacklinks().links
              incomingLinks shouldHaveSize 1
              val incomingLink =
                incomingLinks
                  .single()

              incomingLink.directTargets.ids() shouldBe allTargetNotes.map { it.id }.toSet()
            }
          }
        }

        describe("NOW when we delete [$numberOfTargetsToDelete] out of [$numberOfInitialTargetNotes] targets from the same link.") {
          val (deletingTargets, keepingTargets) = allTargetNotes.splitAt(numberOfTargetsToDelete)

          deletingTargets.forEach {
            kernel.workspace().noteMutator.deleteNote(it)
          }

          kernel.awaitZeroOutstandingEventsWithoutDelay()

          it("Sanity check that the deletion happened") {
            deletingTargets.forEach { deletedNote ->
              kernel.asserter.noteIdShouldNotExist(deletedNote.id)
            }
          }

          it("We should have [$numberOfTargetsToRemain] targets outgoing from origin link") {
            val directTargets =
              originNote
                .outgoingLinks()
                .resolved
                .single()
                .directTargets
            withClue(
              "Targets ids should be [${
                keepingTargets.map {
                  it.id
                }
              }], deleted target ids should be [${deletingTargets.map { it.id }}], actual target ids=[${directTargets.ids()}]",
            ) {
              directTargets.ids() shouldHaveSize keepingTargets.size
              directTargets.ids().toSet() shouldBe keepingTargets.map { it.id }.toSet()
            }
          }
        }
      }
    },
    config =
      ThorgKernelDescribeSpecConfig.forIntegTestForWorkspace(
        factory.workspaceDir,
      ),
  )
