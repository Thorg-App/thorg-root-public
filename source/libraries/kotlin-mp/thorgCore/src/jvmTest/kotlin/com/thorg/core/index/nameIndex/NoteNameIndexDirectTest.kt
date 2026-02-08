package com.thorg.core.index.nameIndex

import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.thorg.core.index.nameIndex.impl.NameIndexTestFixture
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe

/**
 * Direct testing of [NoteNameIndex] using AsgardDescribeSpec and NewNoteFactory.
 * Focuses on testing the [NameIndexUpdateResult] returned by updateIndexWithNotes
 * without kernel dependencies.
 */
class NoteNameIndexDirectTest :
  AsgardDescribeSpec({

    describe(NoteNameIndexDirectTest::class.simpleName!!) {

      val fixture = NameIndexTestFixture(outFactory)
      val noteNameIndex = fixture.noteNameIndex

      describe("Stub Addition Result Testing") {

        describe("GIVEN empty index (no parent note exists)") {

          describe("WHEN adding 'addition-result-test.stub-1.stub-2.leaf' via updateIndexWithNotes") {
            val leafNote = fixture.makeNote("addition-result-test.stub-1.stub-2.leaf")

            val result =
              noteNameIndex.updateIndexWithNotes(
                addedOrModifiedNotes = listOf(leafNote),
                deletedNotePaths = emptyList(),
              )

            it(
              "THEN result should contain 'addition-result-test', 'addition-result-test.stub-1' and 'addition-result-test.stub-1.stub-2' in AddedStubs",
            ) {
              result.stubChanges.addedStubs shouldHaveSize 3

              val addedStubNames = result.stubChanges.addedStubs.map { it.noteNameLowercase }
              addedStubNames shouldContain "addition-result-test"
              addedStubNames shouldContain "addition-result-test.stub-1"
              addedStubNames shouldContain "addition-result-test.stub-1.stub-2"

              // Verify they are actually stubs
              result.stubChanges.addedStubs.forEach {
                it.note.isStub shouldBe true
              }
            }

            it("THEN result should have empty DeletedStubs") {
              result.stubChanges.deletedStubs.shouldBeEmpty()
            }
          }
        }
      }

      describe("Stub Deletion Result Testing") {

        describe("GIVEN deep hierarchy with 'deletion-result-test.stub-1.stub-2.stub-3.leaf'") {
          val rootNote = fixture.makeNote("deletion-result-test")
          val leafNote = fixture.makeNote("deletion-result-test.stub-1.stub-2.stub-3.leaf")

          val setupResult =
            noteNameIndex.updateIndexWithNotes(
              addedOrModifiedNotes = listOf(leafNote, rootNote),
              deletedNotePaths = emptyList(),
            )

          val stub1Id =
            setupResult.stubChanges.addedStubs
              .find { it.noteNameLowercase == "deletion-result-test.stub-1" }!!
              .id
          val stub2Id =
            setupResult.stubChanges.addedStubs
              .find { it.noteNameLowercase == "deletion-result-test.stub-1.stub-2" }!!
              .id
          val stub3Id =
            setupResult.stubChanges.addedStubs
              .find { it.noteNameLowercase == "deletion-result-test.stub-1.stub-2.stub-3" }!!
              .id

          describe("WHEN deleting 'deletion-result-test.stub-1.stub-2.stub-3.leaf' via updateIndexWithNotes") {
            val result =
              noteNameIndex.updateIndexWithNotes(
                addedOrModifiedNotes = emptyList(),
                deletedNotePaths = listOf(leafNote.filePath),
              )

            it(
              "THEN result should contain 'deletion-result-test.stub-1', 'deletion-result-test.stub-1.stub-2', 'deletion-result-test.stub-1.stub-2.stub-3' in DeletedStubs",
            ) {
              result.stubChanges.deletedStubs shouldHaveSize 3

              val deletedStubIds = result.stubChanges.deletedStubs.map { it.id }
              val deletedStubNames = result.stubChanges.deletedStubs.map { it.noteNameLowercase }

              deletedStubIds shouldContain stub1Id
              deletedStubIds shouldContain stub2Id
              deletedStubIds shouldContain stub3Id

              deletedStubNames shouldContain "deletion-result-test.stub-1"
              deletedStubNames shouldContain "deletion-result-test.stub-1.stub-2"
              deletedStubNames shouldContain "deletion-result-test.stub-1.stub-2.stub-3"
            }

            it("THEN result should have empty AddedStubs") {
              result.stubChanges.addedStubs.shouldBeEmpty()
            }
          }
        }

        describe("GIVEN hierarchy with 'replacement-test.stub-1.stub-2.leaf'") {
          val rootNote = fixture.makeNote("replacement-test")
          val leafNote = fixture.makeNote("replacement-test.stub-1.stub-2.leaf")

          val setupResult =
            noteNameIndex.updateIndexWithNotes(
              addedOrModifiedNotes = listOf(leafNote, rootNote),
              deletedNotePaths = emptyList(),
            )

          val stub1Id =
            setupResult.stubChanges.addedStubs
              .find { it.noteNameLowercase == "replacement-test.stub-1" }!!
              .id
          val stub2Id =
            setupResult.stubChanges.addedStubs
              .find { it.noteNameLowercase == "replacement-test.stub-1.stub-2" }!!
              .id

          describe("WHEN adding a real note at 'replacement-test.stub-1.stub-2'") {
            val replacementNote = fixture.makeNote("replacement-test.stub-1.stub-2")

            val result =
              noteNameIndex.updateIndexWithNotes(
                addedOrModifiedNotes = listOf(replacementNote),
                deletedNotePaths = listOf(),
              )

            it("THEN result should contain 'replacement-test.stub-1.stub-2' DeletedStubs") {
              result.stubChanges.deletedStubs shouldHaveSize 1

              val deletedStubIds = result.stubChanges.deletedStubs.map { it.id }
              val deletedStubNames = result.stubChanges.deletedStubs.map { it.noteNameLowercase }

              deletedStubIds shouldContain stub2Id
              deletedStubNames shouldContain "replacement-test.stub-1.stub-2"
            }

            it("THEN result should have empty AddedStubs") {
              result.stubChanges.addedStubs.shouldBeEmpty()
            }
          }
        }
      }

      describe("Edge Cases Result Testing") {

        describe("WHEN updating real notes with no stub changes") {
          val rootNote = fixture.makeNote("edge-case-test")
          val realNote = fixture.makeNote("edge-case-test.real-note")

          val result =
            noteNameIndex.updateIndexWithNotes(
              addedOrModifiedNotes = listOf(realNote, rootNote),
              deletedNotePaths = emptyList(),
            )

          it("THEN result should have empty AddedStubs") {
            result.stubChanges.addedStubs.shouldBeEmpty()
          }

          it("THEN result should have empty DeletedStubs") {
            result.stubChanges.deletedStubs.shouldBeEmpty()
          }
        }
      }
    }
  })
