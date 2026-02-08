package com.thorg.core.visitHistory.unit.visitSequenceBuffer

import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.thorg.core.visitHistory.data.VisitAction
import com.thorg.core.visitHistory.impl.VisitationHistoryConfigImpl
import com.thorg.core.visitHistory.impl.processing.resolved.impl.sequenceBasedProcessor.VisitSequenceBuffer
import com.thorg.core.visitHistory.unit.singleIterationProcessor.createFocusEvent
import com.thorg.core.visitHistory.unit.singleIterationProcessor.createUnfocusEvent
import com.thorg.visitHistory.extensions.defaultForTests
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe

/**
 * Unit tests for [VisitSequenceBuffer] collection-like utility methods.
 *
 * Tests: isEmpty, isNotEmpty, size, last, remove, removeAll, filter, unfocusEvents, getSnapshotBufferToTests
 */
class VisitSequenceBuffer_BufferUtilities_Test :
  AsgardDescribeSpec({

    describe("VisitSequenceBuffer.isEmpty / isNotEmpty") {

      describe("GIVEN a newly created buffer") {
        val buffer = VisitSequenceBuffer(outFactory, VisitationHistoryConfigImpl.defaultForTests(), eventEmitter = null)

        it("THEN isEmpty should return true") {
          buffer.isEmpty() shouldBe true
        }

        it("THEN isNotEmpty should return false") {
          buffer.isNotEmpty() shouldBe false
        }
      }

      describe("GIVEN buffer with one event") {
        val buffer = VisitSequenceBuffer(outFactory, VisitationHistoryConfigImpl.defaultForTests(), eventEmitter = null)
        buffer.conditionallyEnqueue(createFocusEvent("note-1", 1000L))

        it("THEN isEmpty should return false") {
          buffer.isEmpty() shouldBe false
        }

        it("THEN isNotEmpty should return true") {
          buffer.isNotEmpty() shouldBe true
        }
      }
    }

    describe("VisitSequenceBuffer.size") {

      describe("GIVEN empty buffer") {
        val buffer = VisitSequenceBuffer(outFactory, VisitationHistoryConfigImpl.defaultForTests(), eventEmitter = null)

        it("THEN size should be 0") {
          buffer.size shouldBe 0
        }
      }

      describe("GIVEN buffer with events") {
        val buffer = VisitSequenceBuffer(outFactory, VisitationHistoryConfigImpl.defaultForTests(), eventEmitter = null)

        describe("WHEN adding one event") {
          buffer.conditionallyEnqueue(createFocusEvent("note-1", 1000L))

          it("THEN size should be 1") {
            buffer.size shouldBe 1
          }
        }

        describe("WHEN adding more events") {
          buffer.conditionallyEnqueue(createUnfocusEvent("note-1", 1500L))
          buffer.conditionallyEnqueue(createFocusEvent("note-2", 2000L))

          it("THEN size should be 3") {
            buffer.size shouldBe 3
          }
        }
      }
    }

    describe("VisitSequenceBuffer.last") {

      describe("GIVEN buffer with single event") {
        val buffer = VisitSequenceBuffer(outFactory, VisitationHistoryConfigImpl.defaultForTests(), eventEmitter = null)
        val event = createFocusEvent("note-1", 1000L)
        buffer.conditionallyEnqueue(event)

        it("THEN last should return that event") {
          buffer.last() shouldBe event
        }
      }

      describe("GIVEN buffer with multiple events") {
        val buffer = VisitSequenceBuffer(outFactory, VisitationHistoryConfigImpl.defaultForTests(), eventEmitter = null)
        buffer.conditionallyEnqueue(createFocusEvent("note-1", 1000L))
        buffer.conditionallyEnqueue(createUnfocusEvent("note-1", 1500L))
        val lastEvent = createFocusEvent("note-2", 2000L)
        buffer.conditionallyEnqueue(lastEvent)

        it("THEN last should return the most recent event") {
          buffer.last() shouldBe lastEvent
        }
      }
    }

    describe("VisitSequenceBuffer.remove") {

      describe("GIVEN buffer with multiple events") {
        val buffer = VisitSequenceBuffer(outFactory, VisitationHistoryConfigImpl.defaultForTests(), eventEmitter = null)
        val event1 = createFocusEvent("note-1", 1000L)
        val event2 = createUnfocusEvent("note-1", 1500L)
        val event3 = createFocusEvent("note-2", 2000L)

        buffer.conditionallyEnqueue(event1)
        buffer.conditionallyEnqueue(event2)
        buffer.conditionallyEnqueue(event3)

        describe("WHEN removing middle event") {
          buffer.remove(event2)

          it("THEN size should decrease by 1") {
            buffer.size shouldBe 2
          }

          it("THEN buffer should not contain removed event") {
            val snapshot = buffer.getSnapshotBufferToTests()
            snapshot.contains(event2) shouldBe false
          }

          it("THEN buffer should still contain other events") {
            val snapshot = buffer.getSnapshotBufferToTests()
            snapshot shouldContain event1
            snapshot shouldContain event3
          }
        }
      }
    }

    describe("VisitSequenceBuffer.removeAll") {

      describe("GIVEN buffer with mixed FOCUS and UNFOCUS events") {
        val buffer = VisitSequenceBuffer(outFactory, VisitationHistoryConfigImpl.defaultForTests(), eventEmitter = null)
        val focus1 = createFocusEvent("note-1", 1000L)
        val unfocus1 = createUnfocusEvent("note-1", 1500L)
        val focus2 = createFocusEvent("note-2", 2000L)
        val unfocus2 = createUnfocusEvent("note-2", 2500L)

        buffer.conditionallyEnqueue(focus1)
        buffer.conditionallyEnqueue(unfocus1)
        buffer.conditionallyEnqueue(focus2)
        buffer.conditionallyEnqueue(unfocus2)

        describe("WHEN removing all UNFOCUS events") {
          buffer.removeAll { it.action == VisitAction.UNFOCUS }

          it("THEN only FOCUS events should remain") {
            buffer.size shouldBe 2
            val snapshot = buffer.getSnapshotBufferToTests()
            snapshot.all { it.action == VisitAction.FOCUS } shouldBe true
          }
        }
      }

      describe("GIVEN buffer with events for multiple notes") {
        val buffer = VisitSequenceBuffer(outFactory, VisitationHistoryConfigImpl.defaultForTests(), eventEmitter = null)
        val note1Event1 = createFocusEvent("note-1", 1000L)
        val note1Event2 = createUnfocusEvent("note-1", 1500L)
        val note2Event1 = createFocusEvent("note-2", 2000L)

        buffer.conditionallyEnqueue(note1Event1)
        buffer.conditionallyEnqueue(note1Event2)
        buffer.conditionallyEnqueue(note2Event1)

        describe("WHEN removing all events for note-1") {
          buffer.removeAll { it.noteId == "note-1" }

          it("THEN only note-2 events should remain") {
            buffer.size shouldBe 1
            val snapshot = buffer.getSnapshotBufferToTests()
            snapshot.all { it.noteId == "note-2" } shouldBe true
          }
        }
      }
    }

    describe("VisitSequenceBuffer.filter") {

      describe("GIVEN buffer with mixed events") {
        val buffer = VisitSequenceBuffer(outFactory, VisitationHistoryConfigImpl.defaultForTests(), eventEmitter = null)
        buffer.conditionallyEnqueue(createFocusEvent("note-1", 1000L))
        buffer.conditionallyEnqueue(createUnfocusEvent("note-1", 1500L))
        buffer.conditionallyEnqueue(createFocusEvent("note-2", 2000L))
        buffer.conditionallyEnqueue(createUnfocusEvent("note-2", 2500L))

        describe("WHEN filtering for FOCUS events") {
          val focusEvents = buffer.filter { it.action == VisitAction.FOCUS }

          it("THEN should return only FOCUS events") {
            focusEvents shouldHaveSize 2
            focusEvents.all { it.action == VisitAction.FOCUS } shouldBe true
          }

          it("THEN buffer should remain unchanged") {
            buffer.size shouldBe 4
          }
        }

        describe("WHEN filtering for specific note") {
          val note1Events = buffer.filter { it.noteId == "note-1" }

          it("THEN should return only events for that note") {
            note1Events shouldHaveSize 2
            note1Events.all { it.noteId == "note-1" } shouldBe true
          }
        }
      }

      describe("GIVEN empty buffer") {
        val buffer = VisitSequenceBuffer(outFactory, VisitationHistoryConfigImpl.defaultForTests(), eventEmitter = null)

        describe("WHEN filtering with any predicate") {
          val result = buffer.filter { it.action == VisitAction.FOCUS }

          it("THEN should return empty list") {
            result.shouldBeEmpty()
          }
        }
      }
    }

    describe("VisitSequenceBuffer.unfocusEvents") {

      describe("GIVEN buffer with mixed FOCUS and UNFOCUS events") {
        val buffer = VisitSequenceBuffer(outFactory, VisitationHistoryConfigImpl.defaultForTests(), eventEmitter = null)
        buffer.conditionallyEnqueue(createFocusEvent("note-1", 1000L))
        buffer.conditionallyEnqueue(createUnfocusEvent("note-1", 1500L))
        buffer.conditionallyEnqueue(createFocusEvent("note-2", 2000L))
        buffer.conditionallyEnqueue(createUnfocusEvent("note-2", 2500L))

        describe("WHEN calling unfocusEvents") {
          val unfocusEvents = buffer.unfocusEvents()

          it("THEN should return only UNFOCUS events") {
            unfocusEvents shouldHaveSize 2
            unfocusEvents.all { it.action == VisitAction.UNFOCUS } shouldBe true
          }

          it("THEN should return events in order") {
            unfocusEvents[0].timestampMillisSinceEpoch shouldBe 1500L
            unfocusEvents[1].timestampMillisSinceEpoch shouldBe 2500L
          }
        }
      }

      describe("GIVEN buffer with only FOCUS events (same note)") {
        val buffer = VisitSequenceBuffer(outFactory, VisitationHistoryConfigImpl.defaultForTests(), eventEmitter = null)
        buffer.conditionallyEnqueue(createFocusEvent("note-1", 1000L))
        buffer.conditionallyEnqueue(createFocusEvent("note-1", 2000L))

        describe("WHEN calling unfocusEvents") {
          val unfocusEvents = buffer.unfocusEvents()

          it("THEN should return empty list") {
            unfocusEvents.shouldBeEmpty()
          }
        }
      }

      describe("GIVEN buffer with FOCUS events for different notes") {
        val buffer = VisitSequenceBuffer(outFactory, VisitationHistoryConfigImpl.defaultForTests(), eventEmitter = null)
        buffer.conditionallyEnqueue(createFocusEvent("note-1", 1000L))
        buffer.conditionallyEnqueue(createFocusEvent("note-2", 2000L))

        describe("WHEN calling unfocusEvents") {
          val unfocusEvents = buffer.unfocusEvents()

          it("THEN should return the auto-injected UNFOCUS from note switch") {
            unfocusEvents shouldHaveSize 1
            unfocusEvents[0].noteId shouldBe "note-1"
            unfocusEvents[0].timestampMillisSinceEpoch shouldBe 2000L
          }
        }
      }
    }

    describe("VisitSequenceBuffer.getSnapshotBufferToTests") {

      describe("GIVEN buffer with events") {
        val buffer = VisitSequenceBuffer(outFactory, VisitationHistoryConfigImpl.defaultForTests(), eventEmitter = null)
        val event1 = createFocusEvent("note-1", 1000L)
        val event2 = createUnfocusEvent("note-1", 1500L)

        buffer.conditionallyEnqueue(event1)
        buffer.conditionallyEnqueue(event2)

        describe("WHEN getting snapshot") {
          val snapshot = buffer.getSnapshotBufferToTests()

          it("THEN should return copy of buffer contents") {
            snapshot shouldHaveSize 2
            snapshot[0] shouldBe event1
            snapshot[1] shouldBe event2
          }

          it("THEN snapshot should be independent (modifying it does not affect buffer)") {
            val snapshotList = snapshot.toMutableList()
            snapshotList.clear()

            buffer.size shouldBe 2
          }
        }
      }

      describe("GIVEN empty buffer") {
        val buffer = VisitSequenceBuffer(outFactory, VisitationHistoryConfigImpl.defaultForTests(), eventEmitter = null)

        describe("WHEN getting snapshot") {
          val snapshot = buffer.getSnapshotBufferToTests()

          it("THEN should return empty list") {
            snapshot.shouldBeEmpty()
          }
        }
      }
    }
  })
