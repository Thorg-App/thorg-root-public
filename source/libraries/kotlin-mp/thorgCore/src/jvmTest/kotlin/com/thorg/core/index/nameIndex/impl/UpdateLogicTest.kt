package com.thorg.core.index.nameIndex.impl

import com.asgard.core.out.LogLevel
import com.asgard.testTools.describe_spec.AfterTestLogLevelVerifyConfig.VerifyNoLinesAtOrAbove
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.describe_spec.AsgardDescribeSpecConfig
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe

/**
 * Unit tests for [UpdateLogic] -- the logic that replaces existing notes in the name index
 * and detects stub-to-real-note transitions.
 */
class UpdateLogicTest :
  AsgardDescribeSpec(
    {

      describe("UpdateLogic") {

        describe("GIVEN an existing note in the index") {

          describe("WHEN updateNotes is called with a newer version of the note") {
            val fixture = NameIndexTestFixture(outFactory)
            val originalNote = fixture.makeNote("mypage")

            // Add the note first
            fixture.additionLogic.addNewNotes(listOf(originalNote))

            // Create a new version of the same note (same name, different instance)
            val updatedNote = fixture.makeNote("mypage")

            val deletedStubs = fixture.updateLogic.updateNotes(listOf(updatedNote))

            it("THEN the note is replaced in the direct index") {
              val directEntries = fixture.directIndexFor("mypage")
              directEntries.shouldNotBeNull()
              directEntries shouldHaveSize 1
              // The updated note should be the one in the index now (different instance)
              directEntries[0].id shouldBe updatedNote.id
            }

            it("THEN no stubs are deleted") {
              deletedStubs.shouldBeEmpty()
            }
          }
        }

        describe("GIVEN a note that replaces a stub") {

          describe("WHEN updateNotes is called") {
            val fixture = NameIndexTestFixture(outFactory)
            // Create hierarchy: a exists, a.b.c exists, so a.b is a stub
            val noteA = fixture.makeNote("a")
            val noteABC = fixture.makeNote("a.b.c")

            fixture.additionLogic.addNewNotes(listOf(noteA))
            fixture.additionLogic.addNewNotes(listOf(noteABC))

            // Verify a.b is a stub in the direct index
            val stubEntries = fixture.directIndexFor("a.b")
            stubEntries.shouldNotBeNull()
            stubEntries shouldHaveSize 1
            stubEntries[0].isStub shouldBe true

            // Now "update" a.b with a real note -- simulates the transition from stub to real
            val realNoteAB = fixture.makeNote("a.b")
            val deletedStubs = fixture.updateLogic.updateNotes(listOf(realNoteAB))

            it("THEN the stub is returned as a DeletedStub") {
              deletedStubs shouldHaveSize 1
              deletedStubs[0].noteNameLowercase shouldBe "a.b"
            }

            it("THEN a.b is now a real note in the direct index") {
              val directEntries = fixture.directIndexFor("a.b")
              directEntries.shouldNotBeNull()
              directEntries shouldHaveSize 1
              directEntries[0].isStub shouldBe false
            }
          }
        }

        describe("GIVEN a non-top-level note") {

          describe("WHEN updateNotes is called") {
            val fixture = NameIndexTestFixture(outFactory)
            val noteA = fixture.makeNote("a")
            val noteAChild = fixture.makeNote("a.child")

            fixture.additionLogic.addNewNotes(listOf(noteA, noteAChild))

            // Create updated version
            val updatedChild = fixture.makeNote("a.child")

            val deletedStubs = fixture.updateLogic.updateNotes(listOf(updatedChild))

            it("THEN the children index is also updated") {
              val children = fixture.childrenIndexFor("a")
              children.shouldNotBeNull()
              children shouldHaveSize 1
              // The child in the index should now be the updated version
              children[0].id shouldBe updatedChild.id
            }

            it("THEN the direct index is updated") {
              val directEntries = fixture.directIndexFor("a.child")
              directEntries.shouldNotBeNull()
              directEntries shouldHaveSize 1
              directEntries[0].id shouldBe updatedChild.id
            }

            it("THEN no stubs are deleted") {
              deletedStubs.shouldBeEmpty()
            }
          }
        }
      }
    },
    config =
      AsgardDescribeSpecConfig(
        // UpdateLogic logs errors for unexpected cases (note not found in index during update).
        // Our tests set up notes properly, so we only expect INFO-level logs at most.
        afterTestLogLevelVerifyConfig = VerifyNoLinesAtOrAbove(LogLevel.WARN),
      ),
  )
