package com.thorg.core.orchestration.file.impl

import com.asgard.core.file.file
import com.asgard.core.file.impl.filePath
import com.asgard.core.file.watcher.FileWatcherEventType
import com.asgard.core.out.impl.NoOpOutFactory
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.thorg.core.orchestration.events.EventEmitter
import com.thorg.core.orchestration.events.data.FileNotificationEvent
import com.thorg.core.orchestration.upToDate.FileReloadEventEnqueuerImpl
import io.kotest.matchers.shouldBe
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.runBlocking
import java.io.File

class FileReloadEventEnqueuerImplTest :
  AsgardDescribeSpec({

    describe("FileReloadEventEnqueuerImpl") {

      describe("enqueueReload with existing file") {
        it("SHOULD enqueue FileModified event WHEN file exists") {
          runBlocking {
            // GIVEN: A file that exists
            val testFile = File.createTempFile("test-reload", ".md")
            testFile.writeText("test content")
            val testFilePath = filePath(testFile.absolutePath)

            val eventEmitterMock = mockk<EventEmitter>(relaxed = true)
            val outFactory = NoOpOutFactory()
            val enqueuer = FileReloadEventEnqueuerImpl(eventEmitterMock, outFactory)

            // Capture the emitted event
            val eventSlot = slot<FileNotificationEvent>()

            // WHEN: Enqueuing reload
            enqueuer.enqueueReload(testFilePath)

            // THEN: FileModified event is emitted
            coVerify(exactly = 1) {
              eventEmitterMock.enqueueEventForEmission(capture(eventSlot), any())
            }

            val capturedEvent = eventSlot.captured
            capturedEvent.filePath.absoluteNormalizedPathStr shouldBe testFilePath.absoluteNormalizedPathStr
            capturedEvent.updateType shouldBe FileWatcherEventType.FileModified
            capturedEvent.extraDebugInfo shouldBe "triggered_by_enqueueReload"

            // Cleanup
            testFile.delete()
          }
        }
      }

      describe("enqueueReload with non-existing file") {
        it("SHOULD enqueue FileDeleted event WHEN file does not exist") {
          runBlocking {
            // GIVEN: A file path that doesn't exist
            val nonExistentPath = filePath("/tmp/non-existent-${System.currentTimeMillis()}.md")

            val eventEmitterMock = mockk<EventEmitter>(relaxed = true)
            val outFactory = NoOpOutFactory()
            val enqueuer = FileReloadEventEnqueuerImpl(eventEmitterMock, outFactory)

            // Capture the emitted event
            val eventSlot = slot<FileNotificationEvent>()

            // WHEN: Enqueuing reload
            enqueuer.enqueueReload(nonExistentPath)

            // THEN: FileDeleted event is emitted
            coVerify(exactly = 1) {
              eventEmitterMock.enqueueEventForEmission(capture(eventSlot), any())
            }

            val capturedEvent = eventSlot.captured
            capturedEvent.filePath.absoluteNormalizedPathStr shouldBe nonExistentPath.absoluteNormalizedPathStr
            capturedEvent.updateType shouldBe FileWatcherEventType.FileDeleted
            capturedEvent.extraDebugInfo shouldBe "triggered_by_enqueueReload"
          }
        }
      }

      describe("enqueueReload with String path") {
        it("SHOULD work with String path") {
          runBlocking {
            // GIVEN: A file that exists
            val testFile = File.createTempFile("test-reload-string", ".md")
            testFile.writeText("test content")
            val testFilePath = testFile.absolutePath

            val eventEmitterMock = mockk<EventEmitter>(relaxed = true)
            val outFactory = NoOpOutFactory()
            val enqueuer = FileReloadEventEnqueuerImpl(eventEmitterMock, outFactory)

            // Capture the emitted event
            val eventSlot = slot<FileNotificationEvent>()

            // WHEN: Enqueuing reload with String
            enqueuer.enqueueReload(testFilePath)

            // THEN: Event is emitted correctly
            coVerify(exactly = 1) {
              eventEmitterMock.enqueueEventForEmission(capture(eventSlot), any())
            }

            val capturedEvent = eventSlot.captured
            capturedEvent.updateType shouldBe FileWatcherEventType.FileModified

            // Cleanup
            testFile.delete()
          }
        }
      }

      describe("error handling") {
        it("SHOULD handle errors gracefully WHEN file operations fail") {
          runBlocking {
            // GIVEN: A non-existent path (tests error-free handling)
            val nonExistentPath = filePath("/tmp/error-test-${System.currentTimeMillis()}.md")

            val eventEmitterMock = mockk<EventEmitter>(relaxed = true)
            val outFactory = NoOpOutFactory()
            val enqueuer = FileReloadEventEnqueuerImpl(eventEmitterMock, outFactory)

            // WHEN: Enqueuing reload on non-existent file
            enqueuer.enqueueReload(nonExistentPath)

            // THEN: Should not throw - FileDeleted event is enqueued
            coVerify(exactly = 1) {
              eventEmitterMock.enqueueEventForEmission(any(), any())
            }
          }
        }
      }
    }
  })
