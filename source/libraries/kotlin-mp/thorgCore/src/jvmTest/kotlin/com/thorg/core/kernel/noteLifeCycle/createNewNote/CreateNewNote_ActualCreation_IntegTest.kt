package com.thorg.core.kernel.noteLifeCycle.createNewNote

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.file.impl.filePath
import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.data.core.FrontMatter
import com.thorg.core.exception.NoteCreationFailedException
import com.thorg.core.exception.VaultNotFoundException
import com.thorg.core.kernel.data.internalApi.note.creation.CreateNoteRequest
import com.thorg.core.mutate.NoteMutator
import com.thorg.core.testExtensions.createNewNote
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe

@AnchorPoint("anchor_point.ABOsEn8ssdAOZelEL5PPEWAb.E")
@OptIn(ExperimentalKotest::class)
class CreateNewNote_ActualCreation_IntegTest :
  ThorgKernelDescribeSpec(
    {
      val out = outFactory.getOutForClass(CreateNewNote_ActualCreation_IntegTest::class)

      describe(CreateNewNote_ActualCreation_IntegTest::class.simpleName!!).config(isIntegTestEnabled()) {

        describe("GIVEN the note does not exist") {

          describe("WHEN we create a new note with existing VAULT") {
            it("THEN note is created") {
              // GIVEN
              val vault = kernel.workspace().getVaults().first()
              val noteName = "test.new.note"

              val request =
                CreateNoteRequest(
                  noteName = noteName,
                  vaultPath = vault.directory.path,
                )

              // WHEN
              val createdNote =
                kernel.api.note.creation
                  .createNote(request)
              kernel.awaitZeroOutstandingEventsWithoutDelay()

              // THEN
              createdNote shouldNotBe null
              createdNote.noteNameOriginalCase shouldBe noteName
              createdNote.vault shouldBe vault
            }
          }

          describe("WHEN we create a new note with non-existing VAULT") {
            it("THEN note is NOT created and appropriate exception is thrown") {
              // GIVEN
              val nonExistentVaultPath = filePath("/nonexistent/vault/path")
              val request =
                CreateNoteRequest(
                  noteName = "test.note.md",
                  vaultPath = nonExistentVaultPath,
                )

              // WHEN & THEN
              shouldThrow<VaultNotFoundException> {
                kernel.api.note.creation
                  .createNote(request)
              }
            }
          }
        }

        describe("GIVEN a note in another vault with the same name exists") {

          describe("WHEN we use the same VAULT as existing note and same NAME") {
            it("THEN note is NOT created and appropriate exception is thrown") {
              // GIVEN
              val vault = kernel.workspace().getVaults().first()
              val noteName = "test.duplicate.note"

              // Create the first note
              kernel.createNewNote(
                noteName = noteName,
                noteContent = "Original content",
                frontMatter = FrontMatter.empty(),
                vault = vault,
                eventStrategy = NoteMutator.EventStrategy.TRIGGER_POST_MUTATION,
              )
              kernel.awaitZeroOutstandingEventsWithoutDelay()

              val request =
                CreateNoteRequest(
                  noteName = noteName,
                  vaultPath = vault.directory.path,
                )

              // WHEN & THEN
              shouldThrow<NoteCreationFailedException> {
                kernel.api.note.creation
                  .createNote(request)
              }
            }
          }

          describe("WHEN we use a different VAULT but same NAME") {
            it("THEN note is created") {
              // GIVEN - This test assumes multi-vault setup
              val vaults = kernel.workspace().getVaults()

              val vault1 = vaults[0]
              val vault2 = vaults[1]
              val noteName = "test.multi.vault.note"

              // Create note in first vault
              kernel.createNewNote(
                noteName = noteName,
                vault = vault1,
              )
              kernel.awaitZeroOutstandingEventsWithoutDelay()

              val request =
                CreateNoteRequest(
                  noteName = noteName,
                  vaultPath = vault2.directory.path,
                )

              // WHEN
              val createdNote =
                kernel.api.note.creation
                  .createNote(request)
              kernel.awaitZeroOutstandingEventsWithoutDelay()

              // THEN
              createdNote shouldNotBe null
              createdNote.vault shouldBe vault2
            }
          }
        }
      }
    },
    config = ThorgKernelDescribeSpecConfig.forIntegTest(),
  )
