package com.thorg.core.visitHistory.unit.visitSequenceBuffer

import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.thorg.core.visitHistory.data.VisitAction
import com.thorg.core.visitHistory.impl.VisitationHistoryConfigImpl
import com.thorg.core.visitHistory.impl.processing.resolved.impl.sequenceBasedProcessor.VisitSequenceBuffer
import com.thorg.core.visitHistory.unit.singleIterationProcessor.createFocusEvent
import com.thorg.core.visitHistory.unit.singleIterationProcessor.createUnfocusEvent
import com.thorg.visitHistory.extensions.defaultForTests
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe

/**
 * Unit tests for [VisitSequenceBuffer.getNoteInOpenFocusFromBufferOrNull].
 *
 * Tests the method that returns the event for a note in open focus, or null if no open focus exists.
 */
class VisitSequenceBuffer_GetNoteInOpenFocusFromBufferOrNull_Test :
  AsgardDescribeSpec({

    describe("VisitSequenceBuffer.getNoteInOpenFocusFromBufferOrNull") {

      describe("GIVEN an empty buffer") {
        val buffer = VisitSequenceBuffer(outFactory, VisitationHistoryConfigImpl.defaultForTests(), eventEmitter = null)

        describe("WHEN getNoteInOpenFocusFromBufferOrNull is called") {
          val result = buffer.getNoteInOpenFocusFromBufferOrNull()

          it("THEN should return null") {
            result.shouldBeNull()
          }
        }
      }

      describe("GIVEN buffer ending with FOCUS event") {
        val buffer = VisitSequenceBuffer(outFactory, VisitationHistoryConfigImpl.defaultForTests(), eventEmitter = null)
        val noteId = "note-with-focus"
        val timestamp = 1000L

        buffer.conditionallyEnqueue(createFocusEvent(noteId, timestamp))

        describe("WHEN getNoteInOpenFocusFromBufferOrNull is called") {
          val result = buffer.getNoteInOpenFocusFromBufferOrNull()

          it("THEN should return the FOCUS event") {
            result.shouldNotBeNull()
            result.noteId shouldBe noteId
            result.action shouldBe VisitAction.FOCUS
            result.timestampMillisSinceEpoch shouldBe timestamp
          }
        }
      }

      describe("GIVEN buffer ending with UNFOCUS event") {
        val buffer = VisitSequenceBuffer(outFactory, VisitationHistoryConfigImpl.defaultForTests(), eventEmitter = null)
        val noteId = "note-closed"

        buffer.conditionallyEnqueue(createFocusEvent(noteId, 1000L))
        buffer.conditionallyEnqueue(createUnfocusEvent(noteId, 1500L))

        describe("WHEN getNoteInOpenFocusFromBufferOrNull is called") {
          val result = buffer.getNoteInOpenFocusFromBufferOrNull()

          it("THEN should return null (window is closed)") {
            result.shouldBeNull()
          }
        }
      }

      describe("GIVEN buffer with multiple FOCUS+UNFOCUS pairs and ending with FOCUS") {
        val buffer = VisitSequenceBuffer(outFactory, VisitationHistoryConfigImpl.defaultForTests(), eventEmitter = null)

        buffer.conditionallyEnqueue(createFocusEvent("note-1", 1000L))
        buffer.conditionallyEnqueue(createUnfocusEvent("note-1", 1500L))
        buffer.conditionallyEnqueue(createFocusEvent("note-2", 2000L))
        buffer.conditionallyEnqueue(createUnfocusEvent("note-2", 2500L))
        val lastFocus = createFocusEvent("note-3", 3000L)
        buffer.conditionallyEnqueue(lastFocus)

        describe("WHEN getNoteInOpenFocusFromBufferOrNull is called") {
          val result = buffer.getNoteInOpenFocusFromBufferOrNull()

          it("THEN should return the last FOCUS event") {
            result.shouldNotBeNull()
            result shouldBe lastFocus
          }
        }
      }

      describe("GIVEN buffer with multiple sequential FOCUS events (no UNFOCUS)") {
        val buffer = VisitSequenceBuffer(outFactory, VisitationHistoryConfigImpl.defaultForTests(), eventEmitter = null)

        buffer.conditionallyEnqueue(createFocusEvent("note-1", 1000L))
        buffer.conditionallyEnqueue(createFocusEvent("note-1", 1200L))
        val lastFocus = createFocusEvent("note-1", 1400L)
        buffer.conditionallyEnqueue(lastFocus)

        describe("WHEN getNoteInOpenFocusFromBufferOrNull is called") {
          val result = buffer.getNoteInOpenFocusFromBufferOrNull()

          it("THEN should return the last FOCUS event") {
            result.shouldNotBeNull()
            result shouldBe lastFocus
          }
        }
      }

      describe("GIVEN buffer with only dropped UNFOCUS attempt") {
        val buffer = VisitSequenceBuffer(outFactory, VisitationHistoryConfigImpl.defaultForTests(), eventEmitter = null)

        describe("WHEN attempting to enqueue UNFOCUS without prior FOCUS") {
          val wasEnqueued = buffer.conditionallyEnqueue(createUnfocusEvent("note-1", 1000L))

          it("THEN UNFOCUS should be dropped") {
            wasEnqueued shouldBe false
          }

          describe("WHEN getNoteInOpenFocusFromBufferOrNull is called") {
            val result = buffer.getNoteInOpenFocusFromBufferOrNull()

            it("THEN should return null") {
              result.shouldBeNull()
            }
          }
        }
      }

      describe("GIVEN buffer after all windows have been removed") {
        val buffer = VisitSequenceBuffer(outFactory, VisitationHistoryConfigImpl.defaultForTests(), eventEmitter = null)

        buffer.conditionallyEnqueue(createFocusEvent("note-1", 1000L))
        buffer.conditionallyEnqueue(createUnfocusEvent("note-1", 1500L))

        buffer.getAndRemoveClosedFocusWindows()

        describe("WHEN getNoteInOpenFocusFromBufferOrNull is called") {
          val result = buffer.getNoteInOpenFocusFromBufferOrNull()

          it("THEN should return null (buffer is empty after removal)") {
            result.shouldBeNull()
          }
        }
      }
    }
  })
