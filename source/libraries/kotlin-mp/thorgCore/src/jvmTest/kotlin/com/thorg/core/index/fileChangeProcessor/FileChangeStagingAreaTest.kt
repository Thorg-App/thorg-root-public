package com.thorg.core.index.fileChangeProcessor

import com.asgard.core.file.watcher.FileWatcherEventType
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.thorg.core.index.fileChangeProcessor.data.IndexIntent
import com.thorg.core.index.fileChangeProcessor.data.StagedResult
import com.thorg.core.orchestration.events.data.FileNotificationEvent
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue

class FileChangeStagingAreaTest :
  AsgardDescribeSpec({

    // Helper to create FileChangeEvent succinctly
    fun createEvent(
      filePath: String,
      type: FileWatcherEventType,
    ): FileNotificationEvent =
      FileNotificationEvent(
        filePath = filePath,
        updateType = type,
      )

    describe("FileChangeStagingArea - basic usage") {
      it("GIVEN no events, WHEN flush, THEN empty lists") {
        // GIVEN
        val fileChangeOutstandingEventsCounter = FileChangeOutstandingEventsCounterImpl()
        val stagingArea =
          FileChangeStagingArea.standard(outFactory, fileChangeOutstandingEventsCounter = fileChangeOutstandingEventsCounter)

        // WHEN
        val result = stagingArea.flush()

        // THEN
        result.assertEmpty()
        fileChangeOutstandingEventsCounter.areThereOutstandingEvents() shouldBe false
      }

      it("GIVEN a single create event, WHEN flush, THEN returns in toIndex with TO_INDEX intent") {
        val fileChangeOutstandingEventsCounter = FileChangeOutstandingEventsCounterImpl()

        // GIVEN
        val stagingArea = FileChangeStagingArea.standard(outFactory, fileChangeOutstandingEventsCounter)
        val event = createEvent("foo.txt", FileWatcherEventType.FileCreated)

        // WHEN
        stagingArea.add(event)

        fileChangeOutstandingEventsCounter.areThereOutstandingEvents() shouldBe true
        val result = stagingArea.flush()

        // It's the file processor that is in charge of doing the final zero out of
        // file counter not the staging area, hence even though we just flushed the
        // counter is still outstanding.
        fileChangeOutstandingEventsCounter.areThereOutstandingEvents() shouldBe true

        // THEN
        assertAll(
          { assertEquals(1, result.toIndex.size, "Should have 1 item in toIndex") },
          { assertEquals(0, result.toDeindex.size, "Should have 0 items in toDeindex") },
          { assertEquals(event, result.toIndex.first().requireFileNotificationEvent(), "Should match the event we added") },
          { assertEquals(IndexIntent.TO_INDEX, result.toIndex.first().intent, "Intent should be TO_INDEX") },
        )
      }

      it("GIVEN a single delete event, WHEN flush, THEN returns in toDeindex with TO_DEINDEX intent") {
        // GIVEN
        val stagingArea = FileChangeStagingArea.standard(outFactory, FileChangeOutstandingEventsCounterImpl())
        val event = createEvent("foo.txt", FileWatcherEventType.FileDeleted)

        // WHEN
        stagingArea.add(event)
        val result = stagingArea.flush()

        // THEN
        assertAll(
          { assertEquals(0, result.toIndex.size, "Should have 0 items in toIndex") },
          { assertEquals(1, result.toDeindex.size, "Should have 1 item in toDeindex") },
          { assertEquals(event, result.toDeindex.first().requireFileNotificationEvent(), "Should match the event we added") },
          { assertEquals(IndexIntent.TO_DEINDEX, result.toDeindex.first().intent, "Intent should be TO_DEINDEX") },
        )
      }

      it("GIVEN multiple events for different files, WHEN flush, THEN each file's event is returned") {
        // GIVEN
        val fileChangeOutstandingEventsCounter = FileChangeOutstandingEventsCounterImpl()
        val stagingArea = FileChangeStagingArea.standard(outFactory, fileChangeOutstandingEventsCounter)
        val e1 = createEvent("foo.txt", FileWatcherEventType.FileCreated)
        val e2 = createEvent("bar.txt", FileWatcherEventType.FileDeleted)

        // WHEN
        stagingArea.add(e1)
        stagingArea.add(e2)

        // Separate events for separate files => no deduplication
        fileChangeOutstandingEventsCounter.getOutstandingEventsCount() shouldBe 2

        val result = stagingArea.flush()

        // THEN
        assertAll(
          { assertEquals(1, result.toIndex.size, "One present file") },
          { assertEquals(e1, result.toIndex.first().requireFileNotificationEvent(), "Should be the created file") },
          { assertEquals(1, result.toDeindex.size, "One deleted file") },
          { assertEquals(e2, result.toDeindex.first().requireFileNotificationEvent(), "Should be the deleted file") },
        )
      }

      it("GIVEN multiple events for the same file path, THEN only the latest event is retained") {
        // GIVEN
        val fileChangeOutstandingEventsCounter = FileChangeOutstandingEventsCounterImpl()
        val stagingArea = FileChangeStagingArea.standard(outFactory, fileChangeOutstandingEventsCounter)

        // Let's say the file is first created, then modified, and finally deleted

        // WHEN
        stagingArea.add(createEvent("foo.txt", FileWatcherEventType.FileCreated))
        stagingArea.add(createEvent("foo.txt", FileWatcherEventType.FileModified))
        val deletedEvent = createEvent("foo.txt", FileWatcherEventType.FileDeleted)
        stagingArea.add(deletedEvent)

        // There should have been deduplication as there are multiple events for the same file path
        fileChangeOutstandingEventsCounter.getOutstandingEventsCount() shouldBe 1
        val result = stagingArea.flush()
        fileChangeOutstandingEventsCounter.getOutstandingEventsCount() shouldBe 1

        // THEN
        // We expect the final state to be the "deletedEvent".
        // So, "foo.txt" is not present => belongs in `toDeindex`.
        assertAll(
          { assertEquals(0, result.toIndex.size, "File ended as NotPresent => not in toIndex") },
          { assertEquals(1, result.toDeindex.size, "File ended up as deleted => 1 in toDeindex") },
          { assertEquals(deletedEvent, result.toDeindex.first().requireFileNotificationEvent(), "Should match the final (deleted) event") },
          { assertEquals(IndexIntent.TO_DEINDEX, result.toDeindex.first().intent, "Intent should be TO_DEINDEX") },
        )
      }

      it("GIVEN multiple events per multiple files latest ones are retained") {
        // GIVEN
        val fileChangeOutstandingEventsCounter = FileChangeOutstandingEventsCounterImpl()
        val stagingArea = FileChangeStagingArea.standard(outFactory, fileChangeOutstandingEventsCounter)

        val file1 = "foo.txt"
        stagingArea.add(createEvent(file1, FileWatcherEventType.FileCreated))
        stagingArea.add(createEvent(file1, FileWatcherEventType.FileDeleted))

        val file2 = "bar.txt"
        stagingArea.add(createEvent(file2, FileWatcherEventType.FileCreated))
        stagingArea.add(createEvent(file2, FileWatcherEventType.FileModified))

        fileChangeOutstandingEventsCounter.getOutstandingEventsCount() shouldBe 2
        val result = stagingArea.flush()
        fileChangeOutstandingEventsCounter.getOutstandingEventsCount() shouldBe 2

        // THEN
        assertAll(
          {
            result.toDeindex.size shouldBe 1
          },
          {
            result.toIndex.size shouldBe 1
          },
          {
            result.toDeindex.first().filePath.absoluteNormalizedPathStr shouldContain file1
          },
          {
            result.toIndex.first().filePath.absoluteNormalizedPathStr shouldContain file2
          },
        )
      }

      describe("GIVEN a flush has occurred") {
        // GIVEN
        val fileChangeOutstandingEventsCounter = FileChangeOutstandingEventsCounterImpl()
        val stagingArea =
          FileChangeStagingArea.standard(
            outFactory,
            fileChangeOutstandingEventsCounter = fileChangeOutstandingEventsCounter,
          )
        val event = createEvent("foo.txt", FileWatcherEventType.FileCreated)
        // WHEN
        stagingArea.add(event)
        val firstResult = stagingArea.flush()

        it("THEN subsequent flush is empty") {
          assertFalse(
            firstResult.toIndex.isEmpty(),
            "First flush should have the event.",
          )

          // Next flush should have nothing
          val secondResult = stagingArea.flush()
          secondResult.assertEmpty()
        }

        it("THEN fileChangeOutstandingEventsCounter still has event") {
          fileChangeOutstandingEventsCounter.areThereOutstandingEvents() shouldBe true
          fileChangeOutstandingEventsCounter.getOutstandingEventsCount() shouldBe 1
        }
      }
    }
  })

private fun StagedResult.assertEmpty() {
  assertAll(
    { assertTrue(toIndex.isEmpty(), "Should have no toIndex") },
    { assertTrue(toDeindex.isEmpty(), "Should have no toDeindex") },
  )
}
