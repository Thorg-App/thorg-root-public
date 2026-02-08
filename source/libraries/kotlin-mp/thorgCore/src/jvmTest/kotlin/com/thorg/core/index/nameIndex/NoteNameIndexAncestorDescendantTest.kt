package com.thorg.core.index.nameIndex

import com.asgard.core.out.LogLevel
import com.asgard.testTools.describe_spec.AfterTestLogLevelVerifyConfig.VerifyNoLinesAtOrAbove
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.describe_spec.AsgardDescribeSpecConfig
import com.thorg.core.data.core.FakeNote
import com.thorg.core.data.core.NoteSupportProvidersWithoutNameIndex
import com.thorg.core.index.nameIndex.impl.NoteNameIndexImpl
import com.thorg.testsetup.extensions.mock
import com.thorg.testsetup.mocks.FakeVault
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe

/**
 * Unit tests for NoteNameIndex.ancestorsAndMe() and NoteNameIndex.descendantsOf() methods.
 */
class NoteNameIndexAncestorDescendantTest :
  AsgardDescribeSpec(
    {
      val fakeVault = FakeVault()

      fun mockNote(noteNameOriginalCase: String, isStub: Boolean = false) =
        FakeNote(
          noteNameOriginalCase,
          fakeVault,
          isStub,
        )

      fun createIndex(): NoteNameIndexImpl =
        NoteNameIndexImpl.standard(
          outFactory,
          NoteSupportProvidersWithoutNameIndex.mock(true),
        )

      describe("ancestorsAndMe") {

        describe("GIVEN a single root note (no ancestors)") {
          val index = createIndex()
          val rootNote = mockNote("rootNote")
          index.updateIndexWithNotes(listOf(rootNote))

          it("THEN ancestorsAndMe returns only self") {
            val ancestors = index.ancestorsAndMe(rootNote)

            ancestors shouldHaveSize 1
            ancestors[0].noteNameLowercase shouldBe "rootnote"
          }
        }

        describe("GIVEN a 2-level hierarchy (parent.child)") {
          val index = createIndex()
          val parent = mockNote("parent")
          val child = mockNote("parent.child")
          index.updateIndexWithNotes(listOf(parent, child))

          it("THEN ancestorsAndMe of child returns [parent, child]") {
            val ancestors = index.ancestorsAndMe(child)

            ancestors shouldHaveSize 2
            ancestors[0].noteNameLowercase shouldBe "parent"
            ancestors[1].noteNameLowercase shouldBe "parent.child"
          }

          it("THEN ancestorsAndMe of parent returns [parent]") {
            val ancestors = index.ancestorsAndMe(parent)

            ancestors shouldHaveSize 1
            ancestors[0].noteNameLowercase shouldBe "parent"
          }
        }

        describe("GIVEN a 3-level hierarchy (grandparent.parent.child)") {
          val index = createIndex()
          val grandparent = mockNote("grandparent")
          val parent = mockNote("grandparent.parent")
          val child = mockNote("grandparent.parent.child")
          index.updateIndexWithNotes(listOf(grandparent, parent, child))

          it("THEN ancestorsAndMe of child returns [grandparent, parent, child] in root-first order") {
            val ancestors = index.ancestorsAndMe(child)

            ancestors shouldHaveSize 3
            ancestors.map { it.noteNameLowercase } shouldContainExactly listOf(
              "grandparent",
              "grandparent.parent",
              "grandparent.parent.child",
            )
          }
        }

        describe("GIVEN a hierarchy with stub ancestor (stub parent, real child)") {
          val index = createIndex()
          // parent.child where parent does not exist as real note
          val child = mockNote("stubparent.child")
          index.updateIndexWithNotes(listOf(child))

          it("THEN ancestorsAndMe includes stub ancestor") {
            val ancestors = index.ancestorsAndMe(child)

            ancestors shouldHaveSize 2
            ancestors[0].noteNameLowercase shouldBe "stubparent"
            ancestors[0].isStub shouldBe true
            ancestors[1].noteNameLowercase shouldBe "stubparent.child"
            ancestors[1].isStub shouldBe false
          }
        }
      }

      describe("descendantsOf") {

        describe("GIVEN a childless note") {
          val index = createIndex()
          val leafNote = mockNote("leaf")
          index.updateIndexWithNotes(listOf(leafNote))

          it("THEN descendantsOf returns empty list") {
            val descendants = index.descendantsOf(leafNote)

            descendants.shouldBeEmpty()
          }
        }

        describe("GIVEN a parent with one child") {
          val index = createIndex()
          val parent = mockNote("parent")
          val child = mockNote("parent.child")
          index.updateIndexWithNotes(listOf(parent, child))

          it("THEN descendantsOf parent returns [child]") {
            val descendants = index.descendantsOf(parent)

            descendants shouldHaveSize 1
            descendants[0].noteNameLowercase shouldBe "parent.child"
          }

          it("THEN descendantsOf child returns empty (excludes self)") {
            val descendants = index.descendantsOf(child)

            descendants.shouldBeEmpty()
          }
        }

        describe("GIVEN a 3-level hierarchy") {
          val index = createIndex()
          val grandparent = mockNote("gp")
          val parent = mockNote("gp.parent")
          val child = mockNote("gp.parent.child")
          index.updateIndexWithNotes(listOf(grandparent, parent, child))

          it("THEN descendantsOf grandparent returns all descendants") {
            val descendants = index.descendantsOf(grandparent)

            descendants shouldHaveSize 2
            descendants.map { it.noteNameLowercase }.toSet() shouldBe setOf(
              "gp.parent",
              "gp.parent.child",
            )
          }

          it("THEN descendantsOf parent returns only child") {
            val descendants = index.descendantsOf(parent)

            descendants shouldHaveSize 1
            descendants[0].noteNameLowercase shouldBe "gp.parent.child"
          }
        }

        describe("GIVEN a branching hierarchy (parent with multiple children)") {
          val index = createIndex()
          val parent = mockNote("parent")
          val child1 = mockNote("parent.child1")
          val child2 = mockNote("parent.child2")
          val grandchild = mockNote("parent.child1.grandchild")
          index.updateIndexWithNotes(listOf(parent, child1, child2, grandchild))

          it("THEN descendantsOf parent returns all descendants") {
            val descendants = index.descendantsOf(parent)

            descendants shouldHaveSize 3
            descendants.map { it.noteNameLowercase }.toSet() shouldBe setOf(
              "parent.child1",
              "parent.child2",
              "parent.child1.grandchild",
            )
          }
        }
      }
    },
    AsgardDescribeSpecConfig(
      afterTestLogLevelVerifyConfig = VerifyNoLinesAtOrAbove(LogLevel.WARN),
    ),
  )
