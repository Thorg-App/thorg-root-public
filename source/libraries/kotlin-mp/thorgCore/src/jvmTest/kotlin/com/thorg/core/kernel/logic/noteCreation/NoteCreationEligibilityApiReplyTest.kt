package com.thorg.core.kernel.logic.noteCreation

import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.thorg.core.index.NoteTestUtil
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain

class NoteCreationEligibilityApiReplyTest :
  AsgardDescribeSpec({

    describe("from() conversion function") {

      describe("GIVEN Eligible result") {
        val noteName = "valid-new-note"
        val result = NoteCreationEligibilityResult.Eligible

        it("WHEN from() called THEN isEligibleForNewNote is true") {
          val reply = NoteCreationEligibilityApiReply.from(result, noteName)

          reply.isEligibleForNewNote shouldBe true
        }

        it("WHEN from() called THEN noteNameForCreation is the provided name") {
          val reply = NoteCreationEligibilityApiReply.from(result, noteName)

          reply.noteNameForCreation shouldBe noteName
        }

        it("WHEN from() called THEN reasonWhyNotEligible is null") {
          val reply = NoteCreationEligibilityApiReply.from(result, noteName)

          reply.reasonWhyNotEligible shouldBe null
        }

        it("WHEN from() called THEN reason is null") {
          val reply = NoteCreationEligibilityApiReply.from(result, noteName)

          reply.reason shouldBe null
        }

        it("WHEN from() called THEN existingNotes is empty") {
          val reply = NoteCreationEligibilityApiReply.from(result, noteName)

          reply.existingNotes.shouldBeEmpty()
        }
      }

      describe("GIVEN NoteAlreadyExists result with 2 existing notes") {
        val noteName = "existing-note"
        val existingNotes = NoteTestUtil.convertNoteNamesToMockNotes(listOf(noteName, noteName))
        val result = NoteCreationEligibilityResult.NoteAlreadyExists(
          noteName = noteName,
          existingNotes = existingNotes,
        )

        it("WHEN from() called THEN isEligibleForNewNote is false") {
          val reply = NoteCreationEligibilityApiReply.from(result, noteName)

          reply.isEligibleForNewNote shouldBe false
        }

        it("WHEN from() called THEN noteNameForCreation is the provided name") {
          val reply = NoteCreationEligibilityApiReply.from(result, noteName)

          reply.noteNameForCreation shouldBe noteName
        }

        it("WHEN from() called THEN reasonWhyNotEligible contains the note name") {
          val reply = NoteCreationEligibilityApiReply.from(result, noteName)

          reply.reasonWhyNotEligible shouldContain noteName
          reply.reasonWhyNotEligible shouldContain "already exists"
        }

        it("WHEN from() called THEN reason is NOTE_ALREADY_EXISTS") {
          val reply = NoteCreationEligibilityApiReply.from(result, noteName)

          reply.reason shouldBe NoteCreationEligibilityReason.NOTE_ALREADY_EXISTS
        }

        it("WHEN from() called THEN existingNotes has 2 entries") {
          val reply = NoteCreationEligibilityApiReply.from(result, noteName)

          reply.existingNotes shouldHaveSize 2
        }

        it("WHEN from() called THEN existingNotes contains correct note names") {
          val reply = NoteCreationEligibilityApiReply.from(result, noteName)

          reply.existingNotes.forEach { existingNote ->
            existingNote.name shouldBe noteName
          }
        }
      }

      describe("GIVEN NoteAlreadyExistsInVault result") {
        val noteName = "existing-note"
        val vaultName = "my-vault"
        val result = NoteCreationEligibilityResult.NoteAlreadyExistsInVault(
          noteName = noteName,
          vaultName = vaultName,
        )

        it("WHEN from() called THEN isEligibleForNewNote is false") {
          val reply = NoteCreationEligibilityApiReply.from(result, noteName)

          reply.isEligibleForNewNote shouldBe false
        }

        it("WHEN from() called THEN noteNameForCreation is the provided name") {
          val reply = NoteCreationEligibilityApiReply.from(result, noteName)

          reply.noteNameForCreation shouldBe noteName
        }

        it("WHEN from() called THEN reasonWhyNotEligible contains note name and vault name") {
          val reply = NoteCreationEligibilityApiReply.from(result, noteName)

          reply.reasonWhyNotEligible shouldContain noteName
          reply.reasonWhyNotEligible shouldContain vaultName
          reply.reasonWhyNotEligible shouldContain "already exists"
        }

        it("WHEN from() called THEN reason is NOTE_ALREADY_EXISTS") {
          val reply = NoteCreationEligibilityApiReply.from(result, noteName)

          reply.reason shouldBe NoteCreationEligibilityReason.NOTE_ALREADY_EXISTS
        }

        it("WHEN from() called THEN existingNotes is empty (vault-specific flow)") {
          val reply = NoteCreationEligibilityApiReply.from(result, noteName)

          reply.existingNotes.shouldBeEmpty()
        }
      }

      describe("GIVEN InvalidFileName result") {
        val noteName = "note:with:colons"
        val reason = "Name is not valid for cross-platform file systems"
        val result = NoteCreationEligibilityResult.InvalidFileName(
          noteName = noteName,
          reason = reason,
        )

        it("WHEN from() called THEN isEligibleForNewNote is false") {
          val reply = NoteCreationEligibilityApiReply.from(result, noteName)

          reply.isEligibleForNewNote shouldBe false
        }

        it("WHEN from() called THEN noteNameForCreation is the provided name") {
          val reply = NoteCreationEligibilityApiReply.from(result, noteName)

          reply.noteNameForCreation shouldBe noteName
        }

        it("WHEN from() called THEN reasonWhyNotEligible contains note name and reason") {
          val reply = NoteCreationEligibilityApiReply.from(result, noteName)

          reply.reasonWhyNotEligible shouldContain noteName
          reply.reasonWhyNotEligible shouldContain reason
        }

        it("WHEN from() called THEN reason is INVALID_FILE_NAME") {
          val reply = NoteCreationEligibilityApiReply.from(result, noteName)

          reply.reason shouldBe NoteCreationEligibilityReason.INVALID_FILE_NAME
        }

        it("WHEN from() called THEN existingNotes is empty") {
          val reply = NoteCreationEligibilityApiReply.from(result, noteName)

          reply.existingNotes.shouldBeEmpty()
        }
      }
    }
  })
