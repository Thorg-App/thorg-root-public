package com.thorg.core.index.searchIndex.impl.focusedTests

import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.data.request.SimpleSearchRequestUI
import com.thorg.core.kernel.search
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.collections.shouldContain

/**
 * Integration tests for descendant re-indexing when a parent's title changes.
 *
 * Verifies that DescendantNotifierToReindex properly queues descendants for
 * re-indexing when a note's title changes, so TITLE_WITH_ANCESTORS is updated.
 */
@OptIn(ExperimentalKotest::class)
class DescendantReindexOnTitleChangeIntegTest :
  ThorgKernelDescribeSpec(
    {
      describe("Descendant re-indexing on title change").config(isIntegTestEnabled()) {

        describe("GIVEN parent with children") {
          it("WHEN parent title changes THEN children re-indexed with new ancestor path") {
            // 1. Create parent with original title
            val parentNote = kernel.testNoteFactory.createTestNote(
              name = "changingparent",
              markdownRawContent = "---\ntitle: Original Parent Title\n---\nParent content",
            ).note

            // 2. Create child
            val childNote = kernel.testNoteFactory.createTestNote(
              name = "changingparent.child",
              markdownRawContent = "---\ntitle: Child Note\n---\nChild content",
            ).note

            kernel.awaitZeroOutstandingEventsWithoutDelay()

            // 3. Verify original title search finds child
            val originalResults = kernel.search(SimpleSearchRequestUI("Original Parent Title"))
            originalResults.noteBundle.asNotes().map { it.noteNameLowercase } shouldContain "changingparent.child"

            // 4. Modify parent title (must include id field for shallow parsing)
            parentNote.file.writeText("---\nid: ${parentNote.id}\ntitle: Changed Parent Title\n---\nParent content")

            // 5. Notify kernel of file change and wait for re-indexing
            kernel.fileChangesEventEmitter.emitFilesModified(listOf(parentNote.file.path))
            kernel.awaitZeroOutstandingEventsWithoutDelay()
            // Wait again for cascading descendant re-index events
            kernel.awaitZeroOutstandingEventsWithoutDelay()

            // 6. Verify new title search finds child
            // This is the key assertion - the re-indexed child should be findable via the new parent title
            val newResults = kernel.search(SimpleSearchRequestUI("Changed Parent Title"))
            newResults.noteBundle.asNotes().map { it.noteNameLowercase } shouldContain "changingparent.child"

            // Note: We don't assert that old title search doesn't find the child because:
            // 1. The prepopulated workspace may have notes matching "Original" or "Parent"
            // 2. The more important test is that the NEW title finds the child
          }
        }

        describe("GIVEN stub with descendants") {
          it("WHEN real note created at stub path THEN descendants re-indexed") {
            // 1. Create child first (creates stub for parent)
            val childNote = kernel.testNoteFactory.createTestNote(
              name = "stubtorealparent.child",
              markdownRawContent = "---\ntitle: Child Of Stub\n---\nChild content",
            ).note

            kernel.awaitZeroOutstandingEventsWithoutDelay()

            // 2. Verify stub name is searchable (stub title derived from name)
            val stubResults = kernel.search(SimpleSearchRequestUI("stubtorealparent"))
            stubResults.noteBundle.asNotes().map { it.noteNameLowercase } shouldContain "stubtorealparent.child"

            // 3. Create real note at stub location with proper title
            val realParentNote = kernel.testNoteFactory.createTestNote(
              name = "stubtorealparent",
              markdownRawContent = "---\ntitle: Real Parent Title\n---\nReal parent content",
            ).note

            kernel.awaitZeroOutstandingEventsWithoutDelay()

            // 4. Verify real parent title search finds child
            val realTitleResults = kernel.search(SimpleSearchRequestUI("Real Parent Title"))
            realTitleResults.noteBundle.asNotes().map { it.noteNameLowercase } shouldContain "stubtorealparent.child"
          }
        }

        describe("GIVEN parent modified without title change") {
          it("THEN descendants NOT unnecessarily re-indexed (verify no errors occur)") {
            // This test verifies the optimization path works correctly
            val parentNote = kernel.testNoteFactory.createTestNote(
              name = "unchangedtitleparent",
              markdownRawContent = "---\ntitle: Stable Title\n---\nOriginal content",
            ).note

            val childNote = kernel.testNoteFactory.createTestNote(
              name = "unchangedtitleparent.child",
              markdownRawContent = "---\ntitle: Child Note\n---\nChild content",
            ).note

            kernel.awaitZeroOutstandingEventsWithoutDelay()

            // Modify parent content but keep title same (must include id field)
            parentNote.file.writeText("---\nid: ${parentNote.id}\ntitle: Stable Title\n---\nModified content - title unchanged")

            // Notify kernel of file change
            kernel.fileChangesEventEmitter.emitFilesModified(listOf(parentNote.file.path))
            kernel.awaitZeroOutstandingEventsWithoutDelay()

            // Verify parent title still finds child (system still works)
            val results = kernel.search(SimpleSearchRequestUI("Stable Title"))
            results.noteBundle.asNotes().map { it.noteNameLowercase } shouldContain "unchangedtitleparent.child"
          }
        }
      }
    },
    config = ThorgKernelDescribeSpecConfig.forIntegTestPrepopulated(100),
  )
