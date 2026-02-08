package com.thorg.core.orchestration.file

import com.asgard.core.file.watcher.FileWatcher
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.thorg.core.orchestration.events.EventSystem
import io.kotest.matchers.shouldNotBe
import io.mockk.mockk

class FileChangeEventEmitterFactoryTest :
  AsgardDescribeSpec({

    describe("createFileChangeEmitter") {
      it("WHEN mocked arguments AND called twice THEN return different instance") {
        // Given
        val fileWatcher = mockk<FileWatcher>()
        val eventSystem = mockk<EventSystem>()

        // When
        val result1 =
          FileChangeEventEmitterFactory.createFileChangeEmitter(fileWatcher, eventSystem, outFactory)
        val result2 = FileChangeEventEmitterFactory.createFileChangeEmitter(fileWatcher, eventSystem, outFactory)

        // Then
        result1 shouldNotBe result2
      }
    }
  })
