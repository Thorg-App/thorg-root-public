package com.thorg.core.index.linkIndex.modification.rename

import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.markdown.parse.data.ParsedNoteLink
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import com.thorg.test.integsetup.kernelForTest.getByIdOrThrow
import com.thorg.testsetup.extensions.shouldHaveIncomingLinkFrom
import com.thorg.testsetup.linkIndex.LinkTestNoteFactory
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe

private val factory =
  LinkTestNoteFactory.standard(
    vaultNamesToPrecreate = listOf("vault-1", "vault-2"),
  )

@OptIn(ExperimentalKotest::class)
class RenameOriginIntegTest :
  ThorgKernelDescribeSpec(
    {
      describe("We start out with 1 origin pointing to 2 targets").config(isIntegTestEnabled()) {

        factory.registerEventEmitter(
          kernel.fileChangesEventEmitter,
        )

        val testOriginNote = factory.newTestNote("origin-note-start-name")

        val targetName = "target-1"
        testOriginNote.addUnresolvedVaultLessLink(
          targetName,
          type = ParsedNoteLink.Type.WIKI,
        )
        val testTarget1 = factory.newTestNote(targetName, "vault-1")
        val testTarget2 = factory.newTestNote(targetName, "vault-2")

        kernel.awaitZeroOutstandingEventsWithoutDelay()

        val originNote = kernel.getByIdOrThrow(testOriginNote.id)
        val targetNote1 = kernel.getByIdOrThrow(testTarget1.id)
        val targetNote2 = kernel.getByIdOrThrow(testTarget2.id)

        describe("We rename the origin note (delete it and add it again with different name)") {
          val originNoteContent = originNote.file.readText()
          originNote.file.delete()
          val newOriginNoteName = "new-origin-note-name"
          val newOriginFile =
            originNote.vault.directory
              .resolve("$newOriginNoteName.md")
          newOriginFile.writeText(originNoteContent)

          // Hypothesis: if events get out of order after being queued up in as in the delete events
          // gets ahead of the create event during the move of note (Which I suspect can happen
          // within the file staging area processing we could end up first creating the relationships
          // and then delete event would wipe out the relationships).
          kernel.fileChangesEventEmitter.emitFilesDeleted(listOf(originNote.filePath))
          kernel.fileChangesEventEmitter.emitFilesCreated(listOf(newOriginFile.path))
          kernel.awaitZeroOutstandingEventsWithoutDelay()
          val noteIdIndex = kernel.workspace().noteIdIndex

          val newOriginNote = kernel.getByIdOrThrow(originNote.id)

          it("The target notes should have origin with new name") {

            targetNote1.shouldHaveIncomingLinkFrom(newOriginNote)

            targetNote1.incomingBacklinks().links shouldHaveSize 1
            noteIdIndex
              .getByIdOrThrow(
                targetNote1
                  .incomingBacklinks()
                  .links
                  .first()
                  .originId,
              ).noteNameOriginalCase shouldBe newOriginNoteName

            targetNote2.incomingBacklinks().links shouldHaveSize 1
            noteIdIndex
              .getByIdOrThrow(
                targetNote2
                  .incomingBacklinks()
                  .links
                  .first()
                  .originId,
              ).noteNameOriginalCase shouldBe newOriginNoteName
          }

          it("Updated origin note should point to targets") {

            newOriginNote.outgoingLinks().resolved shouldHaveSize 1
            newOriginNote
              .outgoingLinks()
              .resolved
              .single()
              .directTargets
              .ids() shouldBe
              setOf(
                targetNote1.id,
                targetNote2.id,
              )
          }

          describe("Sanity check that the origin that was renamed is searchable") {

            it("Should be searchable by id") {
              kernel.asserter.assertSearchableById(newOriginNote.id)
            }

            it("Should be retrievable by id") {
              kernel.workspace().noteIdIndex.getById(newOriginNote.id)
            }

            it("Should be in name index") {
              val byName = kernel.workspace().noteNameIndex().notesForName(newOriginNote.noteNameLowercase)

              byName shouldHaveSize 1
              byName.first().id shouldBe newOriginNote.id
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
