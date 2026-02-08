package com.thorg.core.visitHistory.unit.visitSequenceBuffer

import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.thorg.core.visitHistory.impl.VisitationHistoryConfigImpl
import com.thorg.core.visitHistory.impl.processing.resolved.impl.sequenceBasedProcessor.VisitSequenceBuffer
import com.thorg.core.visitHistory.unit.singleIterationProcessor.createFocusEvent
import com.thorg.core.visitHistory.unit.singleIterationProcessor.createUnfocusEvent
import com.thorg.visitHistory.extensions.defaultForTests
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe

/**
 * Unit tests for [VisitSequenceBuffer.getCurrentWindowState].
 *
 * Tests the method that returns the current window state, including any open focus window.
 */
class VisitSequenceBuffer_GetCurrentWindowState_Test :
  AsgardDescribeSpec({

    describe("VisitSequenceBuffer.getCurrentWindowState") {

      describe("GIVEN an empty buffer") {
        val buffer = VisitSequenceBuffer(outFactory, VisitationHistoryConfigImpl.defaultForTests(), eventEmitter = null)

        describe("WHEN getCurrentWindowState is called") {
          val windowState = buffer.getCurrentWindowState()

          it("THEN openFocusWindow should be null") {
            windowState.openFocusWindow.shouldBeNull()
          }
        }
      }

      describe("GIVEN buffer with single FOCUS event") {
        val buffer = VisitSequenceBuffer(outFactory, VisitationHistoryConfigImpl.defaultForTests(), eventEmitter = null)
        val noteId = "note-1"
        val timestamp = 1000L

        buffer.conditionallyEnqueue(createFocusEvent(noteId, timestamp))

        describe("WHEN getCurrentWindowState is called") {
          val windowState = buffer.getCurrentWindowState()

          it("THEN openFocusWindow should not be null") {
            windowState.openFocusWindow.shouldNotBeNull()
          }

          it("THEN openFocusWindow should have correct properties") {
            windowState.openFocusWindow!!.noteId shouldBe noteId
            windowState.openFocusWindow!!.latestFocusTimestampMillisSinceEpoch shouldBe timestamp
          }
        }
      }

      describe("GIVEN buffer with FOCUS+UNFOCUS pair (closed window)") {
        val buffer = VisitSequenceBuffer(outFactory, VisitationHistoryConfigImpl.defaultForTests(), eventEmitter = null)
        val noteId = "note-closed"

        buffer.conditionallyEnqueue(createFocusEvent(noteId, 1000L))
        buffer.conditionallyEnqueue(createUnfocusEvent(noteId, 1500L))

        describe("WHEN getCurrentWindowState is called") {
          val windowState = buffer.getCurrentWindowState()

          it("THEN openFocusWindow should be null (window is closed)") {
            windowState.openFocusWindow.shouldBeNull()
          }
        }
      }

      describe("GIVEN buffer with multiple FOCUS+UNFOCUS pairs and open FOCUS at end") {
        val buffer = VisitSequenceBuffer(outFactory, VisitationHistoryConfigImpl.defaultForTests(), eventEmitter = null)
        val closedNote1 = "note-closed-1"
        val closedNote2 = "note-closed-2"
        val openNote = "note-open"

        buffer.conditionallyEnqueue(createFocusEvent(closedNote1, 1000L))
        buffer.conditionallyEnqueue(createUnfocusEvent(closedNote1, 1500L))
        buffer.conditionallyEnqueue(createFocusEvent(closedNote2, 2000L))
        buffer.conditionallyEnqueue(createUnfocusEvent(closedNote2, 2500L))
        buffer.conditionallyEnqueue(createFocusEvent(openNote, 3000L))

        describe("WHEN getCurrentWindowState is called") {
          val windowState = buffer.getCurrentWindowState()

          it("THEN openFocusWindow should be the last FOCUS event") {
            windowState.openFocusWindow.shouldNotBeNull()
            windowState.openFocusWindow!!.noteId shouldBe openNote
            windowState.openFocusWindow!!.latestFocusTimestampMillisSinceEpoch shouldBe 3000L
          }
        }
      }

      describe("GIVEN buffer with only UNFOCUS events") {
        val buffer = VisitSequenceBuffer(outFactory, VisitationHistoryConfigImpl.defaultForTests(), eventEmitter = null)

        describe("WHEN UNFOCUS is enqueued (will be dropped but test the state anyway)") {
          val unfocusDropped = buffer.conditionallyEnqueue(createUnfocusEvent("note-1", 1000L))

          it("THEN UNFOCUS should be dropped") {
            unfocusDropped shouldBe false
          }

          describe("WHEN getCurrentWindowState is called on empty buffer") {
            val windowState = buffer.getCurrentWindowState()

            it("THEN openFocusWindow should be null") {
              windowState.openFocusWindow.shouldBeNull()
            }
          }
        }
      }

      describe("GIVEN buffer with multiple FOCUS events before any UNFOCUS") {
        val buffer = VisitSequenceBuffer(outFactory, VisitationHistoryConfigImpl.defaultForTests(), eventEmitter = null)

        buffer.conditionallyEnqueue(createFocusEvent("note-1", 1000L))
        buffer.conditionallyEnqueue(createFocusEvent("note-1", 1200L))
        buffer.conditionallyEnqueue(createFocusEvent("note-1", 1400L))

        describe("WHEN getCurrentWindowState is called") {
          val windowState = buffer.getCurrentWindowState()

          it("THEN openFocusWindow should be the last FOCUS event") {
            windowState.openFocusWindow.shouldNotBeNull()
            windowState.openFocusWindow!!.latestFocusTimestampMillisSinceEpoch shouldBe 1400L
          }
        }
      }
    }
  })
