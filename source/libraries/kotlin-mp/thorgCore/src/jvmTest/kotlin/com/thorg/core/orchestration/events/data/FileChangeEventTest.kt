package com.thorg.core.orchestration.events.data

import com.asgard.core.file.impl.filePath
import com.asgard.core.file.watcher.FileWatcherEventType
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.thorg.core.serialization.JsonUtil
import io.kotest.matchers.shouldBe
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject

class FileChangeEventTest :
  AsgardDescribeSpec({

    describe("testing serialization") {
      describe("GIVEN a FileChangeEvent WHEN serialized to JSON") {
        val testPath = filePath("tmp", "path-val").absoluteNormalizedPathStr
        val originalEvent =
          FileNotificationEvent(
            testPath,
            FileWatcherEventType.FileCreated,
          )
        val actualJson = originalEvent.toJson()

        val actualJsonElement = JsonUtil.toJsonElement(actualJson)

        it("Contains value from parent") {
          actualJsonElement.jsonObject["eventType"] shouldBe JsonPrimitive("FileNotification")
        }

        it("Contains value from child class's constructor property") {
          actualJsonElement.jsonObject["filePath"] shouldBe JsonPrimitive(testPath)
        }
      }
    }
  })
