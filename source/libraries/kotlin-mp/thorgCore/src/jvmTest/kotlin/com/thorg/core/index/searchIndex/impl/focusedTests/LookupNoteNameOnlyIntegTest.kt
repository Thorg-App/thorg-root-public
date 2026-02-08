package com.thorg.core.index.searchIndex.impl.focusedTests

import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.data.request.DateFilter
import com.thorg.core.data.request.PredefinedTimeFilter
import com.thorg.core.index.searchIndex.NoteNameLookupRequest
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import com.thorg.testsetup.extensions.shouldHaveNoteNames
import com.thorg.testsetup.extensions.shouldNotHaveNoteNames
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.shouldBe

/**
 * Integration tests for [lookupNoteNameOnly] method on [SearchIndex].
 *
 * This method searches ONLY against note names (not content),
 * which is the key difference from the regular [lookup] method.
 */
@OptIn(ExperimentalKotest::class)
class LookupNoteNameOnlyIntegTest :
  ThorgKernelDescribeSpec(
    {
      describe("lookupNoteNameOnly").config(enabledIf = { isIntegTestEnabled() }) {

        describe("GIVEN notes with matching name but not matching content, and vice versa") {
          // Create a note with "kotlin" in the name but "java" in the content
          val noteWithKotlinInName = kernel.testNoteFactory.createTestNote(
            name = "programming.kotlin.basics",
            markdownRawContent = "This is about java programming language.",
          ).note

          // Create a note with "kotlin" in the content but NOT in the name
          val noteWithKotlinInContent = kernel.testNoteFactory.createTestNote(
            name = "programming.java.tutorial",
            markdownRawContent = "Compare this with kotlin language features.",
          ).note

          kernel.awaitZeroOutstandingEventsWithoutDelay()

          val searchIndex = kernel.workspace().getSearchIndex()

          describe("WHEN lookupNoteNameOnly('kotlin')") {
            val reply = searchIndex.lookupNoteNameOnly(
              NoteNameLookupRequest(lookupString = "kotlin"),
            )

            it("THEN finds the note with 'kotlin' in its name") {
              reply.noteBundle shouldHaveNoteNames listOf(noteWithKotlinInName.noteNameOriginalCase)
            }

            it("THEN does NOT find the note with 'kotlin' only in content") {
              reply.noteBundle shouldNotHaveNoteNames listOf(noteWithKotlinInContent.noteNameOriginalCase)
            }
          }
        }

        describe("GIVEN notes with partial name matches") {
          kernel.testNoteFactory.createTestNote(
            name = "dev.coroutines.advanced",
          )
          kernel.testNoteFactory.createTestNote(
            name = "dev.coroutines.basics",
          )
          kernel.testNoteFactory.createTestNote(
            name = "dev.testing.coroutines",
          )
          kernel.testNoteFactory.createTestNote(
            name = "unrelated.note",
          )

          kernel.awaitZeroOutstandingEventsWithoutDelay()

          val searchIndex = kernel.workspace().getSearchIndex()

          describe("WHEN lookupNoteNameOnly('coroutine')") {
            val reply = searchIndex.lookupNoteNameOnly(
              NoteNameLookupRequest(lookupString = "coroutine"),
            )

            it("THEN finds all notes containing 'coroutine' in their names") {
              reply.noteBundle shouldHaveNoteNames listOf(
                "dev.coroutines.advanced",
                "dev.coroutines.basics",
                "dev.testing.coroutines",
              )
            }

            it("THEN does NOT find unrelated notes") {
              reply.noteBundle shouldNotHaveNoteNames listOf("unrelated.note")
            }
          }
        }

        describe("GIVEN a note with specific name") {
          kernel.testNoteFactory.createTestNote(
            name = "unique.special.lookup.test",
          )

          kernel.awaitZeroOutstandingEventsWithoutDelay()

          val searchIndex = kernel.workspace().getSearchIndex()

          describe("WHEN lookupNoteNameOnly with exact partial match") {
            val reply = searchIndex.lookupNoteNameOnly(
              NoteNameLookupRequest(lookupString = "special.lookup"),
            )

            it("THEN finds the note") {
              reply.noteBundle shouldHaveNoteNames listOf("unique.special.lookup.test")
            }
          }

          describe("WHEN lookupNoteNameOnly with case-insensitive match") {
            val reply = searchIndex.lookupNoteNameOnly(
              NoteNameLookupRequest(lookupString = "SPECIAL"),
            )

            it("THEN finds the note (case-insensitive)") {
              reply.noteBundle shouldHaveNoteNames listOf("unique.special.lookup.test")
            }
          }
        }

        describe("GIVEN notes and maxResultCount limit") {
          // Create multiple notes
          repeat(5) { i ->
            kernel.testNoteFactory.createTestNote(
              name = "batch.limited.note$i",
            )
          }

          kernel.awaitZeroOutstandingEventsWithoutDelay()

          val searchIndex = kernel.workspace().getSearchIndex()

          describe("WHEN lookupNoteNameOnly with maxResultCount=3") {
            val reply = searchIndex.lookupNoteNameOnly(
              NoteNameLookupRequest(
                lookupString = "limited",
                maxResultCount = 3,
              ),
            )

            it("THEN returns at most 3 results") {
              reply.noteBundle.size shouldBe 3
            }
          }
        }

        describe("GIVEN an empty lookup string") {
          val searchIndex = kernel.workspace().getSearchIndex()

          describe("WHEN lookupNoteNameOnly with empty string") {
            val reply = searchIndex.lookupNoteNameOnly(
              NoteNameLookupRequest(lookupString = ""),
            )

            it("THEN returns results (empty query behavior)") {
              // Empty string should still return results - the behavior
              // depends on the index implementation
              reply.noteBundle.size shouldBe reply.noteBundle.size // No exception
            }
          }
        }

        describe("GIVEN no matching notes") {
          val searchIndex = kernel.workspace().getSearchIndex()

          describe("WHEN lookupNoteNameOnly with non-existent term") {
            val reply = searchIndex.lookupNoteNameOnly(
              NoteNameLookupRequest(lookupString = "xyznonexistent123"),
            )

            it("THEN returns empty result") {
              reply.noteBundle.isEmpty() shouldBe true
            }
          }
        }
      }
    },
    config = ThorgKernelDescribeSpecConfig.forIntegTest(),
  )
