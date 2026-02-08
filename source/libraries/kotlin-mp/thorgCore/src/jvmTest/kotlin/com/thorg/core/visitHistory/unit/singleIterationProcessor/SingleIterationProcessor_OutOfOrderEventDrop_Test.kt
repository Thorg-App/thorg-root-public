package com.thorg.core.visitHistory.unit.singleIterationProcessor

import com.asgard.testTools.describe_spec.AfterTestLogLevelVerifyConfig
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.describe_spec.AsgardDescribeSpecConfig
import io.kotest.matchers.shouldBe

/**
 * ANTI-BUG DETECTION TEST
 *
 * Tests for bug in out-of-order event detection logic.
 *
 * BUG: `lastProcessedTimestamp` is only updated when events are WRITTEN
 * (in performPass2WritePairs line 312-313), NOT when they are RECEIVED.
 *
 * This means out-of-order events that arrive BEFORE processing are NOT rejected,
 * because lastProcessedTimestamp still reflects the last WRITTEN timestamp, not
 * the last RECEIVED timestamp.
 *
 * Expected behavior: Events should be rejected if their timestamp is less than
 * the timestamp of any previously received event.
 *
 * Current behavior: Events are only rejected if their timestamp is less than
 * the last WRITTEN event timestamp.
 *
 * Code under test:
 * - enqueueEvent() lines 105-109 (check against lastProcessedTimestamp)
 * - performPass2WritePairs() lines 312-313 (updates lastProcessedTimestamp)
 */
