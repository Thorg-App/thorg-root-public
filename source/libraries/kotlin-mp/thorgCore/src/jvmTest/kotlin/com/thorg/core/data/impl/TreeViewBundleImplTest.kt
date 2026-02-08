package com.thorg.core.data.impl

import com.asgard.test.mock.Mocker
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.thorg.core.data.core.Note
import com.thorg.core.index.nameIndex.NoteNameIndex
import com.thorg.core.testExtensions.getOneAndOnlyByOriginalName
import com.thorg.core.testExtensions.getOneAndOnlyOneByName
import com.thorg.core.testExtensions.shouldHaveOnlyTheFollowingNoteNames
import com.thorg.testsetup.NoteMocker
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe

class TreeViewBundleImplTest :
  AsgardDescribeSpec({

    describe("Initialization") {
      describe("Testing simple hierarchy") {
        val allNotes =
          NoteMocker.mockNotes(
            "a1",
            "A1",
            "a1.h2-1",
            "a1.h2-2",
          )

        describe("WHEN top level composite is empty (not within the bundle)") {
          val bundle =
            treeBundleImpl(
              listOf(
                allNotes.getOneAndOnlyByOriginalName("a1.h2-1"),
                allNotes.getOneAndOnlyByOriginalName("a1.h2-2"),
              ),
            )
          it("only one top ancestor") {
            bundle.topAncestors().shouldHaveOnlyTheFollowingNoteNames("a1")
          }

          it("top ancestor is empty") {
            bundle.topAncestors().getOneAndOnlyOneByName("a1").isEmpty shouldBe true
          }

          it("top ancestor has two children") {
            bundle.topAncestors().getOneAndOnlyOneByName("a1").children.shouldHaveOnlyTheFollowingNoteNames(
              "a1.h2-1",
              "a1.h2-2",
            )
          }
        }

        describe("WHEN top level composite is within the bundle (holding 2 notes)") {
          val bundle = treeBundleImpl(allNotes)
          val a1Ancestor = bundle.topAncestors().getOneAndOnlyOneByName("a1")

          it("only one top ancestor") {
            bundle.topAncestors().shouldHaveOnlyTheFollowingNoteNames("a1")
          }

          it("Top ancestor is not empty") {
            a1Ancestor.isEmpty shouldBe false
          }

          it("top ancestor has two notes") {
            a1Ancestor.notes.shouldHaveOnlyTheFollowingNoteNames(
              "a1",
              "A1",
            )
          }

          it("top ancestor has two children") {
            a1Ancestor.children.shouldHaveOnlyTheFollowingNoteNames(
              "a1.h2-1",
              "a1.h2-2",
            )
          }
        }

        describe("WHEN top level composite is within the bundle (holding 1 note)") {

          val bundle =
            treeBundleImpl(
              listOf(
                allNotes.getOneAndOnlyByOriginalName("A1"),
                allNotes.getOneAndOnlyByOriginalName("a1.h2-1"),
                allNotes.getOneAndOnlyByOriginalName("a1.h2-2"),
              ),
            )

          it("top level ancestor is holding one expected note") {
            bundle.topAncestors().getOneAndOnlyOneByName("a1").notes.shouldHaveOnlyTheFollowingNoteNames(
              "A1",
            )
          }
        }
      }

      describe("Testing deeper hierarchy") {
        val allNotes =
          NoteMocker.mockNotes(
            "a1.h2.h3-1",
            "a1.h2.h3-2",
          )

        describe("WHEN all notes are in hierarchy") {
          val bundle = treeBundleImpl(allNotes)

          val a1 = bundle.topAncestors().getOneAndOnlyOneByName("a1")

          it("top ancestor is empty") {
            a1.isEmpty shouldBe true
          }

          it("top ancestor has child that is empty") {
            a1.children shouldHaveSize 1

            val a1h2 = a1.children.getOneAndOnlyOneByName("a1.h2")
            a1h2.isEmpty shouldBe true
          }

          it("We can get to real notes from top ancestor") {
            a1.children
              .getOneAndOnlyOneByName("a1.h2")
              .children
              .shouldHaveOnlyTheFollowingNoteNames(
                "a1.h2.h3-1",
                "a1.h2.h3-2",
              )
          }
        }
      }
    }
  })

private fun treeBundleImpl(notes: List<Note>) =
  TreeBundleImpl(
    notes,
    noteNameIndex = Mocker.mock<NoteNameIndex>(),
  )
