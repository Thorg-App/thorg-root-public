package com.thorg.core.index.searchIndex.impl.focusedTests

import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.data.request.SimpleSearchRequestUI
import com.thorg.core.data.shouldHaveNoteNames
import com.thorg.core.data.shouldHaveSize
import com.thorg.core.data.shouldNotHaveNoteNames
import com.thorg.core.kernel.search
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import io.kotest.assertions.withClue
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.collections.shouldHaveSize

/**
 * In this test we will focus on
 *
 * [CommonRetrieveRequest.inSubtreeNameFilter](thorg://notes/seugcbwy1w89rxypnnhmblg)
 * For search requests, (We aren't testing lookup requests here).
 *
 * We will want to setup a workspace that allows us to make sure notes are
 * being filtered out based on prefix passed.
 *
 * We will sanity assert that without prefix extra notes show up, while
 * with prefix those (same query otherwise notes do not show up). */
@OptIn(ExperimentalKotest::class)
class SearchInSubtreeNameFilterIntegTest :
  ThorgKernelDescribeSpec(
    {
      val out = outFactory.getOutForClass(SearchInSubtreeNameFilterIntegTest::class)

      describe("GIVEN workspace with pre set notes").config(enabledIf = { isIntegTestEnabled() }) {

        setupWorkspace()

        describe("when searching with 'tech' query string") {

          val searchString = "tech"

          it("returns only notes within specified hierarchy when inSubtreeNameFilter is set") {
            val reply =
              kernel.search(
                SimpleSearchRequestUI(
                  searchString = searchString,
                  inSubtreeNameFilter = "project.documentation",
                ),
              )

            // Should only return notes under project.documentation hierarchy
            reply shouldHaveNoteNames
              listOf(
                "project.documentation.tech-overview",
                "project.documentation.tech-stack",
              )

            withClue("Note that starts with hierarchy name but is not in the hierarchy should not be returned") {
              reply shouldNotHaveNoteNames
                listOf(
                  "project.documentationTechOverview",
                )
            }

            reply shouldHaveSize 2
          }

          it("returns all matching notes across all hierarchies when no inSubtreeNameFilter is set") {
            val reply =
              kernel.search(
                SimpleSearchRequestUI(
                  searchString = searchString,
                ),
              )

            reply shouldHaveNoteNames
              listOf(
                "project.documentation.tech-overview",
                "project.documentation.tech-stack",
                "documentation.different-prefix-tech",
                "research.tech-trends",
              )
          }

          it("returns only notes from research hierarchy when inSubtreeNameFilter='research'") {
            val reply =
              kernel.search(
                SimpleSearchRequestUI(
                  searchString = "tech",
                  inSubtreeNameFilter = "research",
                ),
              )

            // Should only return notes under research hierarchy
            reply shouldHaveNoteNames
              listOf(
                "research.tech-trends",
              )
            reply shouldHaveSize 1
          }

          it("returns empty results when inSubtreeNameFilter points to non-existent hierarchy") {
            val reply =
              kernel.search(
                SimpleSearchRequestUI(
                  searchString = "tech",
                  inSubtreeNameFilter = "nonexistent.prefix",
                ),
              )

            // Should return no results
            reply.noteBundle.asNotes() shouldHaveSize 0
          }

          it("returns all notes under hierarchy when searchString is empty but inSubtreeNameFilter is set") {
            val reply =
              kernel.search(
                SimpleSearchRequestUI(
                  searchString = "",
                  inSubtreeNameFilter = "project.documentation",
                ),
              )

            // Should return all notes under project.documentation hierarchy
            reply shouldHaveNoteNames
              listOf(
                "project.documentation",
                "project.documentation.tech-overview",
                "project.documentation.tech-stack",
                "project.documentation.api-guide",
              )
            reply shouldHaveSize 4
          }

          it("returns all notes under hierarchy when searchString is single space but inSubtreeNameFilter is set") {
            val reply =
              kernel.search(
                SimpleSearchRequestUI(
                  searchString = " ",
                  inSubtreeNameFilter = "project.documentation",
                ),
              )

            // Should return all notes under project.documentation hierarchy
            reply shouldHaveNoteNames
              listOf(
                "project.documentation",
                "project.documentation.tech-overview",
                "project.documentation.tech-stack",
                "project.documentation.api-guide",
              )
            reply shouldHaveSize 4
          }
        }

        describe("when inSubtreeNameFilter matches middle segment of note path") {

          it("returns only notes that start with the hierarchy filter, not notes containing it in middle") {

            val reply =
              kernel.search(
                SimpleSearchRequestUI(
                  searchString = "tech",
                  inSubtreeNameFilter = "documentation",
                ),
              )

            reply shouldHaveNoteNames
              listOf(
                "documentation.different-prefix-tech",
              )

            reply shouldNotHaveNoteNames
              listOf(
                "project.documentation.tech-overview",
                "project.documentation.tech-stack",
              )
          }
        }

        describe("when searching for note that exactly matches the inSubtreeNameFilter") {
          val reply =
            kernel.search(
              SimpleSearchRequestUI(
                searchString = "documentation",
                inSubtreeNameFilter = "project.documentation",
              ),
            )

          it("returns the parent note itself when it matches search criteria") {
            reply shouldHaveNoteNames
              listOf(
                "project.documentation",
              )
          }

          it("also returns child notes of the matching parent") {
            reply shouldHaveNoteNames
              listOf(
                "project.documentation.tech-overview",
                "project.documentation.tech-stack",
                "project.documentation.api-guide",
              )
          }
        }

        describe("when searching note content with inSubtreeNameFilter") {

          it("returns notes that match both content search and hierarchy filter") {
            val reply =
              kernel.search(
                SimpleSearchRequestUI(
                  searchString = "coffee",
                  inSubtreeNameFilter = "daily",
                ),
              )

            // Should find the daily note that contains 'coffee' in content
            reply shouldHaveNoteNames
              listOf(
                "daily.2024.01.15",
              )
            reply shouldHaveSize 1
          }

          it("returns all notes matching content search when no hierarchy filter is set") {
            val reply =
              kernel.search(
                SimpleSearchRequestUI(
                  searchString = "coffee",
                ),
              )

            // Should find the daily note that contains 'coffee' in content
            reply shouldHaveNoteNames
              listOf(
                "daily.2024.01.15",
              )
            reply shouldHaveSize 1
          }

          it("returns empty when hierarchy filter excludes all notes containing search term") {
            val reply =
              kernel.search(
                SimpleSearchRequestUI(
                  searchString = "coffee",
                  inSubtreeNameFilter = "project.documentation",
                ),
              )

            // Should return no results as no project.documentation notes contain 'coffee'
            reply.noteBundle.asNotes() shouldHaveSize 0
          }
        }
      }
    },
    config = ThorgKernelDescribeSpecConfig.forIntegTest(),
  )

