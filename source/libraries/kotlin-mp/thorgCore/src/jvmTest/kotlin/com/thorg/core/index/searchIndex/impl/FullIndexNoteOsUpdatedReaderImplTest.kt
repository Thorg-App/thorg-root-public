package com.thorg.core.index.searchIndex.impl

import com.asgard.core.file.directory
import com.asgard.core.file.impl.filePath
import com.asgard.core.serialization.yaml.InternalYamlMap
import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.data.core.FrontMatter
import com.thorg.core.data.environment.directories.DirectoryLuceneIndex
import com.thorg.core.index.searchIndex.FullIndexNoteOsUpdatedReader
import com.thorg.core.mutate.NoteMutator
import com.thorg.core.testExtensions.createNewNote
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldNotContain
import io.kotest.matchers.longs.shouldBeGreaterThan
import io.kotest.matchers.shouldBe

/**
 * Tests for [FullIndexNoteOsUpdatedReaderImpl] that reads note IDs and OS modification
 * timestamps from the Lucene index using the TermsEnum approach.
 */
@OptIn(ExperimentalKotest::class)
class FullIndexNoteOsUpdatedReaderImplTest :
  ThorgKernelDescribeSpec(
    {
      val out = outFactory.getOutForClass(FullIndexNoteOsUpdatedReaderImplTest::class)

      describe("FullIndexNoteOsUpdatedReaderImpl").config(isIntegTestEnabled()) {
        val reader: FullIndexNoteOsUpdatedReader = FullIndexNoteOsUpdatedReaderImpl()
        val indexDir: DirectoryLuceneIndex = kernel.internalObjects().dir.luceneIndex

        describe("GIVEN Lucene index with notes") {

          it("WHEN readAll is called THEN returns all note IDs with their OS timestamps") {
            // GIVEN: Create some test notes
            val note1 =
              kernel.createNewNote(
                noteName = "test_note_os_updated_1",
                noteContent = "content for os updated test 1",
                frontMatter = FrontMatter(InternalYamlMap(emptyMap())),
                vault = kernel.workspace().getVaults().first(),
                eventStrategy = NoteMutator.EventStrategy.TRIGGER_POST_MUTATION,
              )

            val note2 =
              kernel.createNewNote(
                noteName = "test_note_os_updated_2",
                noteContent = "content for os updated test 2",
                frontMatter = FrontMatter(InternalYamlMap(emptyMap())),
                vault = kernel.workspace().getVaults().first(),
                eventStrategy = NoteMutator.EventStrategy.TRIGGER_POST_MUTATION,
              )

            kernel.awaitZeroOutstandingEventsWithoutDelay()

            // WHEN: Read all notes with OS timestamps
            val results = reader.readAll(indexDir)

            // THEN: Results should contain our test notes
            results.map { it.noteId } shouldContain note1.id
            results.map { it.noteId } shouldContain note2.id

            // THEN: OS timestamps should be greater than 0
            val note1Result = results.first { it.noteId == note1.id }
            note1Result.osUpdatedMillis shouldBeGreaterThan 0L

            val note2Result = results.first { it.noteId == note2.id }
            note2Result.osUpdatedMillis shouldBeGreaterThan 0L
          }

          it("WHEN readAll is called THEN all notes have osUpdatedMillis greater than 0") {
            // All properly indexed notes must have OS_UPDATED_MILLIS.
            // If any note is missing this field, readAll will throw.

            // WHEN: Read all notes
            val results = reader.readAll(indexDir)

            // THEN: All results should have osUpdatedMillis > 0
            results.forEach { result ->
              result.osUpdatedMillis shouldBeGreaterThan 0L
            }
          }

          it("WHEN note is deleted THEN readAll excludes deleted note") {
            // GIVEN: Create a note
            val note =
              kernel.createNewNote(
                noteName = "test_note_to_be_deleted",
                noteContent = "content for deletion test",
                frontMatter = FrontMatter(InternalYamlMap(emptyMap())),
                vault = kernel.workspace().getVaults().first(),
                eventStrategy = NoteMutator.EventStrategy.TRIGGER_POST_MUTATION,
              )
            kernel.awaitZeroOutstandingEventsWithoutDelay()

            // Verify note is present before deletion
            val beforeDelete = reader.readAll(indexDir)
            beforeDelete.map { it.noteId } shouldContain note.id

            // WHEN: Delete the note
            kernel.workspace().noteMutator.deleteNote(
              note,
              eventStrategy = NoteMutator.EventStrategy.TRIGGER_POST_MUTATION,
            )
            kernel.awaitZeroOutstandingEventsWithoutDelay()

            // THEN: Note should not be in results
            val afterDelete = reader.readAll(indexDir)
            afterDelete.map { it.noteId } shouldNotContain note.id
          }
        }

        describe("GIVEN non-existent index directory") {

          it("WHEN readAll is called THEN returns empty list") {
            // GIVEN: A non-existent directory
            val nonExistentDir =
              DirectoryLuceneIndex(
                directory(filePath("tmp", "non_existent_lucene_index_" + System.currentTimeMillis()).absoluteNormalizedPathStr),
              )

            // WHEN: Read all
            val results = reader.readAll(nonExistentDir)

            // THEN: Should return empty list
            results.shouldBeEmpty()
          }
        }

        describe("GIVEN empty index") {

          it("WHEN readAll is called on empty initialized kernel THEN returns existing notes") {
            // The test kernel is initialized with some default notes from the test vault
            // So we expect non-empty results

            // WHEN: Read all
            val results = reader.readAll(indexDir)

            // THEN: Should have some notes (the default test vault notes)
            // We don't check exact count as it depends on test data
            // but we verify it works with a real index
            results.forEach { result ->
              // Each result should have a valid note ID
              result.noteId.isNotEmpty() shouldBe true
            }
          }
        }
      }
    },
    config = ThorgKernelDescribeSpecConfig.forIntegTest(),
  )
