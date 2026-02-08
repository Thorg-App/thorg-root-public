package com.thorg.testsetup.testing

import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.thorg.core.data.core.Note
import com.thorg.core.testExtensions.getOneAndOnlyByOriginalName
import com.thorg.core.testExtensions.shouldHaveOnlyTheFollowingNoteNames
import com.thorg.core.testExtensions.shouldNotContainNoteWithOriginalName
import com.thorg.testsetup.NoteMocker
import io.kotest.matchers.shouldBe

class NoteMockerTest :
  AsgardDescribeSpec({
    describe("mockNotes") {
      describe("WHEN a note is given") {
        val notes = NoteMocker.mockNotes("a1.a2.a3")

        it("THEN the note is not marked as stub") {
          notes.getOneAndOnlyByOriginalName("a1.a2.a3").isStub shouldBe false
        }

        it("THEN its just that note that returned in the list") {
          notes.shouldHaveOnlyTheFollowingNoteNames("a1.a2.a3")
        }

        it("THEN note has parent stub") {
          val a3 = notes.getOneAndOnlyByOriginalName("a1.a2.a3")
          a3.parents().first().isStub shouldBe true
        }
      }

      describe("WHEN two notes with common ancestor real ancestor and common stub parent") {
        val notes =
          NoteMocker.mockNotes(
            "a1",
            "a1.a2.a3",
            "a1.a2.a4",
          )

        fun a4(): Note = notes.getOneAndOnlyByOriginalName("a1.a2.a4")

        fun a3(): Note = notes.getOneAndOnlyByOriginalName("a1.a2.a3")

        suspend fun a2(): Note {
          // A2 is not part of the note list as it is a stub, but we can get it by
          // getting a3 and getting its parent
          return a3().parents().first()
        }

        fun a1(): Note = notes.getOneAndOnlyByOriginalName("a1")

        it("ancestor is not marked as stub") {
          a1().isStub shouldBe false
        }

        it("a2 is marked as stub") {
          a2().isStub shouldBe true
        }

        it("a3 is not marked as stub") {
          a3().isStub shouldBe false
        }

        it("a4 is not marked as stub") {
          a4().isStub shouldBe false
        }

        it("stub is not part of note list") {
          notes.shouldNotContainNoteWithOriginalName("a1.a2")
        }

        it("both grandchildren point to the same stub note") {
          a3().parents().first() shouldBe a4().parents().first()
        }

        it("a3 parent is a stub") {
          a2().isStub shouldBe true
        }

        it("a2 parent points to a1") {
          a2().parents().first() shouldBe note(notes)
        }

        it("a2 stub has both notes as children") {

          a2().children().shouldHaveOnlyTheFollowingNoteNames(
            "a1.a2.a3",
            "a1.a2.a4",
          )
        }

        it("a1 has a2 as child") {
          a1().children() shouldBe listOf(a2())
        }
      }
    }
  })

private fun note(notes: List<Note>) = notes.getOneAndOnlyByOriginalName("a1")
