package com.thorg.core.visitHistory.unit.visitSequenceBuffer

import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.thorg.core.visitHistory.data.VisitAction
import com.thorg.core.visitHistory.impl.VisitationHistoryConfigImpl
import com.thorg.core.visitHistory.impl.processing.resolved.impl.sequenceBasedProcessor.VisitSequenceBuffer
import com.thorg.core.visitHistory.unit.singleIterationProcessor.createFocusEvent
import com.thorg.core.visitHistory.unit.singleIterationProcessor.createUnfocusEvent
import com.thorg.visitHistory.extensions.defaultForTests
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe

/**
 * Unit tests for [com.thorg.core.visitHistory.impl.processing.resolved.impl.sequenceBasedProcessor.VisitSequenceBuffer.getAndRemoveClosedFocusWindows].
 *
 * Tests the method that finds and removes all closed focus windows from the buffer.
 */
class VisitSequenceBuffer_GetAndRemoveClosedFocusWindows_Test :
  AsgardDescribeSpec({

    describe("VisitSequenceBuffer.getAndRemoveClosedFocusWindows") {

      describe("GIVEN an empty buffer") {
        val buffer = VisitSequenceBuffer(outFactory, VisitationHistoryConfigImpl.defaultForTests(), eventEmitter = null)

        describe("WHEN getAndRemoveClosedFocusWindows is called") {
          val result = buffer.getAndRemoveClosedFocusWindows()

          it("THEN should return empty list") {
            result.shouldBeEmpty()
          }

          it("THEN buffer should remain empty") {
            buffer.isEmpty() shouldBe true
          }
        }
      }

      describe("GIVEN buffer with single FOCUS+UNFOCUS pair") {
        val buffer = VisitSequenceBuffer(outFactory, VisitationHistoryConfigImpl.defaultForTests(), eventEmitter = null)
        val noteId = "note-1"

        buffer.conditionallyEnqueue(createFocusEvent(noteId, 1000L))
        buffer.conditionallyEnqueue(createUnfocusEvent(noteId, 1500L))

        describe("WHEN getAndRemoveClosedFocusWindows is called") {
          val result = buffer.getAndRemoveClosedFocusWindows()

          it("THEN should return one closed window") {
            result shouldHaveSize 1
          }

          it("THEN closed window should have correct properties") {
            result[0].noteId shouldBe noteId
            result[0].focusTimestamp shouldBe 1000L
            result[0].unfocusTimestamp shouldBe 1500L
            result[0].sessionDurationMillis shouldBe 500L
          }

          it("THEN buffer should be empty after removal") {
            buffer.isEmpty() shouldBe true
          }
        }
      }

      describe("GIVEN buffer with FOCUS but no UNFOCUS") {
        val buffer = VisitSequenceBuffer(outFactory, VisitationHistoryConfigImpl.defaultForTests(), eventEmitter = null)
        val noteId = "note-open"

        buffer.conditionallyEnqueue(createFocusEvent(noteId, 1000L))

        describe("WHEN getAndRemoveClosedFocusWindows is called") {
          val result = buffer.getAndRemoveClosedFocusWindows()

          it("THEN should return empty list (no closed windows)") {
            result.shouldBeEmpty()
          }

          it("THEN buffer should still contain the FOCUS event") {
            buffer.isEmpty() shouldBe false
            buffer.size shouldBe 1
          }
        }
      }

      describe("GIVEN buffer with multiple FOCUS+UNFOCUS pairs for same note") {
        val buffer = VisitSequenceBuffer(outFactory, VisitationHistoryConfigImpl.defaultForTests(), eventEmitter = null)
        val noteId = "note-multi"

        buffer.conditionallyEnqueue(createFocusEvent(noteId, 1000L))
        buffer.conditionallyEnqueue(createUnfocusEvent(noteId, 1500L))
        buffer.conditionallyEnqueue(createFocusEvent(noteId, 2000L))
        buffer.conditionallyEnqueue(createUnfocusEvent(noteId, 2500L))

        describe("WHEN getAndRemoveClosedFocusWindows is called") {
          val result = buffer.getAndRemoveClosedFocusWindows()

          it("THEN should return two closed windows") {
            result shouldHaveSize 2
          }

          it("THEN windows should be ordered by focus timestamp") {
            result[0].focusTimestamp shouldBe 1000L
            result[0].unfocusTimestamp shouldBe 1500L
            result[1].focusTimestamp shouldBe 2000L
            result[1].unfocusTimestamp shouldBe 2500L
          }

          it("THEN buffer should be empty") {
            buffer.isEmpty() shouldBe true
          }
        }
      }

      describe("GIVEN buffer with FOCUS+UNFOCUS pairs for different notes") {
        val buffer = VisitSequenceBuffer(outFactory, VisitationHistoryConfigImpl.defaultForTests(), eventEmitter = null)
        val note1 = "note-1"
        val note2 = "note-2"

        buffer.conditionallyEnqueue(createFocusEvent(note1, 1000L))
        buffer.conditionallyEnqueue(createUnfocusEvent(note1, 1500L))
        buffer.conditionallyEnqueue(createFocusEvent(note2, 2000L))
        buffer.conditionallyEnqueue(createUnfocusEvent(note2, 2500L))

        describe("WHEN getAndRemoveClosedFocusWindows is called") {
          val result = buffer.getAndRemoveClosedFocusWindows()

          it("THEN should return two closed windows") {
            result shouldHaveSize 2
          }

          it("THEN windows should be for correct notes") {
            result[0].noteId shouldBe note1
            result[0].focusTimestamp shouldBe 1000L
            result[1].noteId shouldBe note2
            result[1].focusTimestamp shouldBe 2000L
          }

          it("THEN buffer should be empty") {
            buffer.isEmpty() shouldBe true
          }
        }
      }

      describe("GIVEN buffer with mixed closed and open windows") {
        val buffer = VisitSequenceBuffer(outFactory, VisitationHistoryConfigImpl.defaultForTests(), eventEmitter = null)
        val closedNote = "note-closed"
        val openNote = "note-open"

        buffer.conditionallyEnqueue(createFocusEvent(closedNote, 1000L))
        buffer.conditionallyEnqueue(createUnfocusEvent(closedNote, 1500L))
        buffer.conditionallyEnqueue(createFocusEvent(openNote, 2000L))

        describe("WHEN getAndRemoveClosedFocusWindows is called") {
          val result = buffer.getAndRemoveClosedFocusWindows()

          it("THEN should return one closed window") {
            result shouldHaveSize 1
            result[0].noteId shouldBe closedNote
          }

          it("THEN buffer should contain only the open FOCUS") {
            buffer.isEmpty() shouldBe false
            buffer.size shouldBe 1
            buffer.getSnapshotBufferToTests()[0].noteId shouldBe openNote
            buffer.getSnapshotBufferToTests()[0].action shouldBe VisitAction.FOCUS
          }
        }
      }

      describe("GIVEN buffer with multiple FOCUS events before UNFOCUS (same note)") {
        val buffer = VisitSequenceBuffer(outFactory, VisitationHistoryConfigImpl.defaultForTests(), eventEmitter = null)
        val noteId = "note-multi-focus"

        buffer.conditionallyEnqueue(createFocusEvent(noteId, 1000L))
        buffer.conditionallyEnqueue(createFocusEvent(noteId, 1200L))
        buffer.conditionallyEnqueue(createFocusEvent(noteId, 1400L))
        buffer.conditionallyEnqueue(createUnfocusEvent(noteId, 1600L))

        describe("WHEN getAndRemoveClosedFocusWindows is called") {
          val result = buffer.getAndRemoveClosedFocusWindows()

          it("THEN should match earliest FOCUS with UNFOCUS") {
            result shouldHaveSize 1
            result[0].focusTimestamp shouldBe 1000L
            result[0].unfocusTimestamp shouldBe 1600L
          }

          it("THEN buffer should be empty (all events in range removed)") {
            buffer.isEmpty() shouldBe true
          }
        }
      }

      describe("GIVEN buffer with events at same timestamp") {
        val buffer = VisitSequenceBuffer(outFactory, VisitationHistoryConfigImpl.defaultForTests(), eventEmitter = null)
        val noteId = "note-same-time"

        buffer.conditionallyEnqueue(createFocusEvent(noteId, 1000L))
        buffer.conditionallyEnqueue(createUnfocusEvent(noteId, 1000L))

        describe("WHEN getAndRemoveClosedFocusWindows is called") {
          val result = buffer.getAndRemoveClosedFocusWindows()

          it("THEN should create valid closed window (zero duration)") {
            result shouldHaveSize 1
            result[0].focusTimestamp shouldBe 1000L
            result[0].unfocusTimestamp shouldBe 1000L
            result[0].sessionDurationMillis shouldBe 0L
          }

          it("THEN buffer should be empty") {
            buffer.isEmpty() shouldBe true
          }
        }
      }

      describe("GIVEN calling getAndRemoveClosedFocusWindows multiple times") {
        val buffer = VisitSequenceBuffer(outFactory, VisitationHistoryConfigImpl.defaultForTests(), eventEmitter = null)
        val noteId = "note-multi-call"

        buffer.conditionallyEnqueue(createFocusEvent(noteId, 1000L))
        buffer.conditionallyEnqueue(createUnfocusEvent(noteId, 1500L))

        describe("WHEN called first time") {
          val result1 = buffer.getAndRemoveClosedFocusWindows()

          it("THEN should return one window") {
            result1 shouldHaveSize 1
          }

          describe("WHEN called second time on same buffer") {
            val result2 = buffer.getAndRemoveClosedFocusWindows()

            it("THEN should return empty list (already removed)") {
              result2.shouldBeEmpty()
            }

            it("THEN buffer should remain empty") {
              buffer.isEmpty() shouldBe true
            }
          }
        }
      }
    }
  })
