package com.thorg.core.index.searchIndex.impl.focusedTests

import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.data.request.SimpleSearchRequestUI
import com.thorg.core.kernel.search
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import com.thorg.testsetup.extensions.shouldHaveNoteNames
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.collections.shouldContain

/**
 * Integration tests for searching notes by ancestor titles.
 *
 * Verifies that TITLE_WITH_ANCESTORS field enables searching notes
 * by any of their ancestor's titles.
 */
@OptIn(ExperimentalKotest::class)
class AncestorTitleSearchIntegTest :
  ThorgKernelDescribeSpec(
    {
      describe("Search by ancestor title").config(isIntegTestEnabled()) {

        describe("GIVEN 3-level hierarchy: grandparent.parent.child with distinct titles") {
          val grandparentNote = kernel.testNoteFactory.createTestNote(
            name = "grandparent",
            markdownRawContent = "---\ntitle: Grand Parent Title\n---\nGrandparent content",
          ).note

          val parentNote = kernel.testNoteFactory.createTestNote(
            name = "grandparent.parent",
            markdownRawContent = "---\ntitle: Parent Title\n---\nParent content",
          ).note

          val childNote = kernel.testNoteFactory.createTestNote(
            name = "grandparent.parent.child",
            markdownRawContent = "---\ntitle: Child Title\n---\nChild content",
          ).note

          kernel.awaitZeroOutstandingEventsWithoutDelay()

          it("WHEN searching grandparent title THEN should find child note") {
            val results = kernel.search(SimpleSearchRequestUI("Grand Parent Title"))

            results.noteBundle.asNotes().map { it.noteNameLowercase } shouldContain "grandparent.parent.child"
          }

          it("WHEN searching parent title THEN should find child note") {
            val results = kernel.search(SimpleSearchRequestUI("Parent Title"))

            results.noteBundle.asNotes().map { it.noteNameLowercase } shouldContain "grandparent.parent.child"
          }

          it("WHEN searching child title THEN should find child note") {
            val results = kernel.search(SimpleSearchRequestUI("Child Title"))

            results.noteBundle shouldHaveNoteNames listOf(childNote.noteNameOriginalCase)
          }
        }

        describe("GIVEN hierarchy with stub ancestor (no grandparent.md file)") {
          // Creating child without parent creates a stub for parent
          val childNote = kernel.testNoteFactory.createTestNote(
            name = "stubancestor.stubparent.realchild",
            markdownRawContent = "---\ntitle: Real Child Title\n---\nChild content",
          ).note

          kernel.awaitZeroOutstandingEventsWithoutDelay()

          it("WHEN searching stub ancestor name THEN should find child via TITLE_WITH_ANCESTORS") {
            // Stub titles are derived from note name segments
            val results = kernel.search(SimpleSearchRequestUI("stubancestor"))

            results.noteBundle.asNotes().map { it.noteNameLowercase } shouldContain "stubancestor.stubparent.realchild"
          }
        }

        describe("GIVEN multiple children with same ancestor") {
          val parentNote = kernel.testNoteFactory.createTestNote(
            name = "sharedparent",
            markdownRawContent = "---\ntitle: Shared Parent Title\n---\nParent content",
          ).note

          val child1 = kernel.testNoteFactory.createTestNote(
            name = "sharedparent.child1",
            markdownRawContent = "---\ntitle: First Child\n---\nContent",
          ).note

          val child2 = kernel.testNoteFactory.createTestNote(
            name = "sharedparent.child2",
            markdownRawContent = "---\ntitle: Second Child\n---\nContent",
          ).note

          kernel.awaitZeroOutstandingEventsWithoutDelay()

          it("WHEN searching ancestor title THEN should find all children") {
            val results = kernel.search(SimpleSearchRequestUI("Shared Parent Title"))

            // Verify at minimum the expected 3 notes are found (prepopulated workspace may add more)
            val noteNames = results.noteBundle.asNotes().map { it.noteNameLowercase }
            noteNames shouldContain "sharedparent"
            noteNames shouldContain "sharedparent.child1"
            noteNames shouldContain "sharedparent.child2"
          }
        }
      }
    },
    config = ThorgKernelDescribeSpecConfig.forIntegTestPrepopulated(100),
  )
