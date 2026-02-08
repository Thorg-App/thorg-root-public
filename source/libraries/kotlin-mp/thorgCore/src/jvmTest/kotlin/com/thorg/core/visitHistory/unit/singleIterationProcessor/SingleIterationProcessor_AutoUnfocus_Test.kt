package com.thorg.core.visitHistory.unit.singleIterationProcessor

import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe

/**
 * Unit tests for auto-unfocus functionality in [SingleIterationProcessor].
 *
 * Tests:
 * 1. TTL-based auto-unfocus (idle timeout)
 * 2. Note-switch auto-unfocus
 * 3. Manual UNFOCUS preventing TTL auto-unfocus
 */
class SingleIterationProcessor_AutoUnfocus_Test :
  AsgardDescribeSpec({

    describe("SingleIterationProcessor - Auto-unfocus functionality") {

      describe("TTL-based auto-unfocus") {

        describe("GIVEN a focused note") {
          val config =
            FakeVisitationHistoryConfig(
              minVisitationMillis = 1L,
              autoUnfocusTtlMillis = 5000L,
            )
          val (processor, nowProvider, writeChannel) = createTestProcessor(outFactory, config = config)
          val noteId = "test-note-ttl"

          describe("WHEN the note is focused and TTL expires") {
            val focusTime = 10000L
            val ttlExpiryTime = focusTime + 5000L

            nowProvider.setCurrentMillis(focusTime)
            processor.enqueueEvent(createFocusEvent(noteId, focusTime))

            // Advance time beyond TTL
            nowProvider.setCurrentMillis(ttlExpiryTime + 1000L)
            processor.processOnce()

            it("THEN an auto-UNFOCUS should be injected at TTL expiry time") {
              writeChannel.writtenRequests shouldHaveSize 1
              writeChannel.writtenRequests[0].visitPair.focusTimestampMillis shouldBe focusTime
              writeChannel.writtenRequests[0].visitPair.unfocusTimestampMillis shouldBe ttlExpiryTime
            }
          }
        }

        describe("GIVEN a focused note with manual UNFOCUS before TTL") {
          val config =
            FakeVisitationHistoryConfig(
              minVisitationMillis = 1L,
              autoUnfocusTtlMillis = 5000L,
            )
          val (processor, nowProvider, writeChannel) = createTestProcessor(outFactory, config = config)
          val noteId = "test-note-manual-unfocus"

          describe("WHEN the note is manually unfocused before TTL expires") {
            val focusTime = 10000L
            val manualUnfocusTime = focusTime + 2000L // Before TTL

            nowProvider.setCurrentMillis(focusTime)
            processor.enqueueEvent(createFocusEvent(noteId, focusTime))

            nowProvider.setCurrentMillis(manualUnfocusTime)
            processor.enqueueEvent(createUnfocusEvent(noteId, manualUnfocusTime))

            // Advance time beyond TTL
            nowProvider.setCurrentMillis(focusTime + 6000L)
            processor.processOnce()

            it("THEN only manual UNFOCUS should be written (no auto-UNFOCUS)") {
              writeChannel.writtenRequests shouldHaveSize 1
              writeChannel.writtenRequests[0].visitPair.focusTimestampMillis shouldBe focusTime
              writeChannel.writtenRequests[0].visitPair.unfocusTimestampMillis shouldBe manualUnfocusTime
            }
          }
        }

        describe("GIVEN a focused note just under TTL threshold") {
          val config =
            FakeVisitationHistoryConfig(
              minVisitationMillis = 1L,
              autoUnfocusTtlMillis = 5000L,
            )
          val (processor, nowProvider, writeChannel) = createTestProcessor(outFactory, config = config)
          val noteId = "test-note-under-ttl"

          describe("WHEN processOnce is called just before TTL expires") {
            val focusTime = 10000L
            val justBeforeTtl = focusTime + 4999L

            nowProvider.setCurrentMillis(focusTime)
            processor.enqueueEvent(createFocusEvent(noteId, focusTime))

            nowProvider.setCurrentMillis(justBeforeTtl)
            processor.processOnce()

            it("THEN no auto-UNFOCUS should be injected yet") {
              writeChannel.writtenRequests shouldHaveSize 0
            }
          }
        }
      }

      describe("Note-switch auto-unfocus") {

        describe("GIVEN a focused note") {
          val config = FakeVisitationHistoryConfig(minVisitationMillis = 1L)
          val (processor, nowProvider, writeChannel) = createTestProcessor(outFactory, config = config)
          val note1 = "test-note-1"
          val note2 = "test-note-2"

          describe("WHEN a different note is focused without unfocusing the first") {
            val focus1Time = 10000L
            val focus2Time = 12000L
            val unfocus2Time = 12001L // 1ms later to meet threshold

            nowProvider.setCurrentMillis(focus1Time)
            processor.enqueueEvent(createFocusEvent(note1, focus1Time))

            nowProvider.setCurrentMillis(focus2Time)
            processor.enqueueEvent(createFocusEvent(note2, focus2Time))

            // Unfocus note2 to trigger write
            nowProvider.setCurrentMillis(unfocus2Time)
            processor.enqueueEvent(createUnfocusEvent(note2, unfocus2Time))

            processor.processOnce()

            it("THEN note1 should have auto-UNFOCUS injected at note2 focus time") {
              val note1Requests = writeChannel.getRequestsForNote(note1)
              note1Requests shouldHaveSize 1
              note1Requests[0].visitPair.focusTimestampMillis shouldBe focus1Time
              note1Requests[0].visitPair.unfocusTimestampMillis shouldBe focus2Time
            }

            it("THEN note2 should have FOCUS+UNFOCUS pair") {
              val note2Requests = writeChannel.getRequestsForNote(note2)
              note2Requests shouldHaveSize 1
              note2Requests[0].visitPair.focusTimestampMillis shouldBe focus2Time
              note2Requests[0].visitPair.unfocusTimestampMillis shouldBe unfocus2Time
            }
          }
        }

        describe("GIVEN a focused note that is manually unfocused") {
          val config = FakeVisitationHistoryConfig(minVisitationMillis = 1L)
          val (processor, nowProvider, writeChannel) = createTestProcessor(outFactory, config = config)
          val note1 = "test-note-1"
          val note2 = "test-note-2"

          describe("WHEN note is unfocused, then another note is focused") {
            val focus1Time = 10000L
            val unfocus1Time = 11000L
            val focus2Time = 12000L

            nowProvider.setCurrentMillis(focus1Time)
            processor.enqueueEvent(createFocusEvent(note1, focus1Time))

            nowProvider.setCurrentMillis(unfocus1Time)
            processor.enqueueEvent(createUnfocusEvent(note1, unfocus1Time))

            nowProvider.setCurrentMillis(focus2Time)
            processor.enqueueEvent(createFocusEvent(note2, focus2Time))

            processor.processOnce()

            it("THEN note1 should have manual UNFOCUS (no auto-unfocus on note switch)") {
              val note1Requests = writeChannel.getRequestsForNote(note1)
              note1Requests shouldHaveSize 1
              note1Requests[0].visitPair.focusTimestampMillis shouldBe focus1Time
              note1Requests[0].visitPair.unfocusTimestampMillis shouldBe unfocus1Time
            }

            it("THEN note2 should not be written (no UNFOCUS yet)") {
              val note2Requests = writeChannel.getRequestsForNote(note2)
              note2Requests shouldHaveSize 0
            }
          }
        }

        describe("GIVEN rapid note switching (3 notes)") {
          val config = FakeVisitationHistoryConfig(minVisitationMillis = 1L)
          val (processor, nowProvider, writeChannel) = createTestProcessor(outFactory, config = config)
          val note1 = "rapid-1"
          val note2 = "rapid-2"
          val note3 = "rapid-3"

          describe("WHEN user rapidly switches between notes without unfocusing") {
            nowProvider.setCurrentMillis(10000L)
            processor.enqueueEvent(createFocusEvent(note1, 10000L))

            nowProvider.setCurrentMillis(11000L)
            processor.enqueueEvent(createFocusEvent(note2, 11000L))

            nowProvider.setCurrentMillis(12000L)
            processor.enqueueEvent(createFocusEvent(note3, 12000L))

            // Unfocus note3 to trigger writes (1ms later to meet threshold)
            nowProvider.setCurrentMillis(12001L)
            processor.enqueueEvent(createUnfocusEvent(note3, 12001L))

            processor.processOnce()

            it("THEN note1 should have auto-UNFOCUS at note2 focus time") {
              val note1Requests = writeChannel.getRequestsForNote(note1)
              note1Requests shouldHaveSize 1
              note1Requests[0].visitPair.focusTimestampMillis shouldBe 10000L
              note1Requests[0].visitPair.unfocusTimestampMillis shouldBe 11000L
            }

            it("THEN note2 should have auto-UNFOCUS at note3 focus time") {
              val note2Requests = writeChannel.getRequestsForNote(note2)
              note2Requests shouldHaveSize 1
              note2Requests[0].visitPair.focusTimestampMillis shouldBe 11000L
              note2Requests[0].visitPair.unfocusTimestampMillis shouldBe 12000L
            }

            it("THEN note3 should have FOCUS+UNFOCUS") {
              val note3Requests = writeChannel.getRequestsForNote(note3)
              note3Requests shouldHaveSize 1
              note3Requests[0].visitPair.focusTimestampMillis shouldBe 12000L
              note3Requests[0].visitPair.unfocusTimestampMillis shouldBe 12001L
            }
          }
        }
      }
    }
  })
