package com.thorg.core.search.autocomplete

import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.index.searchIndex.impl.SearchRequestConverterImpl
import com.thorg.core.index.searchIndex.impl.queryExecutor.SearchQueryExecutorImpl
import com.thorg.core.orchestration.config.SearchBoostConfig
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.ints.shouldBeLessThanOrEqual
import io.kotest.matchers.shouldBe

/**
 * Integration tests for [AutoCompletionSearcher].
 *
 * Tests verify:
 * - Search results contain matching notes (name and content)
 * - Max results limiting
 * - Empty query returns recently visited notes
 * - Graceful handling when no matches found
 */
@OptIn(ExperimentalKotest::class)
class AutoCompletionSearcherIntegTest :
  ThorgKernelDescribeSpec(
    {
      describe("AutoCompletionSearcher").config(enabledIf = { isIntegTestEnabled() }) {

        describe("GIVEN notes with various characteristics") {
          // Create notes that will match name lookup
          val noteKotlinBasics = kernel.testNoteFactory.createTestNote(
            name = "programming.kotlin.basics",
            markdownRawContent = "Introduction to Kotlin",
          ).note

          val noteKotlinAdvanced = kernel.testNoteFactory.createTestNote(
            name = "programming.kotlin.advanced",
            markdownRawContent = "Advanced Kotlin patterns",
          ).note

          // Create note that will only match content search
          val noteWithKotlinInContent = kernel.testNoteFactory.createTestNote(
            name = "programming.java.comparison",
            markdownRawContent = "Comparing Java with Kotlin language features",
          ).note

          // Create unrelated note
          kernel.testNoteFactory.createTestNote(
            name = "unrelated.topic",
            markdownRawContent = "This note is about something else entirely",
          )

          kernel.awaitZeroOutstandingEventsWithoutDelay()

          // Wire up the AutoCompletionSearcher
          val searchIndex = kernel.workspace().getSearchIndex()
          val searchRequestConverter = SearchRequestConverterImpl(outFactory)
          val autoCompletionSearcher = AutoCompletionSearcherImpl(
            searchIndex = searchIndex,
            searchRequestConverter = searchRequestConverter,
            searchBoostConfig = SearchBoostConfig.standard(),
            defaultVisitedDateSortThreshold = SearchQueryExecutorImpl.DEFAULT_VISIT_DATE_SIMILARITY_THRESHOLD,
            outFactory = outFactory,
          )

          describe("WHEN searching for 'kotlin'") {
            val result = autoCompletionSearcher.search("kotlin")

            it("THEN returns results") {
              result.size shouldBeGreaterThan 0
            }

            it("THEN results contain notes with 'kotlin' in name") {
              val noteNames = result.items.map { it.noteName }
              noteNames shouldContain noteKotlinBasics.noteNameOriginalCase
              noteNames shouldContain noteKotlinAdvanced.noteNameOriginalCase
            }

            it("THEN results are deduplicated (no duplicate note names)") {
              val noteNames = result.items.map { it.noteName.lowercase() }
              noteNames.size shouldBe noteNames.distinct().size
            }
          }

          describe("WHEN searching with default maxResults") {
            // Create more notes to exceed default limit
            repeat(25) { i ->
              kernel.testNoteFactory.createTestNote(
                name = "bulk.test.note$i",
              )
            }
            kernel.awaitZeroOutstandingEventsWithoutDelay()

            val result = autoCompletionSearcher.search("bulk")

            it("THEN respects default max results limit of 20") {
              result.size shouldBeLessThanOrEqual AutoCompletionSearcher.DEFAULT_MAX_RESULTS
            }
          }

          describe("WHEN searching with custom maxResults=5") {
            val result = autoCompletionSearcher.search("bulk", maxResults = 5)

            it("THEN respects custom max results limit") {
              result.size shouldBeLessThanOrEqual 5
            }
          }
        }

        describe("GIVEN notes exist in workspace") {
          kernel.testNoteFactory.createTestNote(name = "recent.note1")
          kernel.testNoteFactory.createTestNote(name = "recent.note2")
          kernel.testNoteFactory.createTestNote(name = "recent.note3")

          kernel.awaitZeroOutstandingEventsWithoutDelay()

          val searchIndex = kernel.workspace().getSearchIndex()
          val searchRequestConverter = SearchRequestConverterImpl(outFactory)
          val autoCompletionSearcher = AutoCompletionSearcherImpl(
            searchIndex = searchIndex,
            searchRequestConverter = searchRequestConverter,
            searchBoostConfig = SearchBoostConfig.standard(),
            defaultVisitedDateSortThreshold = SearchQueryExecutorImpl.DEFAULT_VISIT_DATE_SIMILARITY_THRESHOLD,
            outFactory = outFactory,
          )

          describe("WHEN searching with empty query") {
            val result = autoCompletionSearcher.search("")

            it("THEN returns recently visited notes (not empty)") {
              result.isEmpty() shouldBe false
            }
          }

          describe("WHEN searching with blank query (whitespace)") {
            val result = autoCompletionSearcher.search("   ")

            it("THEN returns recently visited notes (not empty)") {
              result.isEmpty() shouldBe false
            }
          }
        }

        describe("GIVEN no matching notes") {
          val searchIndex = kernel.workspace().getSearchIndex()
          val searchRequestConverter = SearchRequestConverterImpl(outFactory)
          val autoCompletionSearcher = AutoCompletionSearcherImpl(
            searchIndex = searchIndex,
            searchRequestConverter = searchRequestConverter,
            searchBoostConfig = SearchBoostConfig.standard(),
            defaultVisitedDateSortThreshold = SearchQueryExecutorImpl.DEFAULT_VISIT_DATE_SIMILARITY_THRESHOLD,
            outFactory = outFactory,
          )

          describe("WHEN searching for non-existent term") {
            val result = autoCompletionSearcher.search("xyznonexistent987654")

            it("THEN returns empty result") {
              result.isEmpty() shouldBe true
            }
          }
        }

        describe("GIVEN AutoCompletionResult items") {
          kernel.testNoteFactory.createTestNote(
            name = "item.test.note",
            markdownRawContent = "Test content for item validation",
          )
          kernel.awaitZeroOutstandingEventsWithoutDelay()

          val searchIndex = kernel.workspace().getSearchIndex()
          val searchRequestConverter = SearchRequestConverterImpl(outFactory)
          val autoCompletionSearcher = AutoCompletionSearcherImpl(
            searchIndex = searchIndex,
            searchRequestConverter = searchRequestConverter,
            searchBoostConfig = SearchBoostConfig.standard(),
            defaultVisitedDateSortThreshold = SearchQueryExecutorImpl.DEFAULT_VISIT_DATE_SIMILARITY_THRESHOLD,
            outFactory = outFactory,
          )

          describe("WHEN searching and getting results") {
            val result = autoCompletionSearcher.search("item.test")

            it("THEN items have populated noteName") {
              result.items.all { it.noteName.isNotBlank() } shouldBe true
            }

            it("THEN items have populated noteId") {
              result.items.all { it.noteId.isNotBlank() } shouldBe true
            }

            it("THEN items have populated vaultName") {
              result.items.all { it.vaultName.isNotBlank() } shouldBe true
            }

            it("THEN items have populated vaultPath") {
              result.items.all { it.vaultPath.isNotBlank() } shouldBe true
            }
          }
        }

        describe("GIVEN no matching notes exist") {
          // This tests that when the search finds no matches,
          // an empty result is returned gracefully.
          val searchIndex = kernel.workspace().getSearchIndex()
          val searchRequestConverter = SearchRequestConverterImpl(outFactory)
          val autoCompletionSearcher = AutoCompletionSearcherImpl(
            searchIndex = searchIndex,
            searchRequestConverter = searchRequestConverter,
            searchBoostConfig = SearchBoostConfig.standard(),
            defaultVisitedDateSortThreshold = SearchQueryExecutorImpl.DEFAULT_VISIT_DATE_SIMILARITY_THRESHOLD,
            outFactory = outFactory,
          )

          describe("WHEN searching with query that matches nothing") {
            val result = autoCompletionSearcher.search("zzz_nonexistent_query_xyz_12345")

            it("THEN returns empty result gracefully (no exception)") {
              result.isEmpty() shouldBe true
            }

            it("THEN result size is zero") {
              result.size shouldBe 0
            }
          }
        }
      }
    },
    config = ThorgKernelDescribeSpecConfig.forIntegTest(),
  )
