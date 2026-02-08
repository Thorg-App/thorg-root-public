package com.thorg.core.visitHistory.unit.singleIterationProcessor

import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe

/**
 * Basic unit tests for [SingleIterationProcessor].
 *
 * Tests fundamental FOCUS+UNFOCUS pair processing.
 */
class SingleIterationProcessor_Basic_Test :
  AsgardDescribeSpec({

    describe("SingleIterationProcessor - Basic functionality") {

      describe("GIVEN an empty processor") {
        val (processor, nowProvider, writeChannel) = createTestProcessor(outFactory)
        val noteId = "test-note-1"

        describe("WHEN a FOCUS+UNFOCUS pair is enqueued and processed") {
          val focusTime = 1000L
          val unfocusTime = 1500L

          nowProvider.setCurrentMillis(focusTime)
          processor.enqueueEvent(createFocusEvent(noteId, focusTime))

          nowProvider.setCurrentMillis(unfocusTime)
          processor.enqueueEvent(createUnfocusEvent(noteId, unfocusTime))

          processor.processOnce()

          it("THEN one pair should be written") {
            writeChannel.writtenRequests shouldHaveSize 1
            writeChannel.writtenRequests[0].visitPair.focusTimestampMillis shouldBe focusTime
            writeChannel.writtenRequests[0].visitPair.unfocusTimestampMillis shouldBe unfocusTime
          }

          it("THEN buffer should be empty") {
            processor.isBufferEmpty() shouldBe true
          }
        }
      }

      describe("GIVEN an empty processor") {
        val (processor, nowProvider, writeChannel) = createTestProcessor(outFactory)
        val noteId = "test-note-2"

        describe("WHEN only a FOCUS event is enqueued (no UNFOCUS)") {
          val focusTime = 1000L

          nowProvider.setCurrentMillis(focusTime)
          processor.enqueueEvent(createFocusEvent(noteId, focusTime))

          processor.processOnce()

          it("THEN no pairs should be written") {
            writeChannel.writtenRequests.shouldBeEmpty()
          }

          it("THEN buffer should not be empty") {
            processor.isBufferEmpty() shouldBe false
          }

          it("THEN getCurrentBufferSessionNoteId should return the focused note") {
            processor.getCurrentOpenFocusWindowNoteId() shouldBe noteId
          }
        }
      }

      describe("GIVEN an empty processor") {
        val (processor, nowProvider, writeChannel) = createTestProcessor(outFactory)
        val note1 = "test-note-1"
        val note2 = "test-note-2"

        describe("WHEN multiple FOCUS+UNFOCUS pairs for different notes are processed") {
          nowProvider.setCurrentMillis(1000L)
          processor.enqueueEvent(createFocusEvent(note1, 1000L))
          processor.enqueueEvent(createUnfocusEvent(note1, 1500L))

          nowProvider.setCurrentMillis(2000L)
          processor.enqueueEvent(createFocusEvent(note2, 2000L))
          processor.enqueueEvent(createUnfocusEvent(note2, 2500L))

          processor.processOnce()

          it("THEN 2 pairs should be written in order") {
            writeChannel.writtenRequests shouldHaveSize 2
            writeChannel.writtenRequests[0].noteId shouldBe note1
            writeChannel.writtenRequests[0].visitPair.focusTimestampMillis shouldBe 1000L
            writeChannel.writtenRequests[0].visitPair.unfocusTimestampMillis shouldBe 1500L
            writeChannel.writtenRequests[1].noteId shouldBe note2
            writeChannel.writtenRequests[1].visitPair.focusTimestampMillis shouldBe 2000L
            writeChannel.writtenRequests[1].visitPair.unfocusTimestampMillis shouldBe 2500L
          }
        }
      }

      describe("GIVEN an empty processor") {
        val (processor, nowProvider, writeChannel) = createTestProcessor(outFactory)
        val noteId = "test-note-unfocus-without-focus"

        describe("WHEN an UNFOCUS event arrives without a corresponding FOCUS") {
          val unfocusTime = 1000L

          nowProvider.setCurrentMillis(unfocusTime)
          processor.enqueueEvent(createUnfocusEvent(noteId, unfocusTime))

          processor.processOnce()

          it("THEN no pairs should be written") {
            writeChannel.writtenRequests.shouldBeEmpty()
          }

          it("THEN buffer should be empty (orphan UNFOCUS removed)") {
            processor.isBufferEmpty() shouldBe true
          }
        }
      }
    }
  })
