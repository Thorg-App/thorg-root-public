package com.thorg.core.orchestration.events.data

import com.asgard.core.file.impl.filePath
import com.asgard.core.file.watcher.FileWatcherEventType
import com.asgard.test.mock.Mocker
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.thorg.core.data.core.impl.StubNoteImpl
import com.thorg.core.index.fileChangeProcessor.data.IndexIntent
import com.thorg.core.index.fileChangeProcessor.data.StagedEntry
import com.thorg.core.index.fileChangeProcessor.data.StagedEntrySource
import com.thorg.core.serialization.JsonUtil
import com.thorg.testsetup.VaultMocker
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.string.shouldNotContain
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject

class StagedEntryProcessedEventTest :
  AsgardDescribeSpec({

    describe("toCompactJson() serialization") {

      describe("GIVEN StagedEntryProcessedEvent with note WHEN toCompactJson() called") {
        val testNotePath = filePath("tmp", "test-note.md").absoluteNormalizedPathStr
        val testNote =
          StubNoteImpl.create(
            noteNameLowercase = "test.note",
            vault = VaultMocker.mockVault("test-vault"),
            noteSupportProviders = Mocker.mockRelaxed(),
          )
        val fileNotificationEvent =
          FileNotificationEvent(
            testNotePath,
            FileWatcherEventType.FileModified,
          )
        val stagedEntry = StagedEntry(
          source = StagedEntrySource.FromFileWatcher(fileNotificationEvent)
        )
        val processedEvent =
          StagedEntryProcessedEvent(
            processed = stagedEntry,
            note = testNote,
            processingType = ProcessingType.PROCESSED,
          )

        val compactJson = processedEvent.toCompactJson()
        val jsonElement = JsonUtil.toJsonElement(compactJson)

        it("THEN should serialize successfully without ERROR_ON_SERIALIZATION") {
          compactJson shouldNotContain "ERROR_ON_SERIALIZATION"
        }

        it("THEN should contain noteId field with the note's ID") {
          jsonElement.jsonObject["noteId"] shouldBe JsonPrimitive(testNote.id)
        }

        it("THEN should contain processingType field") {
          jsonElement.jsonObject["processingType"] shouldBe JsonPrimitive("PROCESSED")
        }

        it("THEN should contain filePath field") {
          jsonElement.jsonObject["filePath"] shouldBe JsonPrimitive(testNotePath)
        }

        it("THEN should contain intent field") {
          jsonElement.jsonObject["intent"] shouldBe JsonPrimitive(IndexIntent.TO_INDEX.name)
        }

        it("THEN should contain fileNotificationEvent field with event data") {
          val eventJson = jsonElement.jsonObject["fileNotificationEvent"]
          eventJson shouldNotBe null
          eventJson!!.jsonObject["filePath"] shouldBe JsonPrimitive(testNotePath)
        }

        it("THEN should be valid JSON") {
          // If we got here without exception, it's valid JSON
          // filePath, fileNotificationEvent, noteId, processingType, intent
          jsonElement.jsonObject.size shouldBe 5
        }
      }

      describe("GIVEN StagedEntryProcessedEvent without note WHEN toCompactJson() called") {
        val deletedNotePath = filePath("tmp", "deleted-note.md").absoluteNormalizedPathStr
        val fileNotificationEvent =
          FileNotificationEvent(
            deletedNotePath,
            FileWatcherEventType.FileDeleted,
          )
        val stagedEntry = StagedEntry(
          source = StagedEntrySource.FromFileWatcher(fileNotificationEvent)
        )
        val processedEvent =
          StagedEntryProcessedEvent(
            processed = stagedEntry,
            note = null,
            processingType = ProcessingType.NO_OP_DEEMED_NOT_MARKDOWN,
          )

        val compactJson = processedEvent.toCompactJson()
        val jsonElement = JsonUtil.toJsonElement(compactJson)

        it("THEN should serialize successfully without ERROR_ON_SERIALIZATION") {
          compactJson shouldNotContain "ERROR_ON_SERIALIZATION"
        }

        it("THEN should not contain noteId field (omitted when null due to explicitNulls=false)") {
          // AsgardJson is configured with explicitNulls = false, so null values are omitted
          val noteIdValue = jsonElement.jsonObject["noteId"]
          noteIdValue shouldBe null // Field is omitted when value is null
        }

        it("THEN should contain processingType field") {
          jsonElement.jsonObject["processingType"] shouldBe JsonPrimitive("NO_OP_DEEMED_NOT_MARKDOWN")
        }

        it("THEN should contain filePath field") {
          jsonElement.jsonObject["filePath"] shouldBe JsonPrimitive(deletedNotePath)
        }

        it("THEN should contain intent field for deindex") {
          jsonElement.jsonObject["intent"] shouldBe JsonPrimitive(IndexIntent.TO_DEINDEX.name)
        }

        it("THEN should be valid JSON") {
          // If we got here without exception, it's valid JSON
          // filePath, fileNotificationEvent, processingType, intent (noteId omitted when null)
          jsonElement.jsonObject.size shouldBe 4
        }
      }

      describe("GIVEN StagedEntryProcessedEvent with various ProcessingType values") {
        val testPath = filePath("tmp", "test.md").absoluteNormalizedPathStr
        ProcessingType.entries.forEach { processingType ->
          describe("WHEN processingType is ${processingType.name}") {
            val fileNotificationEvent =
              FileNotificationEvent(
                testPath,
                FileWatcherEventType.FileCreated,
              )
            val stagedEntry = StagedEntry(
              source = StagedEntrySource.FromFileWatcher(fileNotificationEvent)
            )
            val processedEvent =
              StagedEntryProcessedEvent(
                processed = stagedEntry,
                note = null,
                processingType = processingType,
              )

            val compactJson = processedEvent.toCompactJson()

            it("THEN should serialize successfully") {
              compactJson shouldNotContain "ERROR_ON_SERIALIZATION"
              val jsonElement = JsonUtil.toJsonElement(compactJson)
              jsonElement.jsonObject["processingType"] shouldBe JsonPrimitive(processingType.name)
            }
          }
        }
      }
    }
  })
