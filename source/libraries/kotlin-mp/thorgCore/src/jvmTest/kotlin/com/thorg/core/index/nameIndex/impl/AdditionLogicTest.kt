package com.thorg.core.index.nameIndex.impl

import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe

/**
 * Unit tests for [AdditionLogic] -- the logic that adds new notes to the name index
 * and creates stubs for missing ancestors in the hierarchy.
 */
class AdditionLogicTest :
  AsgardDescribeSpec({

    describe("AdditionLogic") {

      describe("GIVEN a single top-level note") {

        describe("WHEN addNewNotes is called") {
          val fixture = NameIndexTestFixture(outFactory)
          val topLevelNote = fixture.makeNote("toplevel")

          val addedStubs = fixture.additionLogic.addNewNotes(listOf(topLevelNote))

          it("THEN the note is added to the direct index") {
            val directEntries = fixture.directIndexFor("toplevel")
            directEntries.shouldNotBeNull()
            directEntries shouldHaveSize 1
            directEntries[0].noteNameLowercase shouldBe "toplevel"
          }

          it("THEN no stubs are created") {
            addedStubs.shouldBeEmpty()
          }

          it("THEN no children index entries exist") {
            fixture.childrenIndexFor("toplevel").shouldBeNull()
          }
        }
      }

      describe("GIVEN note a.b.c with only ancestor a existing") {

        describe("WHEN addNewNotes is called with both a and a.b.c") {
          val fixture = NameIndexTestFixture(outFactory)
          val noteA = fixture.makeNote("a")
          val noteABC = fixture.makeNote("a.b.c")

          // Add a first, then a.b.c -- AdditionLogic expects real notes already in direct index
          fixture.additionLogic.addNewNotes(listOf(noteA))
          val addedStubs = fixture.additionLogic.addNewNotes(listOf(noteABC))

          it("THEN a stub is created for a.b") {
            val stubNames = addedStubs.map { it.noteNameLowercase }
            stubNames shouldContain "a.b"
          }

          it("THEN the stub count is exactly 1") {
            addedStubs shouldHaveSize 1
          }

          it("THEN the created stub is actually a stub") {
            addedStubs.forEach { stub ->
              stub.note.isStub shouldBe true
            }
          }

          it("THEN a.b exists in the direct index") {
            val directEntries = fixture.directIndexFor("a.b")
            directEntries.shouldNotBeNull()
            directEntries shouldHaveSize 1
            directEntries[0].isStub shouldBe true
          }
        }
      }

      describe("GIVEN note a.b.c with a.b existing as a real note") {

        describe("WHEN addNewNotes is called") {
          val fixture = NameIndexTestFixture(outFactory)
          val noteA = fixture.makeNote("a")
          val noteAB = fixture.makeNote("a.b")
          val noteABC = fixture.makeNote("a.b.c")

          // Add both ancestors first
          fixture.additionLogic.addNewNotes(listOf(noteA, noteAB))
          val addedStubs = fixture.additionLogic.addNewNotes(listOf(noteABC))

          it("THEN no stubs are created") {
            addedStubs.shouldBeEmpty()
          }

          it("THEN a.b remains a real note in the direct index") {
            val directEntries = fixture.directIndexFor("a.b")
            directEntries.shouldNotBeNull()
            directEntries[0].isStub shouldBe false
          }
        }
      }

      describe("GIVEN note a.b.c.d with only ancestor a existing") {

        describe("WHEN addNewNotes is called with a and a.b.c.d") {
          val fixture = NameIndexTestFixture(outFactory)
          val noteA = fixture.makeNote("a")
          val noteABCD = fixture.makeNote("a.b.c.d")

          fixture.additionLogic.addNewNotes(listOf(noteA))
          val addedStubs = fixture.additionLogic.addNewNotes(listOf(noteABCD))

          it("THEN a stub is created for a.b") {
            val stubNames = addedStubs.map { it.noteNameLowercase }
            stubNames shouldContain "a.b"
          }

          it("THEN a stub is created for a.b.c") {
            val stubNames = addedStubs.map { it.noteNameLowercase }
            stubNames shouldContain "a.b.c"
          }

          it("THEN exactly 2 stubs are created") {
            addedStubs shouldHaveSize 2
          }

          it("THEN a.b is in the direct index as a stub") {
            val directEntries = fixture.directIndexFor("a.b")
            directEntries.shouldNotBeNull()
            directEntries[0].isStub shouldBe true
          }

          it("THEN a.b.c is in the direct index as a stub") {
            val directEntries = fixture.directIndexFor("a.b.c")
            directEntries.shouldNotBeNull()
            directEntries[0].isStub shouldBe true
          }
        }
      }

      describe("GIVEN added notes with parent-child relationships") {

        describe("WHEN checking the children index after adding a and a.child") {
          val fixture = NameIndexTestFixture(outFactory)
          val noteA = fixture.makeNote("a")
          val noteAChild = fixture.makeNote("a.child")

          fixture.additionLogic.addNewNotes(listOf(noteA, noteAChild))

          it("THEN a.child is registered as a child of a") {
            val children = fixture.childrenIndexFor("a")
            children.shouldNotBeNull()
            children shouldHaveSize 1
            children[0].noteNameLowercase shouldBe "a.child"
          }
        }

        describe("WHEN checking children after adding a, a.b (stub), a.b.c") {
          val fixture = NameIndexTestFixture(outFactory)
          val noteA = fixture.makeNote("a")
          val noteABC = fixture.makeNote("a.b.c")

          fixture.additionLogic.addNewNotes(listOf(noteA))
          fixture.additionLogic.addNewNotes(listOf(noteABC))

          it("THEN a.b (stub) is registered as child of a") {
            val childrenOfA = fixture.childrenIndexFor("a")
            childrenOfA.shouldNotBeNull()
            val childNames = childrenOfA.map { it.noteNameLowercase }
            childNames shouldContain "a.b"
          }

          it("THEN a.b.c is registered as child of a.b") {
            val childrenOfAB = fixture.childrenIndexFor("a.b")
            childrenOfAB.shouldNotBeNull()
            val childNames = childrenOfAB.map { it.noteNameLowercase }
            childNames shouldContain "a.b.c"
          }
        }
      }
    }
  })
