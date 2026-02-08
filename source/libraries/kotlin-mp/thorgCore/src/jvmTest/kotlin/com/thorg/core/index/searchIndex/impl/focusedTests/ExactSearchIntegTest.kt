package com.thorg.core.index.searchIndex.impl.focusedTests

import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.data.request.SimpleSearchRequestUI
import com.thorg.core.data.shouldHaveSize
import com.thorg.core.kernel.search
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import com.thorg.testsetup.extensions.shouldHaveNoteNames
import io.kotest.common.ExperimentalKotest

/**
 * Integration tests for exact search functionality using dual-field indexing.
 *
 * Problem: WordDelimiterGraphFilter splits "JvmInline" into ["jvm", "inline"],
 * making searches for "jvminline" return 0 results.
 *
 * Solution: Add TITLE_EXACT, CONTENT_EXACT, DESCRIPTION_EXACT fields that use
 * WhitespaceExactAnalyzer for per-token exact matching of compound terms.
 *
 * Test coverage:
 * - Exact searches for compound terms work (e.g., "jvminline" finds "JvmInline")
 * - Case-insensitive exact matching
 * - Component matching still works (e.g., "inline" finds "JvmInline")
 * - Multi-word fields with compound terms
 */
@OptIn(ExperimentalKotest::class)
class ExactSearchIntegTest :
  ThorgKernelDescribeSpec(
    {
      describe("Exact search for compound terms").config(isIntegTestEnabled()) {

        describe("GIVEN a note with compound term 'JvmInline' in title") {
          val testNote =
            kernel.testNoteFactory
              .createTestNote(
                "exact-search.test.jvm-inline",
                "Understanding JvmInline annotation\n\nJvmInline is a powerful feature for value classes.",
              ).note

          kernel.awaitZeroOutstandingEventsWithoutDelay()

          it("WHEN searching 'jvminline' THEN should find the note") {
            val results = kernel.search(SimpleSearchRequestUI("jvminline"))

            results.noteBundle shouldHaveNoteNames listOf(testNote.noteNameOriginalCase)
          }

          it("WHEN searching 'JvmInline' (mixed case) THEN should find the note") {
            val results = kernel.search(SimpleSearchRequestUI("JvmInline"))

            results.noteBundle shouldHaveNoteNames listOf(testNote.noteNameOriginalCase)
          }

          it("WHEN searching 'JVMINLINE' (uppercase) THEN should find the note") {
            val results = kernel.search(SimpleSearchRequestUI("JVMINLINE"))

            results.noteBundle shouldHaveNoteNames listOf(testNote.noteNameOriginalCase)
          }

          it("WHEN searching 'inline' (component) THEN should find the note") {
            val results = kernel.search(SimpleSearchRequestUI("inline"))

            results.noteBundle shouldHaveNoteNames listOf(testNote.noteNameOriginalCase)
          }

          it("WHEN searching 'jvm' (component) THEN should find the note") {
            val results = kernel.search(SimpleSearchRequestUI("jvm"))

            results.noteBundle shouldHaveNoteNames listOf(testNote.noteNameOriginalCase)
          }
        }

        describe("GIVEN notes with 'DataClass' vs 'data class' (compound vs separated)") {
          val compoundNote =
            kernel.testNoteFactory
              .createTestNote(
                "exact-search.test.compound-term",
                "DataClass patterns\n\nUsing DataClass effectively.",
              ).note

          val separatedNote =
            kernel.testNoteFactory
              .createTestNote(
                "exact-search.test.separated-term",
                "Data class patterns\n\nUsing data class effectively.",
              ).note

          kernel.awaitZeroOutstandingEventsWithoutDelay()

          it("WHEN searching 'dataclass' (no space) THEN should find compound term note") {
            val results = kernel.search(SimpleSearchRequestUI("dataclass"))

            results.noteBundle shouldHaveNoteNames listOf(compoundNote.noteNameOriginalCase)
          }

          it("WHEN searching 'data' (component) THEN should find both notes") {
            val results = kernel.search(SimpleSearchRequestUI("data"))

            results shouldHaveSize 2
            results.noteBundle shouldHaveNoteNames listOf(compoundNote.noteNameOriginalCase, separatedNote.noteNameOriginalCase)
          }
        }

        describe("GIVEN note with compound term in content") {
          val testNote =
            kernel.testNoteFactory
              .createTestNote(
                "exact-search.test.content-field",
                "Kotlin annotations\n\nLearn about JvmStatic and JvmField annotations in Kotlin.",
              ).note

          kernel.awaitZeroOutstandingEventsWithoutDelay()

          it("WHEN searching 'jvmstatic' THEN should find note via content exact field") {
            val results = kernel.search(SimpleSearchRequestUI("jvmstatic"))

            results.noteBundle shouldHaveNoteNames listOf(testNote.noteNameOriginalCase)
          }

          it("WHEN searching 'jvmfield' THEN should find note via content exact field") {
            val results = kernel.search(SimpleSearchRequestUI("jvmfield"))

            results.noteBundle shouldHaveNoteNames listOf(testNote.noteNameOriginalCase)
          }
        }

        describe("GIVEN note with special characters in compound terms") {
          val testNote =
            kernel.testNoteFactory
              .createTestNote(
                "exact-search.test.special-chars",
                "@JvmInline annotation\n\nUse @JvmInline instead of inline class.",
              ).note

          kernel.awaitZeroOutstandingEventsWithoutDelay()

          it("WHEN searching 'jvminline' THEN should find note via component match") {
            val results = kernel.search(SimpleSearchRequestUI("jvminline"))

            // The @ is part of the token "@jvminline", so exact search for "jvminline" won't match
            // But component search via analyzed field should still find it
            results.noteBundle shouldHaveNoteNames listOf(testNote.noteNameOriginalCase)
          }
        }

        describe("GIVEN note with multiple compound terms") {
          val testNote =
            kernel.testNoteFactory
              .createTestNote(
                "exact-search.test.multiple-compounds",
                "JvmInline and DataClass tutorial\n\nLearn about JvmInline for value classes and DataClass for data.",
              ).note

          kernel.awaitZeroOutstandingEventsWithoutDelay()

          it("WHEN searching 'jvminline' THEN should find note") {
            val results = kernel.search(SimpleSearchRequestUI("jvminline"))

            results.noteBundle shouldHaveNoteNames listOf(testNote.noteNameOriginalCase)
          }

          it("WHEN searching 'dataclass' THEN should find note") {
            val results = kernel.search(SimpleSearchRequestUI("dataclass"))

            results.noteBundle shouldHaveNoteNames listOf(testNote.noteNameOriginalCase)
          }
        }
      }
    },
    config = ThorgKernelDescribeSpecConfig.forIntegTestPrepopulated(100),
  )
