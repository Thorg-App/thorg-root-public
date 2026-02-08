package com.thorg.core.visitHistory.unit.singleIterationProcessor

import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import io.kotest.matchers.shouldBe

/**
 * Edge case tests for SingleIterationProcessor.
 *
 * Tests boundary conditions and complex scenarios that may expose bugs.
 */
class SingleIterationProcessor_EdgeCases_Test :
  AsgardDescribeSpec({

    describe("HIGH PRIORITY Edge Cases") {

      describe("Multiple FOCUS events for same note") {
        describe("GIVEN processor with multiple FOCUS events for same note") {
          val (processor, nowProvider, writeChannel) = createTestProcessor(outFactory)

          // WHEN: Multiple FOCUS events for same note arrive, then UNFOCUS
          // Buffer: [A-FOCUS@100, A-FOCUS@200, A-UNFOCUS@300]
          processor.enqueueEvent(createFocusEvent("note-A", timestamp = 100))
          processor.enqueueEvent(createFocusEvent("note-A", timestamp = 200))
          processor.enqueueEvent(createUnfocusEvent("note-A", timestamp = 300))

          nowProvider.setCurrentMillis(400)
          processor.processOnce()

          it("SHOULD pair earliest FOCUS with UNFOCUS and discard intermediate FOCUS events") {
            // THEN: Should pair EARLIEST FOCUS@100 with UNFOCUS@300
            // Duration = 200ms (below default 250ms threshold) → should NOT write
            writeChannel.writtenRequests.size shouldBe 0

            // Buffer should be cleaned up (pair discarded)
            processor.isBufferEmpty() shouldBe true
          }
        }

        describe("GIVEN processor with 50ms threshold and multiple FOCUS events") {
          val config = FakeVisitationHistoryConfig(minVisitationMillis = 50)
          val (processor, nowProvider, writeChannel) = createTestProcessor(outFactory, config = config)

          // WHEN: Multiple FOCUS events for same note, then UNFOCUS (above threshold)
          processor.enqueueEvent(createFocusEvent("note-A", timestamp = 100))
          processor.enqueueEvent(createFocusEvent("note-A", timestamp = 200))
          processor.enqueueEvent(createUnfocusEvent("note-A", timestamp = 300))

          nowProvider.setCurrentMillis(400)
          processor.processOnce()

          it("SHOULD write earliest FOCUS when duration exceeds threshold") {
            // THEN: Duration = 200ms (above 50ms threshold) → should write
            writeChannel.writtenRequests.size shouldBe 1

            val pair = writeChannel.writtenRequests[0]

            pair.noteId shouldBe "note-A"
            pair.visitPair.focusTimestampMillis shouldBe 100
            pair.visitPair.unfocusTimestampMillis shouldBe 300

            // Intermediate FOCUS@200 should be discarded (removed from buffer during cleanup)
            processor.isBufferEmpty() shouldBe true
          }
        }

        describe("GIVEN processor with duplicate FOCUS at same timestamp") {
          val (processor, nowProvider, writeChannel) = createTestProcessor(outFactory)

          // WHEN: Multiple FOCUS at same timestamp, UNFOCUS shortly after (below threshold)
          processor.enqueueEvent(createFocusEvent("note-A", timestamp = 100))
          processor.enqueueEvent(createFocusEvent("note-A", timestamp = 100))
          processor.enqueueEvent(createUnfocusEvent("note-A", timestamp = 150))

          nowProvider.setCurrentMillis(200)
          processor.processOnce()

          it("SHOULD handle duplicate FOCUS with threshold not met") {
            // THEN: Duration = 50ms (below 250ms threshold) → should NOT write
            writeChannel.writtenRequests.size shouldBe 0

            // But buffer should be cleaned up (pair discarded)
            processor.isBufferEmpty() shouldBe true
          }
        }
      }

      describe("Auto-unfocus + delayed manual unfocus (orphaned unfocus)") {
        describe("GIVEN note switch with delayed manual unfocus") {
          val (processor, nowProvider, writeChannel) = createTestProcessor(outFactory)

          // WHEN: Note A focused, Note B focused (auto-unfocus A), then late manual unfocus A arrives
          // Scenario: A-FOCUS@100 → B-FOCUS@150 (auto-unfocus A@150) → A-UNFOCUS@200
          processor.enqueueEvent(createFocusEvent("note-A", timestamp = 100))
          processor.enqueueEvent(createFocusEvent("note-B", timestamp = 150)) // Auto-unfocus A@150

          nowProvider.setCurrentMillis(200)
          processor.processOnce()

          // First pass should write A-FOCUS@100 + A-UNFOCUS@150 (auto)
          // Duration = 50ms (below 250ms threshold) → discarded

          // Now delayed manual unfocus A arrives
          processor.enqueueEvent(createUnfocusEvent("note-A", timestamp = 200))

          nowProvider.setCurrentMillis(250)
          processor.processOnce()

          it("SHOULD handle delayed manual UNFOCUS after auto-unfocus gracefully") {
            // THEN: A-UNFOCUS@200 has no matching FOCUS (already processed)
            // Should be handled as "unfocus_without_focus" and removed
            writeChannel.writtenRequests.size shouldBe 0

            // Buffer should still have B-FOCUS@150 (not yet unfocused)
            processor.isBufferEmpty() shouldBe false
            processor.getCurrentOpenFocusWindowNoteId() shouldBe "note-B"
          }
        }

        describe("GIVEN session already written with orphaned UNFOCUS") {
          val config =
            FakeVisitationHistoryConfig(
              minVisitationMillis = 50,
              autoUnfocusTtlMillis = 5000,
            )
          val (processor, nowProvider, writeChannel) = createTestProcessor(outFactory, config = config)

          // WHEN: FOCUS + auto-UNFOCUS written, then late manual UNFOCUS arrives
          processor.enqueueEvent(createFocusEvent("note-A", timestamp = 100))
          processor.enqueueEvent(createFocusEvent("note-B", timestamp = 200)) // Auto-unfocus A@200

          nowProvider.setCurrentMillis(250)
          processor.processOnce()

          // First session A: 100ms duration (above 50ms) → written
          writeChannel.clear()

          // Late manual unfocus for A arrives
          processor.enqueueEvent(createUnfocusEvent("note-A", timestamp = 300))

          nowProvider.setCurrentMillis(350)
          processor.processOnce()

          it("SHOULD handle orphaned UNFOCUS where session was already written") {
            // THEN: Orphaned UNFOCUS handled gracefully (no crash, removed)
            writeChannel.writtenRequests.size shouldBe 0
          }
        }
      }

      describe("Session exactly at threshold boundary") {
        describe("GIVEN session duration EQUALS minVisitationMillis") {
          val config = FakeVisitationHistoryConfig(minVisitationMillis = 100)
          val (processor, nowProvider, writeChannel) = createTestProcessor(outFactory, config = config)

          // WHEN: FOCUS + UNFOCUS with duration EXACTLY 100ms
          processor.enqueueEvent(createFocusEvent("note-A", timestamp = 100))
          processor.enqueueEvent(createUnfocusEvent("note-A", timestamp = 200))

          nowProvider.setCurrentMillis(250)
          processor.processOnce()

          it("SHOULD write session when duration EQUALS threshold (boundary test)") {
            // THEN: Should write (uses >= check, not >)
            writeChannel.writtenRequests.size shouldBe 1

            val pair = writeChannel.writtenRequests[0]
            pair.visitPair.focusTimestampMillis shouldBe 100
            pair.visitPair.unfocusTimestampMillis shouldBe 200
          }
        }

        describe("GIVEN session duration is 1ms below threshold") {
          val config = FakeVisitationHistoryConfig(minVisitationMillis = 100)
          val (processor, nowProvider, writeChannel) = createTestProcessor(outFactory, config = config)

          // WHEN: FOCUS + UNFOCUS with duration 99ms (1ms below threshold)
          processor.enqueueEvent(createFocusEvent("note-A", timestamp = 100))
          processor.enqueueEvent(createUnfocusEvent("note-A", timestamp = 199))

          nowProvider.setCurrentMillis(250)
          processor.processOnce()

          it("SHOULD NOT write session when duration is 1ms below threshold") {
            // THEN: Should NOT write (below threshold)
            writeChannel.writtenRequests.size shouldBe 0

            // But buffer should be cleaned up
            processor.isBufferEmpty() shouldBe true
          }
        }
      }

      describe("Complex 3+ note interleaving (back-to-back focus switches)") {
        describe("GIVEN rapid back-to-back focus switches across 3 notes") {
          val config =
            FakeVisitationHistoryConfig(
              minVisitationMillis = 50,
              autoUnfocusTtlMillis = 5000,
            )
          val (processor, nowProvider, writeChannel) = createTestProcessor(outFactory, config = config)

          // WHEN: Rapid switching: A → B → C → A
          // Each auto-unfocus on switch
          processor.enqueueEvent(createFocusEvent("note-A", timestamp = 100))
          processor.enqueueEvent(createFocusEvent("note-B", timestamp = 200)) // Auto-unfocus A@200
          processor.enqueueEvent(createFocusEvent("note-C", timestamp = 300)) // Auto-unfocus B@300
          processor.enqueueEvent(createFocusEvent("note-A", timestamp = 400)) // Auto-unfocus C@400

          nowProvider.setCurrentMillis(500)
          processor.processOnce()

          it("SHOULD correctly handle rapid back-to-back focus switches across 3 notes") {
            // THEN: Should write 3 pairs (all above 50ms threshold)
            // A: 100-200 (100ms), B: 200-300 (100ms), C: 300-400 (100ms)
            writeChannel.writtenRequests.size shouldBe 3

            // Verify pairs
            writeChannel.writtenRequests[0].noteId shouldBe "note-A"
            writeChannel.writtenRequests[0].visitPair.focusTimestampMillis shouldBe 100
            writeChannel.writtenRequests[0].visitPair.unfocusTimestampMillis shouldBe 200

            writeChannel.writtenRequests[1].noteId shouldBe "note-B"
            writeChannel.writtenRequests[1].visitPair.focusTimestampMillis shouldBe 200
            writeChannel.writtenRequests[1].visitPair.unfocusTimestampMillis shouldBe 300

            writeChannel.writtenRequests[2].noteId shouldBe "note-C"
            writeChannel.writtenRequests[2].visitPair.focusTimestampMillis shouldBe 300
            writeChannel.writtenRequests[2].visitPair.unfocusTimestampMillis shouldBe 400

            // Buffer should have only latest FOCUS (note-A@400)
            processor.isBufferEmpty() shouldBe false
            processor.getCurrentOpenFocusWindowNoteId() shouldBe "note-A"
          }
        }

        describe("GIVEN 5-note rapid switching with varying durations") {
          val config =
            FakeVisitationHistoryConfig(
              minVisitationMillis = 100,
              autoUnfocusTtlMillis = 5000,
            )
          val (processor, nowProvider, writeChannel) = createTestProcessor(outFactory, config = config)

          // WHEN: 5 notes with varying durations (some below, some above threshold)
          processor.enqueueEvent(createFocusEvent("note-A", timestamp = 0)) // 50ms → discard
          processor.enqueueEvent(createFocusEvent("note-B", timestamp = 50)) // 150ms → write
          processor.enqueueEvent(createFocusEvent("note-C", timestamp = 200)) // 30ms → discard
          processor.enqueueEvent(createFocusEvent("note-D", timestamp = 230)) // 120ms → write
          processor.enqueueEvent(createFocusEvent("note-E", timestamp = 350)) // Still focused

          nowProvider.setCurrentMillis(500)
          processor.processOnce()

          it("SHOULD handle 5-note rapid switching with some sessions below threshold") {
            // THEN: Should write only B and D (above threshold)
            writeChannel.writtenRequests.size shouldBe 2

            writeChannel.writtenRequests[0].noteId shouldBe "note-B"
            writeChannel.writtenRequests[1].noteId shouldBe "note-D"

            // Buffer should have only note-E
            processor.getCurrentOpenFocusWindowNoteId() shouldBe "note-E"
          }
        }
      }
    }

    describe("MEDIUM PRIORITY Edge Cases") {

      describe("Buffer state queries") {
        describe("GIVEN empty buffer") {
          val (processor, _, _) = createTestProcessor(outFactory)

          it("SHOULD return null from getCurrentBufferSessionNoteId when buffer is empty") {
            // WHEN: Query current session on empty buffer
            val currentNote = processor.getCurrentOpenFocusWindowNoteId()

            // THEN: Should return null
            currentNote shouldBe null
          }
        }

        describe("GIVEN buffer with only UNFOCUS events") {
          val (processor, _, _) = createTestProcessor(outFactory)

          // WHEN: Only UNFOCUS events in buffer
          processor.enqueueEvent(createUnfocusEvent("note-A", timestamp = 100))
          processor.enqueueEvent(createUnfocusEvent("note-B", timestamp = 200))

          it("SHOULD return null from getCurrentBufferSessionNoteId when buffer has only UNFOCUS events") {
            val currentNote = processor.getCurrentOpenFocusWindowNoteId()

            // THEN: Should return null (no FOCUS events)
            currentNote shouldBe null
          }
        }

        describe("GIVEN partial processing") {
          val config = FakeVisitationHistoryConfig(minVisitationMillis = 50)
          val (processor, nowProvider, _) = createTestProcessor(outFactory, config = config)

          // WHEN: One complete pair, one incomplete
          processor.enqueueEvent(createFocusEvent("note-A", timestamp = 100))
          processor.enqueueEvent(createUnfocusEvent("note-A", timestamp = 200))
          processor.enqueueEvent(createFocusEvent("note-B", timestamp = 300))

          // Process A pair
          nowProvider.setCurrentMillis(400)
          processor.processOnce()

          it("SHOULD correctly report buffer empty state after partial processing") {
            // THEN: Buffer should NOT be empty (note-B still focused)
            processor.isBufferEmpty() shouldBe false
          }

          // After unfocusing B
          processor.enqueueEvent(createUnfocusEvent("note-B", timestamp = 450))
          nowProvider.setCurrentMillis(500)
          processor.processOnce()

          it("SHOULD report buffer as empty after all events processed") {
            // Now buffer should be empty
            processor.isBufferEmpty() shouldBe true
          }
        }
      }

      describe("Very long sessions (hours)") {
        describe("GIVEN multi-hour session") {
          val (processor, nowProvider, writeChannel) = createTestProcessor(outFactory)

          // WHEN: 6-hour session (21,600,000 ms)
          val focusTime = 1000000L
          val unfocusTime = focusTime + (6 * 60 * 60 * 1000) // +6 hours

          processor.enqueueEvent(createFocusEvent("note-A", timestamp = focusTime))
          processor.enqueueEvent(createUnfocusEvent("note-A", timestamp = unfocusTime))

          nowProvider.setCurrentMillis(unfocusTime + 1000)
          processor.processOnce()

          it("SHOULD handle multi-hour session without overflow") {
            // THEN: Should write successfully (no overflow)
            writeChannel.writtenRequests.size shouldBe 1

            val sessionDuration = writeChannel.writtenRequests[0].visitPair.durationOfVisitMillis
            sessionDuration shouldBe (6 * 60 * 60 * 1000) // 6 hours in ms
          }
        }

        describe("GIVEN very large timestamp values (year 2050)") {
          val (processor, nowProvider, writeChannel) = createTestProcessor(outFactory)

          // WHEN: Timestamps in year 2050 range (large values)
          val year2050Millis = 2524608000000L // Jan 1, 2050

          processor.enqueueEvent(createFocusEvent("note-A", timestamp = year2050Millis))
          processor.enqueueEvent(createUnfocusEvent("note-A", timestamp = year2050Millis + 1000))

          nowProvider.setCurrentMillis(year2050Millis + 2000)
          processor.processOnce()

          it("SHOULD handle very large timestamp values") {
            // THEN: Should process successfully
            writeChannel.writtenRequests.size shouldBe 1
          }
        }
      }

      describe("Empty buffer processing") {
        describe("GIVEN empty buffer") {
          val (processor, nowProvider, writeChannel) = createTestProcessor(outFactory)

          // WHEN: Process with empty buffer
          nowProvider.setCurrentMillis(1000)
          processor.processOnce()

          it("SHOULD handle processOnce on empty buffer as no-op") {
            // THEN: Should be no-op (no writes, no errors)
            writeChannel.writtenRequests.size shouldBe 0
            processor.isBufferEmpty() shouldBe true
          }
        }

        describe("GIVEN empty buffer with multiple processOnce calls") {
          val (processor, nowProvider, writeChannel) = createTestProcessor(outFactory)

          // WHEN: Multiple process calls on empty buffer
          repeat(10) { i ->
            nowProvider.setCurrentMillis(1000L * (i + 1))
            processor.processOnce()
          }

          it("SHOULD handle multiple processOnce calls on empty buffer") {
            // THEN: All should be no-ops
            writeChannel.writtenRequests.size shouldBe 0
            processor.isBufferEmpty() shouldBe true
          }
        }
      }
    }
  })
