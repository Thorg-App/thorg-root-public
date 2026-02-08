package com.thorg.core.visitHistory.unit.visitSequenceBuffer

import com.asgard.core.util.time.FakeNowProvider
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.thorg.core.visitHistory.data.VisitAction
import com.thorg.core.visitHistory.impl.VisitationHistoryConfigImpl
import com.thorg.core.visitHistory.impl.processing.resolved.impl.sequenceBasedProcessor.VisitSequenceBuffer
import com.thorg.core.visitHistory.unit.singleIterationProcessor.createFocusEvent
import com.thorg.core.visitHistory.unit.singleIterationProcessor.createUnfocusEvent
import com.thorg.visitHistory.extensions.defaultForTests
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe

/**
 * Unit tests for [VisitSequenceBuffer.close].
 *
 * Tests the close method which injects a final UNFOCUS event if there's an open focus window.
 */
class VisitSequenceBuffer_Close_Test :
  AsgardDescribeSpec({

    describe("VisitSequenceBuffer.close") {

      describe("GIVEN empty buffer") {
        val buffer = VisitSequenceBuffer(outFactory, VisitationHistoryConfigImpl.defaultForTests(), eventEmitter = null)

        describe("WHEN close is called") {
          buffer.close()

          it("THEN buffer should remain empty (no unfocus to inject)") {
            buffer.isEmpty() shouldBe true
          }

          it("THEN no open focus window should exist") {
            buffer.getNoteInOpenFocusFromBufferOrNull().shouldBeNull()
          }
        }
      }

      describe("GIVEN buffer with open FOCUS") {
        val fakeNowProvider = FakeNowProvider()
        val buffer =
          VisitSequenceBuffer(
            outFactory,
            VisitationHistoryConfigImpl.defaultForTests(),
            eventEmitter = null,
            nowProvider = fakeNowProvider,
          )
        val noteId = "note-with-focus"

        buffer.conditionallyEnqueue(createFocusEvent(noteId, 1000L))

        describe("WHEN close is called") {
          val closeTime = 5000L
          fakeNowProvider.setCurrentMillis(closeTime)

          buffer.close()

          it("THEN should inject UNFOCUS event") {
            buffer.size shouldBe 2
          }

          it("THEN last event should be UNFOCUS") {
            val lastEvent = buffer.last()
            lastEvent.action shouldBe VisitAction.UNFOCUS
            lastEvent.noteId shouldBe noteId
          }

          it("THEN UNFOCUS timestamp should be current time") {
            val lastEvent = buffer.last()
            lastEvent.timestampMillisSinceEpoch shouldBe closeTime
          }

          it("THEN no open focus window should exist after close") {
            buffer.getNoteInOpenFocusFromBufferOrNull().shouldBeNull()
          }
        }
      }

      describe("GIVEN buffer with closed window (FOCUS+UNFOCUS)") {
        val buffer = VisitSequenceBuffer(outFactory, VisitationHistoryConfigImpl.defaultForTests(), eventEmitter = null)
        val noteId = "note-closed"

        buffer.conditionallyEnqueue(createFocusEvent(noteId, 1000L))
        buffer.conditionallyEnqueue(createUnfocusEvent(noteId, 1500L))

        describe("WHEN close is called") {
          buffer.close()

          it("THEN should not inject additional UNFOCUS (window already closed)") {
            buffer.size shouldBe 2
          }

          it("THEN last event should still be original UNFOCUS") {
            val lastEvent = buffer.last()
            lastEvent.action shouldBe VisitAction.UNFOCUS
            lastEvent.timestampMillisSinceEpoch shouldBe 1500L
          }
        }
      }

      describe("GIVEN buffer with multiple closed windows and open focus") {
        val fakeNowProvider = FakeNowProvider()
        val buffer =
          VisitSequenceBuffer(
            outFactory,
            VisitationHistoryConfigImpl.defaultForTests(),
            eventEmitter = null,
            nowProvider = fakeNowProvider,
          )

        buffer.conditionallyEnqueue(createFocusEvent("note-1", 1000L))
        buffer.conditionallyEnqueue(createUnfocusEvent("note-1", 1500L))
        buffer.conditionallyEnqueue(createFocusEvent("note-2", 2000L))
        buffer.conditionallyEnqueue(createUnfocusEvent("note-2", 2500L))
        buffer.conditionallyEnqueue(createFocusEvent("note-3", 3000L))

        describe("WHEN close is called") {
          val closeTime = 8000L
          fakeNowProvider.setCurrentMillis(closeTime)

          buffer.close()

          it("THEN should inject UNFOCUS only for open focus (note-3)") {
            buffer.size shouldBe 6
          }

          it("THEN last event should be UNFOCUS for note-3") {
            val lastEvent = buffer.last()
            lastEvent.action shouldBe VisitAction.UNFOCUS
            lastEvent.noteId shouldBe "note-3"
            lastEvent.timestampMillisSinceEpoch shouldBe closeTime
          }
        }
      }

      describe("GIVEN buffer WHEN close is called with time progression") {
        val fakeNowProvider = FakeNowProvider()
        val buffer =
          VisitSequenceBuffer(
            outFactory,
            VisitationHistoryConfigImpl.defaultForTests(),
            eventEmitter = null,
            nowProvider = fakeNowProvider,
          )

        val focusTime = 1000L
        fakeNowProvider.setCurrentMillis(focusTime)
        buffer.conditionallyEnqueue(createFocusEvent("note-1", focusTime))

        describe("WHEN time advances and close is called") {
          val closeTime = 10000L
          fakeNowProvider.setCurrentMillis(closeTime)

          buffer.close()

          it("THEN injected UNFOCUS should have current time (not focus time)") {
            val lastEvent = buffer.last()
            lastEvent.timestampMillisSinceEpoch shouldBe closeTime
          }

          it("THEN session duration should be (closeTime - focusTime)") {
            val focusEvent = buffer.getSnapshotBufferToTests()[0]
            val unfocusEvent = buffer.getSnapshotBufferToTests()[1]

            val duration = unfocusEvent.timestampMillisSinceEpoch - focusEvent.timestampMillisSinceEpoch
            duration shouldBe (closeTime - focusTime)
          }
        }
      }

      describe("GIVEN buffer after getAndRemoveClosedFocusWindows") {
        val buffer = VisitSequenceBuffer(outFactory, VisitationHistoryConfigImpl.defaultForTests(), eventEmitter = null)

        buffer.conditionallyEnqueue(createFocusEvent("note-1", 1000L))
        buffer.conditionallyEnqueue(createUnfocusEvent("note-1", 1500L))

        buffer.getAndRemoveClosedFocusWindows()

        describe("WHEN close is called on empty buffer") {
          buffer.close()

          it("THEN should remain empty (nothing to close)") {
            buffer.isEmpty() shouldBe true
          }
        }
      }

      describe("Multiple FOCUS events for same note") {
        val fakeNowProvider = FakeNowProvider()
        val buffer =
          VisitSequenceBuffer(
            outFactory,
            VisitationHistoryConfigImpl.defaultForTests(),
            eventEmitter = null,
            nowProvider = fakeNowProvider,
          )
        val noteId = "note-multi-focus"

        buffer.conditionallyEnqueue(createFocusEvent(noteId, 1000L))
        buffer.conditionallyEnqueue(createFocusEvent(noteId, 1500L))
        buffer.conditionallyEnqueue(createFocusEvent(noteId, 2000L))

        describe("WHEN close is called") {
          val closeTime = 5000L
          fakeNowProvider.setCurrentMillis(closeTime)

          buffer.close()

          it("THEN should inject one UNFOCUS for the open focus") {
            buffer.size shouldBe 4
          }

          it("THEN last event should be UNFOCUS for the note") {
            val lastEvent = buffer.last()
            lastEvent.action shouldBe VisitAction.UNFOCUS
            lastEvent.noteId shouldBe noteId
            lastEvent.timestampMillisSinceEpoch shouldBe closeTime
          }
        }
      }

      describe("Close with note switching scenario") {
        val fakeNowProvider = FakeNowProvider()
        val buffer =
          VisitSequenceBuffer(
            outFactory,
            VisitationHistoryConfigImpl.defaultForTests(),
            eventEmitter = null,
            nowProvider = fakeNowProvider,
          )

        buffer.conditionallyEnqueue(createFocusEvent("note-1", 1000L))
        buffer.conditionallyEnqueue(createFocusEvent("note-2", 2000L))

        describe("WHEN close is called") {
          val closeTime = 7000L
          fakeNowProvider.setCurrentMillis(closeTime)

          buffer.close()

          it("THEN should inject UNFOCUS for currently open note (note-2)") {
            val lastEvent = buffer.last()
            lastEvent.action shouldBe VisitAction.UNFOCUS
            lastEvent.noteId shouldBe "note-2"
            lastEvent.timestampMillisSinceEpoch shouldBe closeTime
          }

          it("THEN buffer should contain auto-unfocus for note-1 and final unfocus for note-2") {
            buffer.size shouldBe 4
            val snapshot = buffer.getSnapshotBufferToTests()

            snapshot[0].noteId shouldBe "note-1"
            snapshot[0].action shouldBe VisitAction.FOCUS

            snapshot[1].noteId shouldBe "note-1"
            snapshot[1].action shouldBe VisitAction.UNFOCUS

            snapshot[2].noteId shouldBe "note-2"
            snapshot[2].action shouldBe VisitAction.FOCUS

            snapshot[3].noteId shouldBe "note-2"
            snapshot[3].action shouldBe VisitAction.UNFOCUS
          }
        }
      }
    }
  })
