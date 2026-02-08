package com.thorg.core.visitHistory.unit.singleIterationProcessor

import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import io.kotest.matchers.shouldBe

/**
 * BUG DETECTION TEST
 *
 * Tests for bug in currently focused note detection logic.
 *
 * BUG: `buffer.lastOrNull { it.action == VisitAction.FOCUS }` returns the last FOCUS
 * event even if it has been UNFOCUSED. Should only return FOCUS if it's the currently
 * active session (no UNFOCUS after it).
 *
 * Affects:
 * 1. enqueueEvent() - auto-unfocus on note switch (may inject duplicate UNFOCUS)
 * 2. getCurrentBufferSessionNoteId() - returns wrong note
 * 3. performPass1AutoUnfocusDetection() - may inject wrong TTL unfocus
 */
class SingleIterationProcessor_BugFix_FocusedNoteDetection_Test :
  AsgardDescribeSpec({

    describe("AGAINST BUG: Currently focused note detection") {

      describe("GIVEN buffer with FOCUS+UNFOCUS pair") {
        val (processor, nowProvider, writeChannel) =
          createTestProcessor(
            outFactory,
            config =
              FakeVisitationHistoryConfig(
                minVisitationMillis = 1L,
              ),
          )

        // WHEN: A is focused then unfocused, then B is focused
        processor.enqueueEvent(createFocusEvent("note-A", timestamp = 100))
        processor.enqueueEvent(createUnfocusEvent("note-A", timestamp = 150))

        it("SHOULD return null for getCurrentBufferSessionNoteId (A is unfocused)") {
          // BUG: This will FAIL with current implementation
          // Current: Returns "note-A" (wrong!)
          // Expected: Returns null (A is already unfocused)
          val focusedNote = processor.getCurrentOpenFocusWindowNoteId()

          focusedNote shouldBe null
        }

        // Now focus B
        processor.enqueueEvent(createFocusEvent("note-B", timestamp = 200))

        it("SHOULD NOT inject duplicate UNFOCUS for A (A already unfocused)") {
          // BUG: Current implementation injects A-UNFOCUS@200 (duplicate!)
          // Buffer would have: [A-FOCUS@100, A-UNFOCUS@150, A-UNFOCUS@200 (dupe), B-FOCUS@200]

          // Process to write events
          nowProvider.setCurrentMillis(300)
          processor.processOnce()

          // Count unfocus pairs for A
          val aPairs = writeChannel.getRequestsForNote("note-A")

          // Should only have ONE pair for A (not duplicate unfocus)
          aPairs.size shouldBe 1
          aPairs[0].visitPair.unfocusTimestampMillis shouldBe 150
        }
      }

      describe("GIVEN multiple FOCUS+UNFOCUS pairs in buffer") {
        val config = FakeVisitationHistoryConfig(minVisitationMillis = 50)
        val (processor, nowProvider, writeChannel) = createTestProcessor(outFactory, config = config)

        // WHEN: A focused+unfocused, B focused+unfocused, C focused (still active)
        processor.enqueueEvent(createFocusEvent("note-A", timestamp = 100))
        processor.enqueueEvent(createUnfocusEvent("note-A", timestamp = 200))
        processor.enqueueEvent(createFocusEvent("note-B", timestamp = 300))
        processor.enqueueEvent(createUnfocusEvent("note-B", timestamp = 400))
        processor.enqueueEvent(createFocusEvent("note-C", timestamp = 500))

        it("SHOULD return note-C as currently focused (only one without UNFOCUS after)") {
          val focusedNote = processor.getCurrentOpenFocusWindowNoteId()

          focusedNote shouldBe "note-C"
        }
      }

      describe("GIVEN FOCUS followed by UNFOCUS, then new FOCUS for different note") {
        val config =
          FakeVisitationHistoryConfig(
            minVisitationMillis = 50,
            autoUnfocusTtlMillis = 5000,
          )
        val (processor, nowProvider, writeChannel) = createTestProcessor(outFactory, config = config)

        // WHEN: A focused+unfocused, then B focused (new session)
        processor.enqueueEvent(createFocusEvent("note-A", timestamp = 100))
        processor.enqueueEvent(createUnfocusEvent("note-A", timestamp = 200))
        processor.enqueueEvent(createFocusEvent("note-B", timestamp = 300))

        nowProvider.setCurrentMillis(400)
        processor.processOnce()

        it("SHOULD correctly identify B as focused (not inject duplicate unfocus for A)") {
          // Verify A session was written (single pair)
          val aPairs = writeChannel.getRequestsForNote("note-A")
          aPairs.size shouldBe 1 // Only ONE pair

          // Verify B is still in buffer (focused)
          processor.getCurrentOpenFocusWindowNoteId() shouldBe "note-B"
        }
      }

      describe("GIVEN TTL auto-unfocus scenario with already unfocused note") {
        val config =
          FakeVisitationHistoryConfig(
            minVisitationMillis = 50,
            autoUnfocusTtlMillis = 100, // Short TTL
          )
        val (processor, nowProvider, writeChannel) = createTestProcessor(outFactory, config = config)

        // WHEN: A focused+unfocused, buffer not yet processed, time passes beyond TTL
        processor.enqueueEvent(createFocusEvent("note-A", timestamp = 100))
        processor.enqueueEvent(createUnfocusEvent("note-A", timestamp = 150))

        // Advance time beyond TTL (but A is already unfocused!)
        nowProvider.setCurrentMillis(300) // 200ms after FOCUS, 150ms after UNFOCUS
        processor.processOnce()

        it("SHOULD NOT inject TTL auto-unfocus for A (A already manually unfocused)") {
          // BUG: Current code might inject auto-unfocus at 200 (100 + TTL)
          // even though manual unfocus at 150 already exists

          val aPairs = writeChannel.getRequestsForNote("note-A")

          // Should only have ONE pair for A (manual unfocus at 150, not TTL at 200)
          aPairs.size shouldBe 1
          aPairs[0].visitPair.unfocusTimestampMillis shouldBe 150
        }
      }

      describe("GIVEN empty buffer after all events processed") {
        val config = FakeVisitationHistoryConfig(minVisitationMillis = 50)
        val (processor, nowProvider, writeChannel) = createTestProcessor(outFactory, config = config)

        // WHEN: A focused+unfocused, then processed (buffer empty)
        processor.enqueueEvent(createFocusEvent("note-A", timestamp = 100))
        processor.enqueueEvent(createUnfocusEvent("note-A", timestamp = 200))

        nowProvider.setCurrentMillis(300)
        processor.processOnce()

        it("SHOULD return null when buffer is empty (all events processed)") {
          processor.isBufferEmpty() shouldBe true
          processor.getCurrentOpenFocusWindowNoteId() shouldBe null
        }
      }
    }
  })
