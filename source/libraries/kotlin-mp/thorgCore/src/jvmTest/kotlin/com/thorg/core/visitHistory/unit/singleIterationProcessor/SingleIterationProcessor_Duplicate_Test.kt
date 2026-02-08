package com.thorg.core.visitHistory.unit.singleIterationProcessor

import com.asgard.testTools.describe_spec.AfterTestLogLevelVerifyConfig
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.describe_spec.AsgardDescribeSpecConfig
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe

/**
 * Unit tests for duplicate event protection in [SingleIterationProcessor].
 *
 * Tests:
 * 1. Duplicate FOCUS should be handled correctly
 * 2. Duplicate UNFOCUS should be handled correctly
 * 3. Multiple processing passes should not create duplicates
 *
 * IMPORTANT: These tests verify EXPECTED behavior, not current implementation.
 * If tests fail, it may indicate a bug in the implementation.
 */
class SingleIterationProcessor_Duplicate_Test :
  AsgardDescribeSpec(
    {

      describe("SingleIterationProcessor - Duplicate event protection") {

        describe("Duplicate FOCUS events") {

          describe("GIVEN a processor with a focused note") {
            val config = FakeVisitationHistoryConfig(minVisitationMillis = 1L)
            val (processor, nowProvider, writeChannel) = createTestProcessor(outFactory, config = config)
            val noteId = "duplicate-focus-test"

            describe("WHEN a second FOCUS event arrives for the same note") {
              val firstFocusTime = 10000L
              val secondFocusTime = 11000L
              val unfocusTime = 12000L

              nowProvider.setCurrentMillis(firstFocusTime)
              processor.enqueueEvent(createFocusEvent(noteId, firstFocusTime))

              nowProvider.setCurrentMillis(secondFocusTime)
              processor.enqueueEvent(createFocusEvent(noteId, secondFocusTime))

              nowProvider.setCurrentMillis(unfocusTime)
              processor.enqueueEvent(createUnfocusEvent(noteId, unfocusTime))

              processor.processOnce()

              // Test verifies correct behavior: Only the EARLIEST FOCUS should be used
              // when duplicate FOCUS events arrive for the same note. The second FOCUS
              // should be removed from buffer during cleanup without creating a new pair.
              it("THEN only one pair should be written (using earliest FOCUS)") {
                writeChannel.writtenRequests shouldHaveSize 1
                writeChannel.writtenRequests[0].visitPair.focusTimestampMillis shouldBe firstFocusTime
                writeChannel.writtenRequests[0].visitPair.unfocusTimestampMillis shouldBe unfocusTime
              }
            }
          }

          describe("GIVEN a processor with no focused note") {
            val config = FakeVisitationHistoryConfig(minVisitationMillis = 1L)
            val (processor, nowProvider, writeChannel) = createTestProcessor(outFactory, config = config)
            val noteId = "first-focus-test"

            describe("WHEN a FOCUS event arrives on empty history") {
              val focusTime = 10000L
              val unfocusTime = 11000L

              nowProvider.setCurrentMillis(focusTime)
              processor.enqueueEvent(createFocusEvent(noteId, focusTime))

              nowProvider.setCurrentMillis(unfocusTime)
              processor.enqueueEvent(createUnfocusEvent(noteId, unfocusTime))

              processor.processOnce()

              it("THEN the pair should be written") {
                writeChannel.writtenRequests shouldHaveSize 1
                writeChannel.writtenRequests[0].visitPair.focusTimestampMillis shouldBe focusTime
              }
            }
          }
        }

        describe("Duplicate UNFOCUS events") {

          describe("GIVEN a processor with a FOCUS+UNFOCUS pair") {
            val config = FakeVisitationHistoryConfig(minVisitationMillis = 1L)
            val (processor, nowProvider, writeChannel) = createTestProcessor(outFactory, config = config)
            val noteId = "duplicate-unfocus-test"

            describe("WHEN a second UNFOCUS event arrives after the first") {
              val focusTime = 10000L
              val firstUnfocusTime = 11000L
              val secondUnfocusTime = 12000L

              nowProvider.setCurrentMillis(focusTime)
              processor.enqueueEvent(createFocusEvent(noteId, focusTime))

              nowProvider.setCurrentMillis(firstUnfocusTime)
              processor.enqueueEvent(createUnfocusEvent(noteId, firstUnfocusTime))

              nowProvider.setCurrentMillis(secondUnfocusTime)
              processor.enqueueEvent(createUnfocusEvent(noteId, secondUnfocusTime))

              processor.processOnce()

              it("THEN only one pair should be written (using first UNFOCUS)") {
                writeChannel.writtenRequests shouldHaveSize 1
                writeChannel.writtenRequests[0].visitPair.unfocusTimestampMillis shouldBe firstUnfocusTime
              }
            }
          }
        }

        describe("Multiple processOnce calls") {

          describe("GIVEN a processor with a FOCUS+UNFOCUS pair already processed") {
            val config = FakeVisitationHistoryConfig(minVisitationMillis = 1L)
            val (processor, nowProvider, writeChannel) = createTestProcessor(outFactory, config = config)
            val noteId = "multiple-process-test"

            describe("WHEN processOnce is called multiple times") {
              val focusTime = 10000L
              val unfocusTime = 11000L

              nowProvider.setCurrentMillis(focusTime)
              processor.enqueueEvent(createFocusEvent(noteId, focusTime))

              nowProvider.setCurrentMillis(unfocusTime)
              processor.enqueueEvent(createUnfocusEvent(noteId, unfocusTime))

              processor.processOnce()
              val pairsAfterFirstProcess = writeChannel.writtenRequests.size

              // Call processOnce again
              processor.processOnce()
              val pairsAfterSecondProcess = writeChannel.writtenRequests.size

              it("THEN pairs should only be written once") {
                pairsAfterFirstProcess shouldBe 1
                pairsAfterSecondProcess shouldBe 1
              }
            }
          }
        }

        describe("Interleaved events for multiple notes") {

          describe("GIVEN a processor with events for 2 notes") {
            val config = FakeVisitationHistoryConfig(minVisitationMillis = 1L)
            val (processor, nowProvider, writeChannel) = createTestProcessor(outFactory, config = config)
            val note1 = "interleaved-1"
            val note2 = "interleaved-2"

            describe("WHEN events are interleaved correctly") {
              nowProvider.setCurrentMillis(10000L)
              processor.enqueueEvent(createFocusEvent(note1, 10000L))

              // Note switch triggers auto-unfocus for note1
              nowProvider.setCurrentMillis(11000L)
              processor.enqueueEvent(createFocusEvent(note2, 11000L))

              nowProvider.setCurrentMillis(12000L)
              processor.enqueueEvent(createUnfocusEvent(note2, 12000L))

              processor.processOnce()

              it("THEN note1 should have one pair (FOCUS + auto-UNFOCUS)") {
                val note1Requests = writeChannel.getRequestsForNote(note1)
                note1Requests shouldHaveSize 1
                note1Requests[0].visitPair.focusTimestampMillis shouldBe 10000L
                note1Requests[0].visitPair.unfocusTimestampMillis shouldBe 11000L
              }

              it("THEN note2 should have one pair (FOCUS + UNFOCUS)") {
                val note2Requests = writeChannel.getRequestsForNote(note2)
                note2Requests shouldHaveSize 1
                note2Requests[0].visitPair.focusTimestampMillis shouldBe 11000L
                note2Requests[0].visitPair.unfocusTimestampMillis shouldBe 12000L
              }

              it("THEN no duplicate pairs should exist") {
                writeChannel.writtenRequests shouldHaveSize 2
              }
            }
          }
        }

        describe("Out-of-order timestamp rejection") {

          describe("GIVEN a processor that has processed an event at time 10000") {
            val config = FakeVisitationHistoryConfig(minVisitationMillis = 1L)
            val (processor, nowProvider, writeChannel) = createTestProcessor(outFactory, config = config)
            val note1 = "timestamp-order-1"
            val note2 = "timestamp-order-2"

            describe("WHEN an event with earlier timestamp arrives after processing") {
              nowProvider.setCurrentMillis(10000L)
              processor.enqueueEvent(createFocusEvent(note1, 10000L))
              processor.enqueueEvent(createUnfocusEvent(note1, 11000L))

              processor.processOnce()

              // Try to enqueue event with earlier timestamp
              nowProvider.setCurrentMillis(9000L)
              processor.enqueueEvent(createFocusEvent(note2, 9000L))

              processor.processOnce()

              it("THEN the out-of-order event should be rejected") {
                val note2Requests = writeChannel.getRequestsForNote(note2)
                note2Requests shouldHaveSize 0
              }

              it("THEN only the first note's pair should be written") {
                writeChannel.writtenRequests shouldHaveSize 1
              }
            }
          }

          describe("GIVEN an empty processor") {
            val config = FakeVisitationHistoryConfig(minVisitationMillis = 1L)
            val (processor, nowProvider, writeChannel) = createTestProcessor(outFactory, config = config)
            val noteId = "timestamp-equal"

            describe("WHEN FOCUS and UNFOCUS have equal timestamps") {
              val timestamp = 10000L

              nowProvider.setCurrentMillis(timestamp)
              processor.enqueueEvent(createFocusEvent(noteId, timestamp))
              processor.enqueueEvent(createUnfocusEvent(noteId, timestamp))

              processor.processOnce()

              it("THEN no pair should be written (0ms session below 1ms threshold)") {
                // With minThresholdMillis = 1L, 0ms session should not be written
                // But events should be accepted into buffer (not rejected)
                writeChannel.writtenRequests shouldHaveSize 0
                processor.isBufferEmpty() shouldBe true
              }
            }
          }
        }
      }
    },
    config =
      AsgardDescribeSpecConfig(
        // Don't verify log levels (out-of-order events generate warnings which are expected)
        afterTestLogLevelVerifyConfig = AfterTestLogLevelVerifyConfig.DONT_VERIFY,
      ),
  )
