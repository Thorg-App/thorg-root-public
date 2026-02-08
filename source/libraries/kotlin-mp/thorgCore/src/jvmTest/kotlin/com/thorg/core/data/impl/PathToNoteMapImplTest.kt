package com.thorg.core.data.impl

import com.asgard.test.mock.Mocker.Companion.every
import com.asgard.test.mock.Mocker.Companion.mock
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.thorg.core.data.core.Note
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe

class PathToNoteMapImplTest :
  AsgardDescribeSpec({

    describe("FileToNoteMapImpl functionality") {
      val note1 = mock<Note>()
      val note2 = mock<Note>()
      val note2Updated = mock<Note>()
      val note3 = mock<Note>()

      val note1Path = "path/to/note1"
      val note2Path = "path/to/note2"
      val note3Path = "path/to/note3"

      // Setup mock behavior
      every { note1.fullFilePathStr } returns note1Path
      every { note2.fullFilePathStr } returns note2Path
      every { note2Updated.fullFilePathStr } returns note2Path
      every { note3.fullFilePathStr } returns note3Path

      val fileToNoteMapImpl = PathToNoteMapImpl()

      it("sets and retrieves notes using a list") {
        fileToNoteMapImpl.setFromNotes(listOf(note1, note2))

        val retrievedNotes = fileToNoteMapImpl.getNotes()
        retrievedNotes shouldContainExactly listOf(note1, note2)

        fileToNoteMapImpl.getNoteForFileThrowIfNotFound(note1Path) shouldBe note1
        fileToNoteMapImpl.getNoteForFileThrowIfNotFound(note2Path) shouldBe note2
      }

      it("sets and retrieves notes using a map") {
        val noteMap = mapOf(note2Path to note2, note3Path to note3)
        fileToNoteMapImpl.setFromMap(noteMap)

        val retrievedNotes = fileToNoteMapImpl.getNotes()
        retrievedNotes shouldContainExactly listOf(note2, note3)

        fileToNoteMapImpl.getNoteForFileThrowIfNotFound(note2Path) shouldBe note2
        fileToNoteMapImpl.getNoteForFileThrowIfNotFound(note3Path) shouldBe note3
      }

      it("removes specified notes and retains others") {
        fileToNoteMapImpl.setFromNotes(listOf(note1, note2, note3))
        fileToNoteMapImpl.removeNotesByFilePath(listOf(note1Path))

        val remainingNotes = fileToNoteMapImpl.getNotes()
        remainingNotes shouldContainExactly listOf(note2, note3)
      }

      it("adds new notes and replaces existing ones") {
        fileToNoteMapImpl.setFromNotes(listOf(note1, note2))
        fileToNoteMapImpl.upsertNotes(listOf(note2Updated, note3)) // note2 should be replaced by note2Updated

        val retrievedNotes = fileToNoteMapImpl.getNotes()
        retrievedNotes shouldContainExactly listOf(note1, note2Updated, note3)

        fileToNoteMapImpl.getNoteForFileThrowIfNotFound(note1Path) shouldBe note1
        fileToNoteMapImpl.getNoteForFileThrowIfNotFound(note2Path) shouldBe note2Updated
        fileToNoteMapImpl.getNoteForFileThrowIfNotFound(note3Path) shouldBe note3
      }

      describe("getNoteForFileIfExists") {
        it("returns null if not there in the map") {
          fileToNoteMapImpl.getNoteForFileIfExists("non-existent-path") shouldBe null
        }

        it("returns the note if it exists in the map") {
          fileToNoteMapImpl.setFromNotes(listOf(note1, note2))

          fileToNoteMapImpl.getNoteForFileIfExists(note1Path) shouldBe note1
          fileToNoteMapImpl.getNoteForFileIfExists(note2Path) shouldBe note2
        }
      }
    }
  })

suspend fun PathToNoteMapImpl.getNoteForFileThrowIfNotFound(absoluteFilePath: String): Note {
  val note = this.getNoteForFileIfExists(absoluteFilePath)

  if (note == null) {
    throw IllegalStateException("No note found for file path: $absoluteFilePath")
  }

  return note
}
