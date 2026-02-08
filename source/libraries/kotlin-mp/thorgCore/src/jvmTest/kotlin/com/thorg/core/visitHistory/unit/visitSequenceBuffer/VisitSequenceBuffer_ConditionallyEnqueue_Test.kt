package com.thorg.core.visitHistory.unit.visitSequenceBuffer

import com.asgard.testTools.describe_spec.AfterTestLogLevelVerifyConfig
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.describe_spec.AsgardDescribeSpecConfig
import com.thorg.core.visitHistory.data.VisitAction
import com.thorg.core.visitHistory.impl.VisitationHistoryConfigImpl
import com.thorg.core.visitHistory.impl.processing.resolved.impl.sequenceBasedProcessor.VisitSequenceBuffer
import com.thorg.core.visitHistory.unit.singleIterationProcessor.createFocusEvent
import com.thorg.core.visitHistory.unit.singleIterationProcessor.createUnfocusEvent
import com.thorg.visitHistory.extensions.defaultForTests
import io.kotest.matchers.shouldBe

/**
 * Unit tests for [VisitSequenceBuffer.conditionallyEnqueue].
 *
 * This is the core method with the most complex behavior:
 * - Out-of-order event rejection
 * - Auto-unfocus injection on note switch
 * - Dropping unfocus without matching focus
 * - Successful enqueue scenarios
 *
 * Note: This test intentionally triggers WARN logs (out-of-order rejection, unfocus without focus),
 * so we configure to allow ERROR and above only.
 */