class SingleIterationProcessor_OutOfOrderEventDrop_Test :
  AsgardDescribeSpec(
    {

      describe("ANTI-BUG: Out-of-order event detection") {

        describe("GIVEN events enqueued but not yet processed") {
          val config = FakeVisitationHistoryConfig(minVisitationMillis = 50)
          val (processor, nowProvider, writeChannel) = createTestProcessor(outFactory, config = config)

          // WHEN: Enqueue FOCUS@100 and UNFOCUS@200 (establish timeline)
          processor.enqueueEvent(createFocusEvent("note-A", timestamp = 100))
          processor.enqueueEvent(createUnfocusEvent("note-A", timestamp = 200))

          // Buffer: [FOCUS@100, UNFOCUS@200]
          // lastProcessedTimestamp = 0 (nothing written yet)

          it("SHOULD have both events in buffer (not yet processed)") {
            processor.isBufferEmpty() shouldBe false
          }

          // Now enqueue FOCUS@150 (out-of-order - arrives after UNFOCUS@200 in timeline)
          processor.enqueueEvent(createFocusEvent("note-B", timestamp = 150))

          it("ANTI-BUG: SHOULD reject FOCUS@150 as out-of-order (but doesn't)") {
            // THIS TEST WILL FAIL - exposing the bug
            //
            // Expected: FOCUS@150 rejected because it's out-of-order
            //           (timeline shows UNFOCUS@200 already received)
            //
            // Current: FOCUS@150 accepted because lastProcessedTimestamp=0
            //          (check happens in enqueueEvent, but timestamp only updated
            //           when events are written in performPass2WritePairs)
            //
            // Buffer should have: [FOCUS@100, UNFOCUS@200] (FOCUS@150 rejected)
            // But actually has: [FOCUS@100, FOCUS@150, UNFOCUS@200] (FOCUS@150 accepted)

            // To verify the bug, let's process and check what was written
            nowProvider.setCurrentMillis(300)
            processor.processOnce()

            // If bug is fixed: Should only write note-A pair (FOCUS@100 + UNFOCUS@200)
            // If bug exists: Will write both note-A and note-B pairs
            val noteBRequests = writeChannel.getRequestsForNote("note-B")

            // THIS ASSERTION WILL FAIL (exposing the bug)
            // Expected: 0 pairs for note-B (FOCUS@150 should have been rejected)
            // Actual: 1 pair for note-B (FOCUS@150 was incorrectly accepted)
            noteBRequests.size shouldBe 0
          }
        }

        describe("GIVEN out-of-order event arrives after processing earlier events") {
          val config = FakeVisitationHistoryConfig(minVisitationMillis = 50)
          val (processor, nowProvider, writeChannel) = createTestProcessor(outFactory, config = config)

          // WHEN: Enqueue and process FOCUS@100 + UNFOCUS@200
          processor.enqueueEvent(createFocusEvent("note-A", timestamp = 100))
          processor.enqueueEvent(createUnfocusEvent("note-A", timestamp = 200))

          nowProvider.setCurrentMillis(300)
          processor.processOnce()

          // Now lastProcessedTimestamp = 200

          it("SHOULD have processed events and updated lastProcessedTimestamp") {
            writeChannel.writtenRequests.size shouldBe 1 // One pair written
            processor.isBufferEmpty() shouldBe true
          }

          writeChannel.clear()

          // Now enqueue FOCUS@150 (out-of-order - timestamp < lastProcessedTimestamp)
          processor.enqueueEvent(createFocusEvent("note-B", timestamp = 150))

          it("SHOULD correctly reject FOCUS@150 (timestamp < lastProcessedTimestamp=200)") {
            // This case works correctly because lastProcessedTimestamp=200
            processor.isBufferEmpty() shouldBe true

            nowProvider.setCurrentMillis(400)
            processor.processOnce()

            writeChannel.writtenRequests.size shouldBe 0
          }
        }

        describe("GIVEN multiple out-of-order events before processing") {
          val config = FakeVisitationHistoryConfig(minVisitationMillis = 50)
          val (processor, nowProvider, writeChannel) = createTestProcessor(outFactory, config = config)

          // WHEN: Enqueue events establishing timeline: 100, 200, 300
          processor.enqueueEvent(createFocusEvent("note-A", timestamp = 100))
          processor.enqueueEvent(createUnfocusEvent("note-A", timestamp = 200))
          processor.enqueueEvent(createFocusEvent("note-B", timestamp = 300))

          // Then enqueue out-of-order events: 150, 250 (both out-of-order)
          processor.enqueueEvent(createFocusEvent("note-C", timestamp = 150))
          processor.enqueueEvent(createFocusEvent("note-D", timestamp = 250))

          it("ANTI-BUG: SHOULD reject both out-of-order events (but doesn't)") {
            nowProvider.setCurrentMillis(400)
            processor.processOnce()

            // If bug fixed: Only note-A written (100-200), note-B still in buffer
            // If bug exists: note-A and note-C also written
            val noteCRequests = writeChannel.getRequestsForNote("note-C")
            val noteDRequests = writeChannel.getRequestsForNote("note-D")

            // THIS WILL FAIL (exposing bug)
            noteCRequests.size shouldBe 0
            noteDRequests.size shouldBe 0
          }
        }

        describe("GIVEN out-of-order UNFOCUS event arrives before processing") {
          val config = FakeVisitationHistoryConfig(minVisitationMillis = 50)
          val (processor, nowProvider, writeChannel) = createTestProcessor(outFactory, config = config)

          // WHEN: Enqueue FOCUS@100, FOCUS@200, then UNFOCUS@150 (out-of-order UNFOCUS)
          processor.enqueueEvent(createFocusEvent("note-A", timestamp = 100))
          processor.enqueueEvent(createFocusEvent("note-B", timestamp = 200)) // Auto-unfocus A@200
          processor.enqueueEvent(createUnfocusEvent("note-A", timestamp = 150)) // Out-of-order!

          it("ANTI-BUG: SHOULD reject out-of-order UNFOCUS@150 (but doesn't)") {
            nowProvider.setCurrentMillis(300)
            processor.processOnce()

            // If bug fixed: UNFOCUS@150 rejected, only auto-unfocus@200 written
            // If bug exists: Both UNFOCUS@150 and auto-unfocus@200 exist
            val noteARequests = writeChannel.getRequestsForNote("note-A")

            // Should only have 1 pair (the auto-unfocus@200)
            // THIS WILL FAIL if bug exists
            noteARequests.size shouldBe 1
            noteARequests[0].visitPair.unfocusTimestampMillis shouldBe 200
          }
        }

        describe("GIVEN rapid event stream with interleaved out-of-order events") {
          val config = FakeVisitationHistoryConfig(minVisitationMillis = 50)
          val (processor, nowProvider, writeChannel) = createTestProcessor(outFactory, config = config)

          // WHEN: Enqueue events in this order:
          // FOCUS@100, FOCUS@300, FOCUS@200 (out-of-order), FOCUS@400
          processor.enqueueEvent(createFocusEvent("note-A", timestamp = 100))
          processor.enqueueEvent(createFocusEvent("note-B", timestamp = 300)) // Auto-unfocus A@300
          processor.enqueueEvent(createFocusEvent("note-C", timestamp = 200)) // Out-of-order!
          processor.enqueueEvent(createFocusEvent("note-D", timestamp = 400)) // Auto-unfocus B@400

          it("ANTI-BUG: SHOULD reject FOCUS@200 as out-of-order (but doesn't)") {
            nowProvider.setCurrentMillis(500)
            processor.processOnce()

            // If bug fixed: No events for note-C (rejected)
            // If bug exists: Events for note-C exist
            val noteCRequests = writeChannel.getRequestsForNote("note-C")

            // THIS WILL FAIL (exposing bug)
            noteCRequests.size shouldBe 0
          }
        }
      }
    },
    config =
      AsgardDescribeSpecConfig(
        afterTestLogLevelVerifyConfig = AfterTestLogLevelVerifyConfig.ERROR_AND_ABOVE,
      ),
  )
