package com.thorg.core.visitHistory.unit.recentlyCreatedNoteTracker

import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.thorg.core.data.core.NoteId
import com.thorg.core.visitHistory.impl.RecentlyCreatedNoteTrackerImpl
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

/**
 * Unit tests for [RecentlyCreatedNoteTrackerImpl].
 *
 * Tests:
 * 1. Recording a note marks it as recently created
 * 2. Notes expire after TTL
 * 3. Different notes are tracked independently
 */
class RecentlyCreatedNoteTrackerImplTest :
  AsgardDescribeSpec({

    describe("RecentlyCreatedNoteTrackerImpl") {

      describe("GIVEN a tracker with 100ms TTL") {
        val tracker = RecentlyCreatedNoteTrackerImpl.create(ttl = 100.milliseconds)
        val noteId: NoteId = "test-note-id"

        describe("WHEN a note is recorded as created") {
          tracker.recordNoteCreated(noteId)

          it("THEN it should be reported as recently created immediately") {
            tracker.isRecentlyCreated(noteId) shouldBe true
          }
        }

        describe("WHEN checking a note that was never recorded") {
          val unknownNoteId: NoteId = "unknown-note-id"

          it("THEN it should NOT be reported as recently created") {
            tracker.isRecentlyCreated(unknownNoteId) shouldBe false
          }
        }
      }

      describe("GIVEN a tracker with 50ms TTL") {
        val tracker = RecentlyCreatedNoteTrackerImpl.create(ttl = 50.milliseconds)
        val noteId: NoteId = "expiring-note-id"

        describe("WHEN a note is recorded and we wait for TTL to expire") {
          tracker.recordNoteCreated(noteId)

          // Wait for expiration
          delay(100)

          it("THEN it should no longer be reported as recently created") {
            tracker.isRecentlyCreated(noteId) shouldBe false
          }
        }
      }

      describe("GIVEN a tracker tracking multiple notes") {
        val tracker = RecentlyCreatedNoteTrackerImpl.create(ttl = 100.milliseconds)
        val noteId1: NoteId = "note-1"
        val noteId2: NoteId = "note-2"
        val noteId3: NoteId = "note-3"

        describe("WHEN multiple notes are recorded") {
          tracker.recordNoteCreated(noteId1)
          tracker.recordNoteCreated(noteId2)
          // noteId3 is NOT recorded

          it("THEN recorded notes should be recently created") {
            tracker.isRecentlyCreated(noteId1) shouldBe true
            tracker.isRecentlyCreated(noteId2) shouldBe true
          }

          it("THEN non-recorded notes should NOT be recently created") {
            tracker.isRecentlyCreated(noteId3) shouldBe false
          }
        }
      }

      describe("GIVEN the default factory method") {
        val tracker = RecentlyCreatedNoteTrackerImpl.create()

        it("THEN it should use the default 5 second TTL") {
          // Verify the default TTL by checking the constant
          RecentlyCreatedNoteTrackerImpl.DEFAULT_TTL.inWholeSeconds shouldBe 5
        }

        describe("WHEN a note is recorded") {
          val noteId: NoteId = "default-ttl-note"
          tracker.recordNoteCreated(noteId)

          it("THEN it should be recently created immediately") {
            tracker.isRecentlyCreated(noteId) shouldBe true
          }
        }
      }
    }
  })
