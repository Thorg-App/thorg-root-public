package com.thorg.core.visitHistory.unit.visitSequenceBuffer

import com.asgard.core.out.LogLevel
import com.asgard.testTools.describe_spec.AfterTestLogLevelVerifyConfig
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.describe_spec.AsgardDescribeSpecConfig
import com.thorg.core.visitHistory.impl.VisitationHistoryConfigImpl
import com.thorg.core.visitHistory.impl.processing.resolved.impl.sequenceBasedProcessor.VisitSequenceBuffer
import com.thorg.core.visitHistory.unit.singleIterationProcessor.createFocusEvent
import com.thorg.core.visitHistory.unit.singleIterationProcessor.createUnfocusEvent
import com.thorg.visitHistory.extensions.defaultForTests
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.shouldBe

/**
 * Unit tests for [VisitSequenceBuffer.getLastEnqueuedToBufferTimestamp].
 *
 * Tests the method that returns the timestamp of the last successfully enqueued event.
 */
class VisitSequenceBuffer_GetLastEnqueuedToBufferTimestamp_Test :
  AsgardDescribeSpec(
    config =
      AsgardDescribeSpecConfig(
        afterTestLogLevelVerifyConfig = AfterTestLogLevelVerifyConfig.ERROR_AND_ABOVE,
        autoClearOutLinesAfterTest = true,
      ),
  ) {
  init {

    describe("VisitSequenceBuffer.getLastEnqueuedToBufferTimestamp") {

      describe("GIVEN a newly created buffer") {
        val buffer = VisitSequenceBuffer(outFactory, VisitationHistoryConfigImpl.defaultForTests(), eventEmitter = null)

        describe("WHEN getLastEnqueuedToBufferTimestamp is called") {
          val timestamp = buffer.getLastEnqueuedToBufferTimestamp()

          it("THEN should return 0 (no events enqueued yet)") {
            timestamp shouldBe 0L
          }
        }
      }

      describe("GIVEN buffer after enqueueing one event") {
        val buffer = VisitSequenceBuffer(outFactory, VisitationHistoryConfigImpl.defaultForTests(), eventEmitter = null)
        val eventTimestamp = 1000L

        buffer.conditionallyEnqueue(createFocusEvent("note-1", eventTimestamp))

        describe("WHEN getLastEnqueuedToBufferTimestamp is called") {
          val timestamp = buffer.getLastEnqueuedToBufferTimestamp()

          it("THEN should return the event timestamp") {
            timestamp shouldBe eventTimestamp
          }
        }
      }

      describe("GIVEN buffer after enqueueing multiple events") {
        val buffer = VisitSequenceBuffer(outFactory, VisitationHistoryConfigImpl.defaultForTests(), eventEmitter = null)

        buffer.conditionallyEnqueue(createFocusEvent("note-1", 1000L))
        buffer.conditionallyEnqueue(createUnfocusEvent("note-1", 1500L))
        buffer.conditionallyEnqueue(createFocusEvent("note-2", 2000L))
        val lastTimestamp = 2500L
        buffer.conditionallyEnqueue(createUnfocusEvent("note-2", lastTimestamp))

        describe("WHEN getLastEnqueuedToBufferTimestamp is called") {
          val timestamp = buffer.getLastEnqueuedToBufferTimestamp()

          it("THEN should return the most recent event timestamp") {
            timestamp shouldBe lastTimestamp
          }
        }
      }

      describe("GIVEN buffer after removing events") {
        val buffer = VisitSequenceBuffer(outFactory, VisitationHistoryConfigImpl.defaultForTests(), eventEmitter = null)

        buffer.conditionallyEnqueue(createFocusEvent("note-1", 1000L))
        val lastEnqueuedTimestamp = 1500L
        buffer.conditionallyEnqueue(createUnfocusEvent("note-1", lastEnqueuedTimestamp))

        buffer.getAndRemoveClosedFocusWindows()

        describe("WHEN getLastEnqueuedToBufferTimestamp is called") {
          val timestamp = buffer.getLastEnqueuedToBufferTimestamp()

          it("THEN should still return last enqueued timestamp (removal does not reset it)") {
            timestamp shouldBe lastEnqueuedTimestamp
          }
        }
      }

      describe("GIVEN buffer when event is rejected (out of order)") {
        val buffer = VisitSequenceBuffer(outFactory, VisitationHistoryConfigImpl.defaultForTests(), eventEmitter = null)

        buffer.conditionallyEnqueue(createFocusEvent("note-1", 2000L))

        describe("WHEN attempting to enqueue earlier event") {
          it("THEN event should be rejected") {
            clearOutLines() // Clear before the rejection attempt
            val wasEnqueued = buffer.conditionallyEnqueue(createFocusEvent("note-2", 1000L))
            wasEnqueued shouldBe false
          }

          it("THEN should log WARN about rejecting out-of-order event") {
            clearOutLines() // Clear before the rejection attempt
            buffer.conditionallyEnqueue(createFocusEvent("note-3", 1000L)) // Attempt rejection again

            val outLines = getOutLines()
            val warnMessages = outLines.filter { it.logLevel == LogLevel.WARN }.map { it.message }
            warnMessages shouldContain "rejecting_out_of_order_event"
          }

          describe("WHEN getLastEnqueuedToBufferTimestamp is called") {
            val timestamp = buffer.getLastEnqueuedToBufferTimestamp()

            it("THEN should return the previous valid timestamp (not the rejected one)") {
              timestamp shouldBe 2000L
            }
          }
        }
      }

      describe("GIVEN buffer when UNFOCUS is rejected (no matching focus)") {
        val buffer = VisitSequenceBuffer(outFactory, VisitationHistoryConfigImpl.defaultForTests(), eventEmitter = null)

        describe("WHEN attempting to enqueue UNFOCUS without prior FOCUS") {
          val wasEnqueued = buffer.conditionallyEnqueue(createUnfocusEvent("note-1", 1000L))

          it("THEN event should be rejected") {
            wasEnqueued shouldBe false
          }

          describe("WHEN getLastEnqueuedToBufferTimestamp is called") {
            val timestamp = buffer.getLastEnqueuedToBufferTimestamp()

            it("THEN should still return 0 (no successful enqueues)") {
              timestamp shouldBe 0L
            }
          }
        }
      }

      describe("GIVEN buffer with events at same timestamp") {
        val buffer = VisitSequenceBuffer(outFactory, VisitationHistoryConfigImpl.defaultForTests(), eventEmitter = null)
        val sameTimestamp = 1000L

        buffer.conditionallyEnqueue(createFocusEvent("note-1", sameTimestamp))
        buffer.conditionallyEnqueue(createUnfocusEvent("note-1", sameTimestamp))

        describe("WHEN getLastEnqueuedToBufferTimestamp is called") {
          val timestamp = buffer.getLastEnqueuedToBufferTimestamp()

          it("THEN should return the shared timestamp") {
            timestamp shouldBe sameTimestamp
          }
        }
      }

      describe("GIVEN buffer after auto-unfocus injection") {
        val buffer = VisitSequenceBuffer(outFactory, VisitationHistoryConfigImpl.defaultForTests(), eventEmitter = null)

        buffer.conditionallyEnqueue(createFocusEvent("note-1", 1000L))
        val switchTimestamp = 2000L
        buffer.conditionallyEnqueue(createFocusEvent("note-2", switchTimestamp))

        describe("WHEN getLastEnqueuedToBufferTimestamp is called") {
          val timestamp = buffer.getLastEnqueuedToBufferTimestamp()

          it("THEN should return timestamp of last event (FOCUS on note-2)") {
            timestamp shouldBe switchTimestamp
          }
        }
      }
    }
  }
}
