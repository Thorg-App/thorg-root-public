package com.thorg.core.index.linkIndex.modification.rename

import com.asgard.testTools.isIntegTestEnabled
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import com.thorg.test.integsetup.kernelForTest.getByIdOrThrow
import com.thorg.testsetup.linkIndex.LinkTestNoteFactory
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.maps.shouldBeEmpty
import io.kotest.matchers.shouldBe

private val factory =
  LinkTestNoteFactory.standard(
    vaultNamesToPrecreate = listOf("origin-vault", "vault1", "vault2"),
  )

@OptIn(ExperimentalKotest::class)
class RenameOneTyozkaTargetIntegTest :
  ThorgKernelDescribeSpec(
    {

      describe(
        "GIVEN origin links to two Tyozka targets ([[target]] -> vault1/target.md, vault2/target.md)",
      ).config(isIntegTestEnabled()) {
        factory.registerEventEmitter(kernel.fileChangesEventEmitter)

        val originTestNote = factory.newTestNote("origin", "origin-vault")
        val targetName = "target"
        val target1Vault = "vault1"
        val target2Vault = "vault2"
        val target1TestNote = factory.newTestNote(targetName, target1Vault) // vault1/target.md
        val target2TestNote = factory.newTestNote(targetName, target2Vault) // vault2/target.md

        // Add link "[[target]]" to origin.md
        originTestNote.file.appendText("\n[[$targetName]]")
        kernel.fileChangesEventEmitter.emitFilesModified(listOf(originTestNote.file.path))
        kernel.awaitZeroOutstandingEventsWithMinDelay()

        val initialOriginNote = kernel.getByIdOrThrow(originTestNote.id)
        val initialTarget1Note = kernel.getByIdOrThrow(target1TestNote.id)
        val initialTarget2Note = kernel.getByIdOrThrow(target2TestNote.id)

        it("initial state should be correct: origin links to both targets, and both targets have backlinks reflecting this") {
          // Origin's outgoing link
          initialOriginNote.outgoingLinks().resolved shouldHaveSize 1
          val originOutgoingLink = initialOriginNote.outgoingLinks().resolved.single()
          originOutgoingLink.directTargets.ids() shouldContainExactlyInAnyOrder
            setOf(
              initialTarget1Note.id,
              initialTarget2Note.id,
            )

          // Target1's incoming backlink
          initialTarget1Note.incomingBacklinks().links shouldHaveSize 1
          val target1IncomingLink = initialTarget1Note.incomingBacklinks().links.single()
          target1IncomingLink.originId shouldBe initialOriginNote.id
          target1IncomingLink.directTargets.ids() shouldContainExactlyInAnyOrder
            setOf(
              initialTarget1Note.id,
              initialTarget2Note.id,
            )

          // Target2's incoming backlink
          initialTarget2Note.incomingBacklinks().links shouldHaveSize 1
          val target2IncomingLink = initialTarget2Note.incomingBacklinks().links.single()
          target2IncomingLink.originId shouldBe initialOriginNote.id
          target2IncomingLink.directTargets.ids() shouldContainExactlyInAnyOrder
            setOf(
              initialTarget1Note.id,
              initialTarget2Note.id,
            )
        }

        describe("WHEN one Tyozka target (vault1/target.md) is renamed to vault1/new-name.md") {
          val newTargetNameInVault1 = "new-name"
          val target1Content = initialTarget1Note.file.readText() // Read content before deleting
          val oldTarget1Path = initialTarget1Note.filePath

          // Perform rename by deleting old file and creating new file
          initialTarget1Note.file.delete()
          val newTarget1File = initialTarget1Note.vault.directory.resolve("$newTargetNameInVault1.md")
          newTarget1File.writeText(target1Content)

          kernel.fileChangesEventEmitter.emitFilesDeleted(listOf(oldTarget1Path))
          kernel.fileChangesEventEmitter.emitFilesCreated(listOf(newTarget1File.path))
          kernel.awaitZeroOutstandingEventsWithMinDelay()

          // ID stays the same
          val newTargetNoteId = initialTarget1Note.id

          val finalOriginNote = kernel.getByIdOrThrow(originTestNote.id)
          val renamedTargetNote = kernel.getByIdOrThrow(newTargetNoteId)
          val remainingTargetNote = kernel.getByIdOrThrow(target2TestNote.id) // This ID is still valid

          it("THEN origin note's link [[target]] should resolve only to the remaining target (vault2/target.md)") {
            finalOriginNote.outgoingLinks().resolved shouldHaveSize 1
            val finalOriginOutgoingLink = finalOriginNote.outgoingLinks().resolved.single()
            finalOriginOutgoingLink.directTargets.ids() shouldContainExactlyInAnyOrder setOf(remainingTargetNote.id)
          }

          it("THEN the renamed note (vault1/new-name.md) should have no incoming backlinks from the origin note for the link [[target]]") {
            renamedTargetNote
              .incomingBacklinks()
              .links
              .filter { it.originId == finalOriginNote.id }
              .shouldBeEmpty()
          }

          it(
            "THEN the remaining target note (vault2/target.md) should still have its backlink from origin, and this backlink should now only point to vault2/target.md",
          ) {
            remainingTargetNote.incomingBacklinks().links shouldHaveSize 1
            val remainingTargetIncomingLink = remainingTargetNote.incomingBacklinks().links.single()
            remainingTargetIncomingLink.originId shouldBe finalOriginNote.id
            remainingTargetIncomingLink.directTargets.ids() shouldContainExactlyInAnyOrder setOf(remainingTargetNote.id)
          }

          it("THEN UnresolvedLinksIndex should be empty as the link [[target]] still resolves to vault2/target.md") {
            kernel
              .internalObjects()
              .unresolvedLinksIndex
              .toMap()
              .shouldBeEmpty()
          }
        }
      }
    },
    config = ThorgKernelDescribeSpecConfig.forIntegTestForWorkspace(factory.workspaceDir),
  )
