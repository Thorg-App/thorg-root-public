package com.thorg.core.visitHistory.unit.singleIterationProcessor

import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import io.kotest.matchers.shouldBe

/**
 * Test for rejecting UNFOCUS events when buffer is empty (no prior FOCUS).
 *
 * Covers the scenario in SingleIterationProcessor.enqueueEvent():
 * - When an UNFOCUS event arrives and buffer is empty
 * - The event should be rejected and logged
 * - The event should NOT be added to buffer
 *
 * Code under test (lines 78-89):
 * ```
 * if (buffer.isEmpty()) {
 *   // The event action is UNFOCUS
 *   // The buffer is empty
 *   //
 *   // Reject UNFOCUS when there is no prior FOCUS
 *   out.info(
 *     "rejecting_unfocus_without_prior_focus",
 *     event.toVal("rejected_unfocus_event")
 *   )
 *
 *   return // Drop the event after we logged it.
 * }
 * ```
 */
class SingleIterationProcessor_RejectUnfocusWithoutPriorFocus_Test :
  AsgardDescribeSpec({

    describe("Reject UNFOCUS when buffer is empty (no prior FOCUS)") {

      describe("GIVEN empty buffer") {
        val (processor, nowProvider, writeChannel) = createTestProcessor(outFactory)

        it("SHOULD be empty initially") {
          processor.isBufferEmpty() shouldBe true
        }

        // WHEN: UNFOCUS event arrives with no prior FOCUS
        processor.enqueueEvent(createUnfocusEvent("note-A", timestamp = 100))

        it("SHOULD reject UNFOCUS and keep buffer empty") {
          // THEN: Buffer should still be empty (event rejected)
          processor.isBufferEmpty() shouldBe true
        }

        // Process to ensure no events written
        nowProvider.setCurrentMillis(200)
        processor.processOnce()

        it("SHOULD NOT write any pairs (UNFOCUS was rejected)") {
          writeChannel.writtenRequests.size shouldBe 0
        }
      }

      describe("GIVEN buffer with complete FOCUS+UNFOCUS pair that gets processed") {
        val config = FakeVisitationHistoryConfig(minVisitationMillis = 50)
        val (processor, nowProvider, writeChannel) = createTestProcessor(outFactory, config = config)

        // WHEN: FOCUS + UNFOCUS pair is enqueued and processed
        processor.enqueueEvent(createFocusEvent("note-A", timestamp = 100))
        processor.enqueueEvent(createUnfocusEvent("note-A", timestamp = 200))

        nowProvider.setCurrentMillis(300)
        processor.processOnce()

        it("SHOULD write the pair and empty the buffer") {
          writeChannel.writtenRequests.size shouldBe 1 // One pair written
          processor.isBufferEmpty() shouldBe true
        }

        // Now buffer is empty, try to enqueue another UNFOCUS
        writeChannel.clear()
        processor.enqueueEvent(createUnfocusEvent("note-B", timestamp = 400))

        it("SHOULD reject new UNFOCUS when buffer is empty") {
          // Buffer should remain empty (UNFOCUS rejected)
          processor.isBufferEmpty() shouldBe true
        }

        nowProvider.setCurrentMillis(500)
        processor.processOnce()

        it("SHOULD NOT write the rejected UNFOCUS") {
          writeChannel.writtenRequests.size shouldBe 0
        }
      }

      describe("GIVEN multiple UNFOCUS events arrive when buffer is empty") {
        val (processor, nowProvider, writeChannel) = createTestProcessor(outFactory)

        // WHEN: Multiple UNFOCUS events arrive with no FOCUS
        processor.enqueueEvent(createUnfocusEvent("note-A", timestamp = 100))
        processor.enqueueEvent(createUnfocusEvent("note-B", timestamp = 200))
        processor.enqueueEvent(createUnfocusEvent("note-C", timestamp = 300))

        it("SHOULD reject all UNFOCUS events and keep buffer empty") {
          processor.isBufferEmpty() shouldBe true
        }

        nowProvider.setCurrentMillis(400)
        processor.processOnce()

        it("SHOULD NOT write any of the rejected UNFOCUS events") {
          writeChannel.writtenRequests.size shouldBe 0
        }
      }

      describe("GIVEN UNFOCUS arrives, then FOCUS arrives (valid sequence after rejection)") {
        val config = FakeVisitationHistoryConfig(minVisitationMillis = 50)
        val (processor, nowProvider, writeChannel) = createTestProcessor(outFactory, config = config)

        // WHEN: UNFOCUS arrives first (rejected), then valid FOCUS+UNFOCUS
        processor.enqueueEvent(createUnfocusEvent("note-A", timestamp = 100)) // Rejected

        it("SHOULD reject first UNFOCUS") {
          processor.isBufferEmpty() shouldBe true
        }

        // Now valid sequence
        processor.enqueueEvent(createFocusEvent("note-B", timestamp = 200))
        processor.enqueueEvent(createUnfocusEvent("note-B", timestamp = 300))

        nowProvider.setCurrentMillis(400)
        processor.processOnce()

        it("SHOULD write only the valid FOCUS+UNFOCUS pair (not the rejected UNFOCUS)") {
          writeChannel.writtenRequests.size shouldBe 1
          writeChannel.writtenRequests[0].noteId shouldBe "note-B"
        }
      }

      describe("GIVEN UNFOCUS for same note as rejected UNFOCUS") {
        val config = FakeVisitationHistoryConfig(minVisitationMillis = 50)
        val (processor, nowProvider, writeChannel) = createTestProcessor(outFactory, config = config)

        // WHEN: UNFOCUS for note-A rejected, then valid FOCUS+UNFOCUS for note-A
        processor.enqueueEvent(createUnfocusEvent("note-A", timestamp = 100)) // Rejected

        processor.enqueueEvent(createFocusEvent("note-A", timestamp = 200))
        processor.enqueueEvent(createUnfocusEvent("note-A", timestamp = 300))

        nowProvider.setCurrentMillis(400)
        processor.processOnce()

        it("SHOULD only write the valid pair (rejected UNFOCUS should not affect later events)") {
          writeChannel.writtenRequests.size shouldBe 1

          // Should have exactly one pair for note-A
          val noteARequests = writeChannel.getRequestsForNote("note-A")

          noteARequests.size shouldBe 1
          noteARequests[0].visitPair.focusTimestampMillis shouldBe 200
          noteARequests[0].visitPair.unfocusTimestampMillis shouldBe 300
        }
      }
    }
  })
