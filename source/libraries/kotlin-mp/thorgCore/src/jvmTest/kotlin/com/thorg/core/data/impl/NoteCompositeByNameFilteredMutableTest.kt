package com.thorg.core.data.impl

import com.asgard.test.mock.Mocker
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.thorg.core.data.core.Note
import com.thorg.core.index.nameIndex.NoteNameIndex
import com.thorg.testsetup.NoteMocker
import io.kotest.matchers.shouldBe

class NoteCompositeByNameFilteredMutableTest :
  AsgardDescribeSpec({
    describe("title testing") {
      describe("GIVEN non empty composite") {
        val composite =
          NoteCompositeByNameFilteredMutable(
            "a1",
            listOf(
              mockA1NoteWithTitle("A1-Title"),
              mockA1NoteWithTitle("A1-Title Longer"),
            ),
            noteNameIndex = Mocker.mock<NoteNameIndex>(),
          )

        it("title is the longest title") {
          composite.title() shouldBe "A1-Title Longer"
        }
      }

      describe("GIVEN empty composite") {
        describe("WHEN there is a note in note index for empty composite") {
          val mockNameIndex = Mocker.mock<NoteNameIndex>()

          val titledA1Note = Mocker.mock<Note>()
          Mocker.every { titledA1Note.title } returns "A1-Title"
          Mocker.coEvery { mockNameIndex.notesForName("a1") } returns
            listOf(
              titledA1Note,
            )

          val a1 =
            NoteCompositeByNameFilteredMutable(
              "a1",
              listOf(),
              noteNameIndex = mockNameIndex,
            )

          it("a1 is empty") {
            a1.isEmpty shouldBe true
          }

          it("empty a1 returns title from note name index") {
            a1.title() shouldBe "A1-Title"
          }
        }

        describe("WHEN there is no note in the note index for empty composite") {
          val mockNameIndex = Mocker.mock<NoteNameIndex>()
          Mocker.coEvery { mockNameIndex.notesForName("a1") } returns listOf()

          val a1 =
            NoteCompositeByNameFilteredMutable(
              "a1",
              listOf(),
              noteNameIndex = mockNameIndex,
            )

          it("top ancestor is empty") {
            a1.isEmpty shouldBe true
          }

          it("empty a1 returns title based off of file name") {
            a1.title() shouldBe "a1"
          }
        }
      }
    }
  })

private fun mockA1NoteWithTitle(title: String): Note {
  val mockNote = NoteMocker.mockNoteWithName("a1", false)
  Mocker.every { mockNote.title } returns title
  return mockNote
}