private suspend fun ThorgKernelDescribeSpec.setupWorkspace() {
  val vault = kernel.workspace().getVaults().first()

  kernel.testNoteFactory.createTestNote(
    name = "project.documentation.tech-overview",
    vault = vault,
  )

  kernel.testNoteFactory.createTestNote(
    name = "project.documentationTechOverview",
    vault = vault,
  )

  kernel.testNoteFactory.createTestNote(
    name = "project.documentation",
    vault = vault,
  )

  kernel.testNoteFactory.createTestNote(
    name = "project.documentation.tech-stack",
    vault = vault,
  )

  kernel.testNoteFactory.createTestNote(
    name = "project.documentation.api-guide",
    vault = vault,
  )

  kernel.testNoteFactory.createTestNote(
    name = "documentation.different-prefix-tech",
    vault = vault,
  )

  kernel.testNoteFactory.createTestNote(
    name = "daily.2024.01.15",
    markdownRawContent = "Went and got some coffee in the morning.",
    vault = vault,
  )

  kernel.testNoteFactory.createTestNote(
    name = "research.tech-trends",
    vault = vault,
  )

  kernel.testNoteFactory.createTestNote(
    name = "overview",
    vault = vault,
  )

  // Wait for all notes to be indexed
  kernel.awaitZeroOutstandingEventsWithoutDelay()
}
