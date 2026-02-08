package com.thorg.core.visitHistory.unit.singleIterationProcessor

import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe

/**
 * Unit tests for minimum visit threshold enforcement in [SingleIterationProcessor].
 *
 * Tests:
 * 1. Sessions below threshold should not be written
 * 2. Sessions at/above threshold should be written
 * 3. Note-switch auto-unfocus respects threshold
 * 4. Rapid tab surfing scenario
 */
class SingleIterationProcessor_MinVisitThreshold_Test :
  AsgardDescribeSpec({

    describe("SingleIterationProcessor - Minimum visit threshold") {

      describe("Basic threshold enforcement") {

        describe("GIVEN a processor with 250ms threshold") {
          val config = FakeVisitationHistoryConfig(minVisitationMillis = 250L)
          val (processor, nowProvider, writeChannel) = createTestProcessor(outFactory, config = config)
          val noteId = "test-note-below-threshold"

          describe("WHEN a session is below threshold (100ms)") {
            val focusTime = 10000L
            val unfocusTime = focusTime + 100L

            nowProvider.setCurrentMillis(focusTime)
            processor.enqueueEvent(createFocusEvent(noteId, focusTime))

            nowProvider.setCurrentMillis(unfocusTime)
            processor.enqueueEvent(createUnfocusEvent(noteId, unfocusTime))

            processor.processOnce()

            it("THEN no pairs should be written") {
              writeChannel.writtenRequests.shouldBeEmpty()
            }

            it("THEN buffer should be empty (events discarded)") {
              processor.isBufferEmpty() shouldBe true
            }
          }
        }

        describe("GIVEN a processor with 250ms threshold") {
          val config = FakeVisitationHistoryConfig(minVisitationMillis = 250L)
          val (processor, nowProvider, writeChannel) = createTestProcessor(outFactory, config = config)
          val noteId = "test-note-at-threshold"

          describe("WHEN a session is exactly at threshold (250ms)") {
            val focusTime = 10000L
            val unfocusTime = focusTime + 250L

            nowProvider.setCurrentMillis(focusTime)
            processor.enqueueEvent(createFocusEvent(noteId, focusTime))

            nowProvider.setCurrentMillis(unfocusTime)
            processor.enqueueEvent(createUnfocusEvent(noteId, unfocusTime))

            processor.processOnce()

            it("THEN one pair should be written") {
              writeChannel.writtenRequests shouldHaveSize 1
              writeChannel.writtenRequests[0].visitPair.focusTimestampMillis shouldBe focusTime
              writeChannel.writtenRequests[0].visitPair.durationOfVisitMillis shouldBe 250L
            }
          }
        }

        describe("GIVEN a processor with 250ms threshold") {
          val config = FakeVisitationHistoryConfig(minVisitationMillis = 250L)
          val (processor, nowProvider, writeChannel) = createTestProcessor(outFactory, config = config)
          val noteId = "test-note-above-threshold"

          describe("WHEN a session is above threshold (500ms)") {
            val focusTime = 10000L
            val unfocusTime = focusTime + 500L

            nowProvider.setCurrentMillis(focusTime)
            processor.enqueueEvent(createFocusEvent(noteId, focusTime))

            nowProvider.setCurrentMillis(unfocusTime)
            processor.enqueueEvent(createUnfocusEvent(noteId, unfocusTime))

            processor.processOnce()

            it("THEN one pair should be written") {
              writeChannel.writtenRequests shouldHaveSize 1
              writeChannel.writtenRequests[0].visitPair.focusTimestampMillis shouldBe focusTime
              writeChannel.writtenRequests[0].visitPair.durationOfVisitMillis shouldBe 500L
            }
          }
        }
      }

      describe("Threshold with note-switch auto-unfocus") {

        describe("GIVEN a processor with 250ms threshold") {
          val config = FakeVisitationHistoryConfig(minVisitationMillis = 250L)
          val (processor, nowProvider, writeChannel) = createTestProcessor(outFactory, config = config)
          val note1 = "note-1-short"
          val note2 = "note-2-long"

          describe("WHEN note1 is focused for 100ms then note2 is focused for 300ms") {
            nowProvider.setCurrentMillis(10000L)
            processor.enqueueEvent(createFocusEvent(note1, 10000L))

            // Switch to note2 after 100ms (auto-unfocus note1)
            nowProvider.setCurrentMillis(10100L)
            processor.enqueueEvent(createFocusEvent(note2, 10100L))

            // Unfocus note2 after 300ms
            nowProvider.setCurrentMillis(10400L)
            processor.enqueueEvent(createUnfocusEvent(note2, 10400L))

            processor.processOnce()

            it("THEN note1 should not be written (below threshold)") {
              val note1Requests = writeChannel.getRequestsForNote(note1)
              note1Requests.shouldBeEmpty()
            }

            it("THEN note2 should be written (above threshold)") {
              val note2Requests = writeChannel.getRequestsForNote(note2)
              note2Requests shouldHaveSize 1
              note2Requests[0].visitPair.focusTimestampMillis shouldBe 10100L
              note2Requests[0].visitPair.durationOfVisitMillis shouldBe 300L
            }
          }
        }
      }

      describe("Override threshold per event") {

        describe("GIVEN a processor with 250ms default threshold") {
          val config = FakeVisitationHistoryConfig(minVisitationMillis = 250L)
          val (processor, nowProvider, writeChannel) = createTestProcessor(outFactory, config = config)
          val noteId = "note-with-override"

          describe("WHEN a FOCUS event has 0ms threshold override (new note)") {
            val focusTime = 10000L
            val unfocusTime = focusTime + 1L // Only 1ms session

            nowProvider.setCurrentMillis(focusTime)
            processor.enqueueEvent(createFocusEvent(noteId, focusTime, minThresholdOverride = 0L))

            nowProvider.setCurrentMillis(unfocusTime)
            processor.enqueueEvent(createUnfocusEvent(noteId, unfocusTime, minThresholdOverride = 0L))

            processor.processOnce()

            it("THEN pair should be written (override threshold used)") {
              writeChannel.writtenRequests shouldHaveSize 1
              writeChannel.writtenRequests[0].visitPair.focusTimestampMillis shouldBe focusTime
              writeChannel.writtenRequests[0].visitPair.durationOfVisitMillis shouldBe 1L
            }
          }
        }

        describe("GIVEN a processor with 250ms default threshold") {
          val config = FakeVisitationHistoryConfig(minVisitationMillis = 250L)
          val (processor, nowProvider, writeChannel) = createTestProcessor(outFactory, config = config)
          val noteId = "note-with-higher-override"

          describe("WHEN a FOCUS event has 500ms threshold override") {
            val focusTime = 10000L
            val unfocusTime = focusTime + 300L // 300ms session

            nowProvider.setCurrentMillis(focusTime)
            processor.enqueueEvent(createFocusEvent(noteId, focusTime, minThresholdOverride = 500L))

            nowProvider.setCurrentMillis(unfocusTime)
            processor.enqueueEvent(createUnfocusEvent(noteId, unfocusTime, minThresholdOverride = 500L))

            processor.processOnce()

            it("THEN no pairs should be written (300ms < 500ms override)") {
              writeChannel.writtenRequests.shouldBeEmpty()
            }
          }
        }
      }

      describe("Rapid tab surfing scenario") {

        describe("GIVEN a processor with 250ms threshold") {
          val config = FakeVisitationHistoryConfig(minVisitationMillis = 250L)
          val (processor, nowProvider, writeChannel) = createTestProcessor(outFactory, config = config)

          val note1 = "rapid-1"
          val note2 = "rapid-2"
          val note3 = "rapid-3"
          val note4 = "rapid-4"
          val note5 = "rapid-5"
          val note6 = "rapid-6"

          describe("WHEN user rapidly switches between 6 notes with varying durations") {
            var currentTime = 10000L

            // Note1: 50ms (too short)
            nowProvider.setCurrentMillis(currentTime)
            processor.enqueueEvent(createFocusEvent(note1, currentTime))
            currentTime += 50L

            // Note2: 50ms (too short)
            nowProvider.setCurrentMillis(currentTime)
            processor.enqueueEvent(createFocusEvent(note2, currentTime))
            currentTime += 50L

            // Note3: 300ms (above threshold)
            nowProvider.setCurrentMillis(currentTime)
            processor.enqueueEvent(createFocusEvent(note3, currentTime))
            currentTime += 300L

            // Note4: 100ms (too short)
            nowProvider.setCurrentMillis(currentTime)
            processor.enqueueEvent(createFocusEvent(note4, currentTime))
            currentTime += 100L

            // Note5: 250ms (at threshold)
            nowProvider.setCurrentMillis(currentTime)
            processor.enqueueEvent(createFocusEvent(note5, currentTime))
            currentTime += 250L

            // Note6: 400ms (above threshold)
            nowProvider.setCurrentMillis(currentTime)
            processor.enqueueEvent(createFocusEvent(note6, currentTime))
            currentTime += 400L

            // Final unfocus
            nowProvider.setCurrentMillis(currentTime)
            processor.enqueueEvent(createUnfocusEvent(note6, currentTime))

            processor.processOnce()

            it("THEN only notes meeting threshold should be written") {
              // Note1 and Note2 should not be written (too short)
              writeChannel.getRequestsForNote(note1).shouldBeEmpty()
              writeChannel.getRequestsForNote(note2).shouldBeEmpty()

              // Note3 should be written (300ms >= 250ms)
              writeChannel.getRequestsForNote(note3) shouldHaveSize 1

              // Note4 should not be written (too short)
              writeChannel.getRequestsForNote(note4).shouldBeEmpty()

              // Note5 should be written (250ms >= 250ms)
              writeChannel.getRequestsForNote(note5) shouldHaveSize 1

              // Note6 should be written (400ms >= 250ms)
              writeChannel.getRequestsForNote(note6) shouldHaveSize 1
            }

            it("THEN total written pairs should be 3") {
              writeChannel.writtenRequests shouldHaveSize 3
            }
          }
        }
      }

      describe("Zero duration sessions") {

        describe("GIVEN a processor with 1ms threshold") {
          val config = FakeVisitationHistoryConfig(minVisitationMillis = 1L)
          val (processor, nowProvider, writeChannel) = createTestProcessor(outFactory, config = config)
          val noteId = "zero-duration"

          describe("WHEN FOCUS and UNFOCUS have same timestamp") {
            val timestamp = 10000L

            nowProvider.setCurrentMillis(timestamp)
            processor.enqueueEvent(createFocusEvent(noteId, timestamp))
            processor.enqueueEvent(createUnfocusEvent(noteId, timestamp))

            processor.processOnce()

            it("THEN no pairs should be written (0ms < 1ms)") {
              writeChannel.writtenRequests.shouldBeEmpty()
            }
          }
        }

        describe("GIVEN a processor with 0ms threshold override") {
          val config = FakeVisitationHistoryConfig(minVisitationMillis = 250L)
          val (processor, nowProvider, writeChannel) = createTestProcessor(outFactory, config = config)
          val noteId = "zero-duration-override"

          describe("WHEN FOCUS and UNFOCUS have same timestamp with 0ms override") {
            val timestamp = 10000L

            nowProvider.setCurrentMillis(timestamp)
            processor.enqueueEvent(createFocusEvent(noteId, timestamp, minThresholdOverride = 0L))
            processor.enqueueEvent(createUnfocusEvent(noteId, timestamp, minThresholdOverride = 0L))

            processor.processOnce()

            it("THEN pair should be written (0ms >= 0ms)") {
              writeChannel.writtenRequests shouldHaveSize 1
            }
          }
        }
      }
    }
  })