class VisitSequenceBuffer_ConditionallyEnqueue_Test :
  AsgardDescribeSpec(
    config =
      AsgardDescribeSpecConfig(
        afterTestLogLevelVerifyConfig = AfterTestLogLevelVerifyConfig.ERROR_AND_ABOVE,
      ),
    body = {

      describe("VisitSequenceBuffer.conditionallyEnqueue") {

        describe("GIVEN empty buffer") {

          describe("WHEN enqueueing FOCUS event") {
            val buffer = VisitSequenceBuffer(outFactory, VisitationHistoryConfigImpl.defaultForTests(), eventEmitter = null)
            val noteId = "note-1"
            val timestamp = 1000L

            val result = buffer.conditionallyEnqueue(createFocusEvent(noteId, timestamp))

            it("THEN should return true (success)") {
              result shouldBe true
            }

            it("THEN buffer should contain the event") {
              buffer.size shouldBe 1
              buffer.last().noteId shouldBe noteId
              buffer.last().action shouldBe VisitAction.FOCUS
            }

            it("THEN last timestamp should be updated") {
              buffer.getLastEnqueuedToBufferTimestamp() shouldBe timestamp
            }
          }

          describe("WHEN enqueueing UNFOCUS event (no matching focus)") {
            val buffer = VisitSequenceBuffer(outFactory, VisitationHistoryConfigImpl.defaultForTests(), eventEmitter = null)
            val result = buffer.conditionallyEnqueue(createUnfocusEvent("note-1", 1000L))

            it("THEN should return false (dropped)") {
              result shouldBe false
            }

            it("THEN buffer should remain empty") {
              buffer.isEmpty() shouldBe true
            }

            it("THEN last timestamp should remain 0") {
              buffer.getLastEnqueuedToBufferTimestamp() shouldBe 0L
            }
          }
        }

        describe("GIVEN buffer with FOCUS event") {
          val noteId = "note-1"

          describe("WHEN enqueueing UNFOCUS for same note") {
            val buffer = VisitSequenceBuffer(outFactory, VisitationHistoryConfigImpl.defaultForTests(), eventEmitter = null)
            buffer.conditionallyEnqueue(createFocusEvent(noteId, 1000L))

            val result = buffer.conditionallyEnqueue(createUnfocusEvent(noteId, 1500L))

            it("THEN should return true (success)") {
              result shouldBe true
            }

            it("THEN buffer should contain both events") {
              buffer.size shouldBe 2
            }

            it("THEN last event should be UNFOCUS") {
              buffer.last().action shouldBe VisitAction.UNFOCUS
            }
          }

          describe("WHEN enqueueing UNFOCUS for different note") {
            val buffer = VisitSequenceBuffer(outFactory, VisitationHistoryConfigImpl.defaultForTests(), eventEmitter = null)
            buffer.conditionallyEnqueue(createFocusEvent(noteId, 1000L))

            val result = buffer.conditionallyEnqueue(createUnfocusEvent("note-2", 1500L))

            it("THEN should return false (dropped - no matching focus for note-2)") {
              result shouldBe false
            }

            it("THEN buffer should still contain only the original FOCUS") {
              buffer.size shouldBe 1
              buffer.last().action shouldBe VisitAction.FOCUS
              buffer.last().noteId shouldBe noteId
            }
          }
        }

        describe("Auto-unfocus injection on note switch") {

          describe("GIVEN buffer with FOCUS on note-1 WHEN enqueueing FOCUS on note-2") {
            val buffer = VisitSequenceBuffer(outFactory, VisitationHistoryConfigImpl.defaultForTests(), eventEmitter = null)
            val note1 = "note-1"
            val note2 = "note-2"

            buffer.conditionallyEnqueue(createFocusEvent(note1, 1000L))
            val result = buffer.conditionallyEnqueue(createFocusEvent(note2, 2000L))

            it("THEN should return true (success)") {
              result shouldBe true
            }

            it("THEN should auto-inject UNFOCUS for note-1") {
              buffer.size shouldBe 3
            }

            it("THEN events should be in correct order: FOCUS(note-1), UNFOCUS(note-1), FOCUS(note-2)") {
              val snapshot = buffer.getSnapshotBufferToTests()
              snapshot[0].noteId shouldBe note1
              snapshot[0].action shouldBe VisitAction.FOCUS
              snapshot[0].timestampMillisSinceEpoch shouldBe 1000L

              snapshot[1].noteId shouldBe note1
              snapshot[1].action shouldBe VisitAction.UNFOCUS
              snapshot[1].timestampMillisSinceEpoch shouldBe 2000L

              snapshot[2].noteId shouldBe note2
              snapshot[2].action shouldBe VisitAction.FOCUS
              snapshot[2].timestampMillisSinceEpoch shouldBe 2000L
            }
          }

          describe("GIVEN buffer with FOCUS on note-1 WHEN enqueueing another FOCUS on same note") {
            val buffer = VisitSequenceBuffer(outFactory, VisitationHistoryConfigImpl.defaultForTests(), eventEmitter = null)
            val noteId = "note-1"

            buffer.conditionallyEnqueue(createFocusEvent(noteId, 1000L))
            val result = buffer.conditionallyEnqueue(createFocusEvent(noteId, 1500L))

            it("THEN should return true (success)") {
              result shouldBe true
            }

            it("THEN should NOT inject auto-unfocus (same note)") {
              buffer.size shouldBe 2
            }

            it("THEN both events should be FOCUS for same note") {
              val snapshot = buffer.getSnapshotBufferToTests()
              snapshot[0].action shouldBe VisitAction.FOCUS
              snapshot[0].noteId shouldBe noteId
              snapshot[1].action shouldBe VisitAction.FOCUS
              snapshot[1].noteId shouldBe noteId
            }
          }

          describe("GIVEN multiple sequential note switches") {
            val buffer = VisitSequenceBuffer(outFactory, VisitationHistoryConfigImpl.defaultForTests(), eventEmitter = null)

            buffer.conditionallyEnqueue(createFocusEvent("note-1", 1000L))
            buffer.conditionallyEnqueue(createFocusEvent("note-2", 2000L))
            buffer.conditionallyEnqueue(createFocusEvent("note-3", 3000L))

            it("THEN should auto-inject UNFOCUS for each switch") {
              buffer.size shouldBe 5
            }

            it("THEN events should be properly interleaved") {
              val snapshot = buffer.getSnapshotBufferToTests()
              snapshot[0].noteId shouldBe "note-1"
              snapshot[0].action shouldBe VisitAction.FOCUS

              snapshot[1].noteId shouldBe "note-1"
              snapshot[1].action shouldBe VisitAction.UNFOCUS

              snapshot[2].noteId shouldBe "note-2"
              snapshot[2].action shouldBe VisitAction.FOCUS

              snapshot[3].noteId shouldBe "note-2"
              snapshot[3].action shouldBe VisitAction.UNFOCUS

              snapshot[4].noteId shouldBe "note-3"
              snapshot[4].action shouldBe VisitAction.FOCUS
            }
          }
        }

        describe("Out-of-order event rejection") {

          describe("GIVEN buffer with event at timestamp 2000") {
            val buffer = VisitSequenceBuffer(outFactory, VisitationHistoryConfigImpl.defaultForTests(), eventEmitter = null)
            buffer.conditionallyEnqueue(createFocusEvent("note-1", 2000L))

            describe("WHEN attempting to enqueue event with older timestamp (1000)") {
              val result = buffer.conditionallyEnqueue(createFocusEvent("note-2", 1000L))

              it("THEN should return false (rejected)") {
                result shouldBe false
              }

              it("THEN buffer should only contain original event") {
                buffer.size shouldBe 1
                buffer.last().timestampMillisSinceEpoch shouldBe 2000L
              }

              it("THEN last timestamp should remain 2000") {
                buffer.getLastEnqueuedToBufferTimestamp() shouldBe 2000L
              }
            }
          }

          describe("GIVEN buffer with event at timestamp 1000") {
            val buffer = VisitSequenceBuffer(outFactory, VisitationHistoryConfigImpl.defaultForTests(), eventEmitter = null)
            buffer.conditionallyEnqueue(createFocusEvent("note-1", 1000L))

            describe("WHEN enqueueing event with equal timestamp") {
              val result = buffer.conditionallyEnqueue(createUnfocusEvent("note-1", 1000L))

              it("THEN should return true (equal timestamps allowed for FOCUS+UNFOCUS)") {
                result shouldBe true
              }

              it("THEN buffer should contain both events") {
                buffer.size shouldBe 2
              }
            }
          }

          describe("GIVEN buffer with event at timestamp 1000") {
            val buffer = VisitSequenceBuffer(outFactory, VisitationHistoryConfigImpl.defaultForTests(), eventEmitter = null)
            buffer.conditionallyEnqueue(createFocusEvent("note-1", 1000L))

            describe("WHEN enqueueing event with newer timestamp") {
              val result = buffer.conditionallyEnqueue(createUnfocusEvent("note-1", 1500L))

              it("THEN should return true (success)") {
                result shouldBe true
              }

              it("THEN buffer should contain both events") {
                buffer.size shouldBe 2
              }
            }
          }
        }

        describe("Enqueue after closed windows") {

          describe("GIVEN buffer with closed FOCUS+UNFOCUS pair") {
            val buffer = VisitSequenceBuffer(outFactory, VisitationHistoryConfigImpl.defaultForTests(), eventEmitter = null)
            buffer.conditionallyEnqueue(createFocusEvent("note-1", 1000L))
            buffer.conditionallyEnqueue(createUnfocusEvent("note-1", 1500L))

            describe("WHEN enqueueing new FOCUS") {
              val result = buffer.conditionallyEnqueue(createFocusEvent("note-2", 2000L))

              it("THEN should return true (success)") {
                result shouldBe true
              }

              it("THEN buffer should contain all three events") {
                buffer.size shouldBe 3
              }
            }
          }
        }

        describe("Complex scenarios") {

          describe("GIVEN buffer with multiple closed windows and open focus") {
            val buffer = VisitSequenceBuffer(outFactory, VisitationHistoryConfigImpl.defaultForTests(), eventEmitter = null)

            buffer.conditionallyEnqueue(createFocusEvent("note-1", 1000L))
            buffer.conditionallyEnqueue(createUnfocusEvent("note-1", 1500L))
            buffer.conditionallyEnqueue(createFocusEvent("note-2", 2000L))
            buffer.conditionallyEnqueue(createUnfocusEvent("note-2", 2500L))
            buffer.conditionallyEnqueue(createFocusEvent("note-3", 3000L))

            describe("WHEN enqueueing UNFOCUS for note-3") {
              val result = buffer.conditionallyEnqueue(createUnfocusEvent("note-3", 3500L))

              it("THEN should return true (success)") {
                result shouldBe true
              }

              it("THEN buffer should contain 6 events") {
                buffer.size shouldBe 6
              }
            }
          }

          describe("GIVEN empty buffer WHEN enqueueing sequence with note switches") {
            val buffer = VisitSequenceBuffer(outFactory, VisitationHistoryConfigImpl.defaultForTests(), eventEmitter = null)

            buffer.conditionallyEnqueue(createFocusEvent("note-1", 1000L))
            buffer.conditionallyEnqueue(createFocusEvent("note-2", 2000L))
            buffer.conditionallyEnqueue(createUnfocusEvent("note-2", 2500L))
            buffer.conditionallyEnqueue(createFocusEvent("note-3", 3000L))

            it("THEN should correctly track all windows") {
              buffer.size shouldBe 5

              val snapshot = buffer.getSnapshotBufferToTests()
              snapshot[0].noteId shouldBe "note-1"
              snapshot[0].action shouldBe VisitAction.FOCUS

              snapshot[1].noteId shouldBe "note-1"
              snapshot[1].action shouldBe VisitAction.UNFOCUS

              snapshot[2].noteId shouldBe "note-2"
              snapshot[2].action shouldBe VisitAction.FOCUS

              snapshot[3].noteId shouldBe "note-2"
              snapshot[3].action shouldBe VisitAction.UNFOCUS

              snapshot[4].noteId shouldBe "note-3"
              snapshot[4].action shouldBe VisitAction.FOCUS
            }
          }
        }

        describe("Edge cases") {

          describe("GIVEN buffer WHEN attempting to enqueue UNFOCUS after closed window") {
            val buffer = VisitSequenceBuffer(outFactory, VisitationHistoryConfigImpl.defaultForTests(), eventEmitter = null)
            val noteId = "note-1"

            buffer.conditionallyEnqueue(createFocusEvent(noteId, 1000L))
            buffer.conditionallyEnqueue(createUnfocusEvent(noteId, 1500L))

            describe("WHEN enqueueing another UNFOCUS for same note") {
              val result = buffer.conditionallyEnqueue(createUnfocusEvent(noteId, 2000L))

              it("THEN should return false (no open focus for this note)") {
                result shouldBe false
              }

              it("THEN buffer should still contain only the first pair") {
                buffer.size shouldBe 2
              }
            }
          }

          describe("GIVEN buffer with FOCUS WHEN enqueueing UNFOCUS then another UNFOCUS") {
            val buffer = VisitSequenceBuffer(outFactory, VisitationHistoryConfigImpl.defaultForTests(), eventEmitter = null)
            val noteId = "note-1"

            buffer.conditionallyEnqueue(createFocusEvent(noteId, 1000L))
            buffer.conditionallyEnqueue(createUnfocusEvent(noteId, 1500L))

            val result = buffer.conditionallyEnqueue(createUnfocusEvent(noteId, 2000L))

            it("THEN second UNFOCUS should be rejected") {
              result shouldBe false
            }
          }
        }
      }
    },
  )
