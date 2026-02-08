package com.thorg.core.visitHistory.integ.visitHistoryService

import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.data.core.FocusedNoteId
import com.thorg.core.visitHistory.impl.VisitationHistoryConfigImpl
import com.thorg.core.visitHistory.integ.testsetup.EventEnqueuerHelper
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import com.thorg.test.integsetup.kernelForTest.ConfigOverrides
import com.thorg.test.integsetup.kernelForTest.ThorgTestContext
import com.thorg.visitHistory.extensions.defaultForTests
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/**
 * Integration tests for [VisitHistoryService.getNoteInFocus].
 *
 * Tests:
 * 1. No note focused returns null
 * 2. Single note focused returns that note
 * 3. After unfocus returns null
 * 4. Multiple notes - returns latest focused note
 * 5. Timeout handling for event processing
 */
@Suppress("ClassName")
@OptIn(ExperimentalKotest::class)
class VisitHistoryService_GetNoteInFocus_IntegTest :
  ThorgKernelDescribeSpec(
    {
      val out = outFactory.getOutForClass(VisitHistoryService_GetNoteInFocus_IntegTest::class)

      describe(VisitHistoryService_GetNoteInFocus_IntegTest::class.simpleName!!)
        .config(isIntegTestEnabled()) {

          val helper = EventEnqueuerHelper.forKernel(kernel)

          describe("No note focused") {

            describe("GIVEN no visit events have been sent") {

              describe("WHEN getNoteInFocus is called") {
                val result = kernel.visitHistoryService.getNoteInFocus(timeout = 1.seconds)

                it("THEN should return null") {
                  result.shouldBeNull()
                }
              }
            }
          }

          describe("Single note focused") {

            describe("GIVEN a note is focused") {
              val note = kernel.testNoteFactory.createTestNote("focused-note").note
              kernel.awaitZeroOutstandingEventsWithoutDelay()

              helper.enqueue_FOCUS(note, true)

              describe("WHEN getNoteInFocus is called") {
                val result = kernel.visitHistoryService.getNoteInFocus(timeout = 1.seconds)

                it("THEN should return the focused note id") {
                  result shouldBe FocusedNoteId(note.id)
                }
              }
            }
          }

          describe("Note focused then unfocused") {

            describe("GIVEN a note is focused then unfocused") {
              val note = kernel.testNoteFactory.createTestNote("unfocused-note").note
              kernel.awaitZeroOutstandingEventsWithoutDelay()

              helper.enqueue_FOCUS(note, true)
              helper.enqueue_UNFOCUS_withAwait(note)

              describe("WHEN getNoteInFocus is called") {
                val result = kernel.visitHistoryService.getNoteInFocus(timeout = 1.seconds)

                it("THEN should return null (no open focus)") {
                  result.shouldBeNull()
                }
              }
            }
          }

          describe("Multiple notes focused (switching)") {

            describe("GIVEN three notes are focused in sequence") {
              val note1 = kernel.testNoteFactory.createTestNote("note-1").note
              val note2 = kernel.testNoteFactory.createTestNote("note-2").note
              val note3 = kernel.testNoteFactory.createTestNote("note-3").note
              kernel.awaitZeroOutstandingEventsWithoutDelay()

              // Focus note1
              helper.enqueue_FOCUS(note1, true)
              val afterNote1 = kernel.visitHistoryService.getNoteInFocus(timeout = 1.seconds)

              // Focus note2 (implicitly unfocuses note1)
              helper.enqueue_FOCUS(note2, true)
              val afterNote2 = kernel.visitHistoryService.getNoteInFocus(timeout = 1.seconds)

              // Focus note3
              helper.enqueue_FOCUS(note3, true)

              describe("WHEN getNoteInFocus is called at various points") {

                it("THEN should return note1 after first focus") {
                  afterNote1 shouldBe FocusedNoteId(note1.id)
                }

                it("THEN should return note2 after second focus") {
                  afterNote2 shouldBe FocusedNoteId(note2.id)
                }

                it("THEN should return note3 after third focus") {
                  val afterNote3 = kernel.visitHistoryService.getNoteInFocus(timeout = 1.seconds)
                  afterNote3 shouldBe FocusedNoteId(note3.id)
                }
              }
            }
          }

          describe("Same note refocused") {

            describe("GIVEN a note is focused, unfocused, then refocused") {
              val note = kernel.testNoteFactory.createTestNote("refocused-note").note
              kernel.awaitZeroOutstandingEventsWithoutDelay()

              // First focus
              helper.enqueue_FOCUS(note, true)
              val afterFirstFocus = kernel.visitHistoryService.getNoteInFocus(timeout = 1.seconds)

              // Unfocus
              helper.enqueue_UNFOCUS_withAwait(note)
              val afterUnfocus = kernel.visitHistoryService.getNoteInFocus(timeout = 1.seconds)

              // Second focus
              helper.enqueue_FOCUS(note, true)

              describe("WHEN checking focus at different stages") {

                it("THEN should be focused after first focus") {
                  afterFirstFocus shouldBe FocusedNoteId(note.id)
                }

                it("THEN should not be focused after unfocus") {
                  afterUnfocus.shouldBeNull()
                }

                it("THEN should be focused after refocus") {
                  val afterRefocus = kernel.visitHistoryService.getNoteInFocus(timeout = 1.seconds)
                  afterRefocus shouldBe FocusedNoteId(note.id)
                }
              }
            }
          }

          describe("Event processing with timeout") {

            describe("GIVEN a note is focused with pending unresolved events") {
              val note = kernel.testNoteFactory.createTestNote("timeout-test-note").note
              kernel.awaitZeroOutstandingEventsWithoutDelay()

              helper.enqueue_FOCUS(note, true)

              describe("WHEN getNoteInFocus is called immediately with sufficient timeout") {
                // getNoteInFocus should wait for the event to be processed
                val result = kernel.visitHistoryService.getNoteInFocus(timeout = 2.seconds)

                it("THEN should return the focused note (waited for processing)") {
                  result shouldBe FocusedNoteId(note.id)
                }
              }
            }
          }
        }
    },
    config =
      ThorgKernelDescribeSpecConfig.forIntegTest(
        thorgTestContext =
          ThorgTestContext(
            configOverrides =
              ConfigOverrides(
                visitationHistoryConfig =
                  VisitationHistoryConfigImpl
                    .defaultForTests()
                    .withMinVisitHistoryThreshold(1.milliseconds),
              ),
          ),
      ),
  )
