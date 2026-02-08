package com.thorg.core.data.extensions

import com.asgard.core.file.impl.filePath
import com.asgard.test.mock.Mocker
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.thorg.core.data.core.Note
import com.thorg.testsetup.NoteMocker.Companion.mockNoteWithName
import io.kotest.matchers.shouldBe

class NoteCollectionExtensionsKtTest :
  AsgardDescribeSpec({

    describe("getTopKNotesByMaxUpdateDate") {
      it("Should return notes sorted by max update date") {
        val mockedNotes = mutableListOf<Note>()
        for (i in 0 until 10) {
          mockedNotes.add(mockWithUpdatedDate(i.toLong()))
        }

        val listOfNotes: List<Note> = mockedNotes
        val topKNotes = listOfNotes.getTopNotesByMaxUpdateDate(5)
        topKNotes.get(0).updatedMillis() shouldBe 9
        topKNotes.get(1).updatedMillis() shouldBe 8
        topKNotes.get(2).updatedMillis() shouldBe 7
        topKNotes.get(3).updatedMillis() shouldBe 6
        topKNotes.get(4).updatedMillis() shouldBe 5
      }
    }

    describe("names()") {
      describe("isOriginalCase = true") {
        it("Should return original case names") {
          val mockedNotes = mutableListOf<Note>()
          for (i in 0 until 10) {
            mockedNotes.add(mockNoteWithName("NOTE-$i"))
          }

          val listOfNotes: List<Note> = mockedNotes
          val names = listOfNotes.names(isOriginalCase = true)
          names shouldBe (0 until 10).map { "NOTE-$it" }
        }
      }

      describe("isOriginalCase = false") {
        it("Should return lowercase names") {
          val mockedNotes = mutableListOf<Note>()
          for (i in 0 until 10) {
            mockedNotes.add(mockNoteWithName("NOTE-$i"))
          }

          val listOfNotes: List<Note> = mockedNotes
          val names = listOfNotes.names(isOriginalCase = false)
          names shouldBe (0 until 10).map { "note-$it" }
        }
      }
    }

    describe("containsByFilePath()") {
      val mockedNotes = mutableListOf<Note>()
      for (i in 0 until 10) {
        mockedNotes.add(mockWithFilePath(filePath("tmp", "path-$i").absoluteNormalizedPathStr))
      }

      it("Should return true if the note is present in the collection") {
        mockedNotes.containsByFilePath(mockWithFilePath(filePath("tmp", "path-5").absoluteNormalizedPathStr)) shouldBe true
      }

      it("Should return false if the note is not present in the collection") {
        mockedNotes.containsByFilePath(mockWithFilePath(filePath("tmp", "path-15").absoluteNormalizedPathStr)) shouldBe false
      }
    }

    describe("filePathsSorted()") {
      it("Should return sorted file paths") {
        val mockedNotes = mutableListOf<Note>()
        mockedNotes.add(mockWithFilePath(filePath("tmp", "path-1").absoluteNormalizedPathStr))
        mockedNotes.add(mockWithFilePath(filePath("tmp", "path-0").absoluteNormalizedPathStr))
        mockedNotes.add(mockWithFilePath(filePath("tmp", "path-2").absoluteNormalizedPathStr))

        val listOfNotes: List<Note> = mockedNotes
        val sortedFilePaths = listOfNotes.filePathsSorted()

        sortedFilePaths.map { it.absoluteNormalizedPathStr } shouldBe
          (0 until 3).map { filePath("tmp", "path-$it").absoluteNormalizedPathStr }
      }
    }
  })

private fun mockWithUpdatedDate(updatedMillis: Long): Note {
  val note = mockNoteWithName(updatedMillis.toString())
  Mocker.coEvery { note.updatedMillis() }.returns(updatedMillis)
  return note
}

private fun mockWithFilePath(filePathStr: String): Note {
  val note = Mocker.mock<Note>()

  Mocker.every { note.filePath }.returns(filePath(filePathStr))

  return note
}
