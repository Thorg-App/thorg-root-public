package com.thorg.core.visitHistory.unit.singleIterationProcessor

import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.thorg.core.data.core.FocusedNoteId
import com.thorg.core.visitHistory.data.VisitAction
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe

/**
 * Unit tests for [SingleIterationProcessor.getFocusedNoteId].
 *
 * Tests:
 * 1. Empty buffer returns null
 * 2. Single FOCUS event returns focused note
 * 3. FOCUS followed by UNFOCUS returns null
 * 4. Multiple FOCUS events (note switching) returns latest focused note
 * 5. Events below threshold are discarded, focused note becomes null
 */
class SingleIterationProcessor_GetFocusedNoteId_Test :
  AsgardDescribeSpec({

    describe("SingleIterationProcessor - getFocusedNoteId") {

      describe("Empty buffer") {

        describe("GIVEN a processor with no events") {
          val (processor, _, _) = createTestProcessor(outFactory)

          describe("WHEN getFocusedNoteId is called") {
            val result = processor.getFocusedNoteId()

            it("THEN should return null") {
              result.shouldBeNull()
            }
          }
        }
      }

      describe("Single FOCUS event") {

        describe("GIVEN a processor with one FOCUS event") {
          val (processor, nowProvider, _) = createTestProcessor(outFactory)
          val noteId = "test-note-1"

          nowProvider.setCurrentMillis(10000L)
          processor.enqueueEvent(createFocusEvent(noteId, 10000L))

          describe("WHEN getFocusedNoteId is called") {
            val result = processor.getFocusedNoteId()

            it("THEN should return the focused note id") {
              result shouldBe FocusedNoteId(noteId)
            }
          }
        }
      }

      describe("FOCUS followed by UNFOCUS") {

        describe("GIVEN a processor with FOCUS then UNFOCUS") {
          val (processor, nowProvider, _) = createTestProcessor(outFactory)
          val noteId = "test-note-2"

          nowProvider.setCurrentMillis(10000L)
          processor.enqueueEvent(createFocusEvent(noteId, 10000L))

          nowProvider.setCurrentMillis(11000L)
          processor.enqueueEvent(createUnfocusEvent(noteId, 11000L))

          describe("WHEN getFocusedNoteId is called") {
            val result = processor.getFocusedNoteId()

            it("THEN should return null (no open window)") {
              result.shouldBeNull()
            }
          }
        }
      }

      describe("Multiple FOCUS events (note switching)") {

        describe("GIVEN a processor with two FOCUS events") {
          val (processor, nowProvider, _) = createTestProcessor(outFactory)
          val note1 = "note-1"
          val note2 = "note-2"

          nowProvider.setCurrentMillis(10000L)
          processor.enqueueEvent(createFocusEvent(note1, 10000L))

          describe("WHEN a second note is focused") {
            nowProvider.setCurrentMillis(11000L)
            processor.enqueueEvent(createFocusEvent(note2, 11000L))

            val result = processor.getFocusedNoteId()

            it("THEN should return the second note (latest)") {
              result shouldBe FocusedNoteId(note2)
            }
          }
        }

        describe("GIVEN a processor with three FOCUS events") {
          val (processor, nowProvider, _) = createTestProcessor(outFactory)
          val note1 = "note-1"
          val note2 = "note-2"
          val note3 = "note-3"

          nowProvider.setCurrentMillis(10000L)
          processor.enqueueEvent(createFocusEvent(note1, 10000L))

          nowProvider.setCurrentMillis(11000L)
          processor.enqueueEvent(createFocusEvent(note2, 11000L))

          nowProvider.setCurrentMillis(12000L)
          processor.enqueueEvent(createFocusEvent(note3, 12000L))

          describe("WHEN getFocusedNoteId is called") {
            val result = processor.getFocusedNoteId()

            it("THEN should return the third note (latest)") {
              result shouldBe FocusedNoteId(note3)
            }
          }
        }
      }

      describe("After processing with threshold filtering") {

        describe("GIVEN a processor with 250ms threshold") {
          val config = FakeVisitationHistoryConfig(minVisitationMillis = 250L)
          val (processor, nowProvider, _) = createTestProcessor(outFactory, config = config)
          val noteId = "short-duration-note"

          describe("WHEN a note is focused for less than threshold then unfocused") {
            nowProvider.setCurrentMillis(10000L)
            processor.enqueueEvent(createFocusEvent(noteId, 10000L))

            // Check before processing - should be focused
            val beforeProcessing = processor.getFocusedNoteId()

            nowProvider.setCurrentMillis(10100L) // Only 100ms
            processor.enqueueEvent(createUnfocusEvent(noteId, 10100L))

            processor.processOnce()

            val afterProcessing = processor.getFocusedNoteId()

            it("THEN should be focused before processing") {
              beforeProcessing shouldBe FocusedNoteId(noteId)
            }

            it("THEN should not be focused after processing (discarded)") {
              afterProcessing.shouldBeNull()
            }
          }
        }

        describe("GIVEN a processor with 250ms threshold") {
          val config = FakeVisitationHistoryConfig(minVisitationMillis = 250L)
          val (processor, nowProvider, _) = createTestProcessor(outFactory, config = config)
          val noteId = "long-duration-note"

          describe("WHEN a note is focused for above threshold and remains open") {
            nowProvider.setCurrentMillis(10000L)
            processor.enqueueEvent(createFocusEvent(noteId, 10000L))

            nowProvider.setCurrentMillis(10500L) // 500ms later, still focused

            processor.processOnce()

            val result = processor.getFocusedNoteId()

            it("THEN should still be focused after processing") {
              result shouldBe FocusedNoteId(noteId)
            }
          }
        }
      }

      describe("Complex scenario: multiple notes with processing") {

        describe("GIVEN a processor with 250ms threshold") {
          val config = FakeVisitationHistoryConfig(minVisitationMillis = 250L)
          val (processor, nowProvider, _) = createTestProcessor(outFactory, config = config)
          val note1 = "note-1"
          val note2 = "note-2"
          val note3 = "note-3"

          describe("WHEN multiple notes are focused/unfocused with various durations") {
            var currentTime = 10000L

            // Note 1: 100ms (too short)
            nowProvider.setCurrentMillis(currentTime)
            processor.enqueueEvent(createFocusEvent(note1, currentTime))
            currentTime += 100L

            // Note 2: 300ms (above threshold)
            nowProvider.setCurrentMillis(currentTime)
            processor.enqueueEvent(createFocusEvent(note2, currentTime))
            currentTime += 300L

            // Note 3: stays focused (no unfocus)
            nowProvider.setCurrentMillis(currentTime)
            processor.enqueueEvent(createFocusEvent(note3, currentTime))

            val beforeProcessing = processor.getFocusedNoteId()

            processor.processOnce()

            val afterProcessing = processor.getFocusedNoteId()

            it("THEN note3 should be focused before processing") {
              beforeProcessing shouldBe FocusedNoteId(note3)
            }

            it("THEN note3 should still be focused after processing") {
              afterProcessing shouldBe FocusedNoteId(note3)
            }
          }
        }
      }

      describe("Same note refocused") {

        describe("GIVEN a processor with same note focused twice") {
          val (processor, nowProvider, _) = createTestProcessor(outFactory)
          val noteId = "same-note"

          describe("WHEN same note is focused, unfocused, then focused again") {
            nowProvider.setCurrentMillis(10000L)
            processor.enqueueEvent(createFocusEvent(noteId, 10000L))

            nowProvider.setCurrentMillis(11000L)
            processor.enqueueEvent(createUnfocusEvent(noteId, 11000L))

            val afterUnfocus = processor.getFocusedNoteId()

            nowProvider.setCurrentMillis(12000L)
            processor.enqueueEvent(createFocusEvent(noteId, 12000L))

            val afterRefocus = processor.getFocusedNoteId()

            it("THEN should not be focused after unfocus") {
              afterUnfocus.shouldBeNull()
            }

            it("THEN should be focused after refocus") {
              afterRefocus shouldBe FocusedNoteId(noteId)
            }
          }
        }
      }
    }
  })
