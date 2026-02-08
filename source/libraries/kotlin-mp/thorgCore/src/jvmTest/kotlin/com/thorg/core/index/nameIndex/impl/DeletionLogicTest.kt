package com.thorg.core.index.nameIndex.impl

import com.asgard.core.out.LogLevel
import com.asgard.testTools.describe_spec.AfterTestLogLevelVerifyConfig.VerifyNoLinesAtOrAbove
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.describe_spec.AsgardDescribeSpecConfig
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe

/**
 * Unit tests for [DeletionLogic] -- the logic that removes notes from the name index,
 * recursively cleans up orphan stubs, and creates stubs when a parent with children is deleted.
 *
 * This is the most complex name index logic class (~300 lines) with recursive deletion,
 * stub management, and multiple branching paths.
 */
class DeletionLogicTest :
  AsgardDescribeSpec(
    {

      describe("DeletionLogic") {

        describe("GIVEN a top-level note with no children") {

          describe("WHEN depopulateNoteNameIndex is called") {
            val fixture = NameIndexTestFixture(outFactory)
            val topNote = fixture.makeNote("solo")

            // Populate via AdditionLogic first
            fixture.additionLogic.addNewNotes(listOf(topNote))

            val stubChanges = fixture.deletionLogic.depopulateNoteNameIndex(
              listOf(topNote.filePath),
            )

            it("THEN the note is removed from the direct index") {
              fixture.directIndexFor("solo").shouldBeNull()
            }

            it("THEN no stubs are added") {
              stubChanges.addedStubs.shouldBeEmpty()
            }

            it("THEN no stubs are deleted") {
              stubChanges.deletedStubs.shouldBeEmpty()
            }
          }
        }

        describe("GIVEN a non-top-level note whose parent is a stub with no other children") {

          describe("WHEN the leaf note is deleted") {
            val fixture = NameIndexTestFixture(outFactory)
            val noteA = fixture.makeNote("a")
            val noteABC = fixture.makeNote("a.b.c")

            // a exists, a.b is created as stub, a.b.c is real
            fixture.additionLogic.addNewNotes(listOf(noteA))
            fixture.additionLogic.addNewNotes(listOf(noteABC))

            // Verify stub a.b exists before deletion
            val stubAB = fixture.directIndexFor("a.b")
            stubAB.shouldNotBeNull()
            stubAB[0].isStub shouldBe true

            val stubChanges = fixture.deletionLogic.depopulateNoteNameIndex(
              listOf(noteABC.filePath),
            )

            it("THEN a.b.c is removed from the direct index") {
              fixture.directIndexFor("a.b.c").shouldBeNull()
            }

            it("THEN the stub parent a.b is also recursively deleted") {
              fixture.directIndexFor("a.b").shouldBeNull()
            }

            it("THEN the real ancestor a remains in the direct index") {
              val directA = fixture.directIndexFor("a")
              directA.shouldNotBeNull()
              directA shouldHaveSize 1
              directA[0].isStub shouldBe false
            }

            it("THEN deleted stubs include a.b") {
              val deletedNames = stubChanges.deletedStubs.map { it.noteNameLowercase }
              deletedNames shouldContain "a.b"
            }

            it("THEN no children remain for a") {
              fixture.childrenIndexFor("a").shouldBeNull()
            }
          }
        }

        describe("GIVEN a non-top-level note whose parent is a real note") {

          describe("WHEN the child note is deleted") {
            val fixture = NameIndexTestFixture(outFactory)
            val noteA = fixture.makeNote("a")
            val noteAChild = fixture.makeNote("a.child")

            fixture.additionLogic.addNewNotes(listOf(noteA, noteAChild))

            fixture.deletionLogic.depopulateNoteNameIndex(
              listOf(noteAChild.filePath),
            )

            it("THEN a.child is removed from the direct index") {
              fixture.directIndexFor("a.child").shouldBeNull()
            }

            it("THEN the real parent a is left alone in the direct index") {
              val directA = fixture.directIndexFor("a")
              directA.shouldNotBeNull()
              directA shouldHaveSize 1
              directA[0].isStub shouldBe false
            }

            it("THEN a has no children in the children index") {
              fixture.childrenIndexFor("a").shouldBeNull()
            }
          }
        }

        describe("GIVEN a note with children") {

          describe("WHEN the parent note is deleted") {
            val fixture = NameIndexTestFixture(outFactory)
            val noteA = fixture.makeNote("a")
            val noteAChild = fixture.makeNote("a.child")

            fixture.additionLogic.addNewNotes(listOf(noteA, noteAChild))

            val stubChanges = fixture.deletionLogic.depopulateNoteNameIndex(
              listOf(noteA.filePath),
            )

            it("THEN a stub is created in place of the deleted note") {
              val directA = fixture.directIndexFor("a")
              directA.shouldNotBeNull()
              directA shouldHaveSize 1
              directA[0].isStub shouldBe true
            }

            it("THEN the stub is reported in addedStubs") {
              stubChanges.addedStubs shouldHaveSize 1
              stubChanges.addedStubs[0].noteNameLowercase shouldBe "a"
            }

            it("THEN the child still exists in the direct index") {
              val directChild = fixture.directIndexFor("a.child")
              directChild.shouldNotBeNull()
              directChild shouldHaveSize 1
            }
          }
        }

        describe("GIVEN a note with children and a name alternate (same name in another vault or casing)") {

          describe("WHEN one of the name alternates is deleted") {
            val fixture = NameIndexTestFixture(outFactory)
            val noteA1 = fixture.makeNote("a")
            val noteA2 = fixture.makeNote("A") // same lowercase name, different casing
            val noteAChild = fixture.makeNote("a.child")

            // Both a and A are added; a.child is added
            fixture.additionLogic.addNewNotes(listOf(noteA1, noteA2, noteAChild))

            val stubChanges = fixture.deletionLogic.depopulateNoteNameIndex(
              listOf(noteA1.filePath),
            )

            it("THEN no stub is created because there is still a real note alternate") {
              stubChanges.addedStubs.shouldBeEmpty()
            }

            it("THEN the remaining note is still in the direct index") {
              val directA = fixture.directIndexFor("a")
              directA.shouldNotBeNull()
              directA shouldHaveSize 1
              directA[0].isStub shouldBe false
            }
          }
        }

        describe("GIVEN a duplicate deletion event") {

          describe("WHEN depopulateNoteNameIndex is called for an already-deleted note") {
            val fixture = NameIndexTestFixture(outFactory)
            val noteA = fixture.makeNote("a")

            fixture.additionLogic.addNewNotes(listOf(noteA))

            // Delete once
            fixture.deletionLogic.depopulateNoteNameIndex(listOf(noteA.filePath))

            // Delete again (duplicate event)
            val stubChanges = fixture.deletionLogic.depopulateNoteNameIndex(
              listOf(noteA.filePath),
            )

            it("THEN no stubs are added") {
              stubChanges.addedStubs.shouldBeEmpty()
            }

            it("THEN no stubs are deleted") {
              stubChanges.deletedStubs.shouldBeEmpty()
            }

            it("THEN the direct index remains empty for that name") {
              fixture.directIndexFor("a").shouldBeNull()
            }
          }
        }

        describe("GIVEN deep hierarchy with multiple stub ancestors") {

          describe("WHEN the leaf note is deleted and all ancestors are stubs") {
            val fixture = NameIndexTestFixture(outFactory)
            val noteA = fixture.makeNote("a")
            val noteABCDE = fixture.makeNote("a.b.c.d.e")

            fixture.additionLogic.addNewNotes(listOf(noteA))
            fixture.additionLogic.addNewNotes(listOf(noteABCDE))

            val stubChanges = fixture.deletionLogic.depopulateNoteNameIndex(
              listOf(noteABCDE.filePath),
            )

            it("THEN stub a.b is recursively deleted") {
              fixture.directIndexFor("a.b").shouldBeNull()
            }

            it("THEN stub a.b.c is recursively deleted") {
              fixture.directIndexFor("a.b.c").shouldBeNull()
            }

            it("THEN stub a.b.c.d is recursively deleted") {
              fixture.directIndexFor("a.b.c.d").shouldBeNull()
            }

            it("THEN the real ancestor a remains") {
              val directA = fixture.directIndexFor("a")
              directA.shouldNotBeNull()
              directA[0].isStub shouldBe false
            }

            it("THEN deleted stubs include a.b") {
              val deletedNames = stubChanges.deletedStubs.map { it.noteNameLowercase }
              deletedNames shouldContain "a.b"
            }

            it("THEN deleted stubs include a.b.c") {
              val deletedNames = stubChanges.deletedStubs.map { it.noteNameLowercase }
              deletedNames shouldContain "a.b.c"
            }

            it("THEN deleted stubs include a.b.c.d") {
              val deletedNames = stubChanges.deletedStubs.map { it.noteNameLowercase }
              deletedNames shouldContain "a.b.c.d"
            }

            it("THEN exactly 3 stubs are deleted") {
              stubChanges.deletedStubs shouldHaveSize 3
            }
          }
        }
      }
    },
    config =
      AsgardDescribeSpecConfig(
        // DeletionLogic logs info-level messages for duplicate deletion events
        afterTestLogLevelVerifyConfig = VerifyNoLinesAtOrAbove(LogLevel.WARN),
      ),
  )
