package com.asgard.core.file.watcher.impl

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.file.directory
import com.asgard.core.file.watcher.FileWatcherEvent
import com.asgard.core.file.watcher.FileWatcherEventType
import com.asgard.core.file.watcher.addNewDirectoriesAndStartWatching
import com.asgard.core.testTools.out.CommonTestFactory
import com.asgard.test.mock.Mocker
import com.asgard.test.mock.Mocker.Companion.clearMocks
import com.asgard.test.mock.Mocker.Companion.coEvery
import com.asgard.test.mock.Mocker.Companion.every
import com.asgard.test.mock.Mocker.Companion.spy
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import io.github.irgaly.kfswatch.KfsDirectoryWatcher
import io.github.irgaly.kfswatch.KfsDirectoryWatcherEvent
import io.github.irgaly.kfswatch.KfsEvent
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CoroutineScope

@AnchorPoint("anchor_point.BLJjmhrgIUpPXk7NJNm6rdTa")
class FileWatcherImplTest :
  AsgardDescribeSpec({

    // TODO: This class tests both Android (Kfswatch) and JVM (DirectoryWatcher) implementations
    // concurrently. Instead, we should split these across separate test targets. See
    // [Implement Android Specific Tests](thorg://notes/el7eqmw2u8lwbj8fo11qmcc).

    lateinit var mockScope: CoroutineScope
    lateinit var mockWatcher: KfsDirectoryWatcher
    lateinit var fileWatcherKfswatchImpl: FileWatcherKfswatchImpl

    val directories = arrayOf(directory("path1"), directory("path2"))

    beforeEach {
      mockScope = Mocker.mock()
      mockWatcher = Mocker.mock(relaxed = true)
      fileWatcherKfswatchImpl = spy(FileWatcherKfswatchImpl(CommonTestFactory.outFactory(), mockScope, mockWatcher))
      clearMocks(fileWatcherKfswatchImpl)
    }

    describe("addNewDirectoriesAndStartWatching") {
      it("should add new directories and start watching") {
        val callback = Mocker.mock<suspend (FileWatcherEvent) -> Unit>(relaxed = true)

        coEvery { fileWatcherKfswatchImpl.addToWatchedDirectories(any()) } returns Unit
        coEvery { fileWatcherKfswatchImpl.startWatching(any(), null) } returns Unit

        fileWatcherKfswatchImpl.addNewDirectoriesAndStartWatching(*directories, callback = callback)

        Mocker.coVerify({
          fileWatcherKfswatchImpl.addToWatchedDirectories(directories.toList())
          fileWatcherKfswatchImpl.startWatching(callback, null)
        })
      }
    }

    describe("addToWatchedDirectories") {
      it("should add directories to watched list") {

        fileWatcherKfswatchImpl.addToWatchedDirectories(directories.toList())

        Mocker.coVerify({ mockWatcher.add(*directories.map { it.absoluteNormalizedPathStr }.toTypedArray()) })
      }
    }

    describe("removeFromWatchedDirectories") {
      it("should remove directories from watched list") {

        fileWatcherKfswatchImpl.removeFromWatchedDirectories(directories.toList())

        Mocker.coVerify({ mockWatcher.remove(*directories.map { it.absoluteNormalizedPathStr }.toTypedArray()) })
      }
    }

    describe("stopWatching") {
      it("should stop watching and close the watcher") {
        fileWatcherKfswatchImpl.stopWatching()
        Mocker.coVerify({ mockWatcher.close() })
      }
    }

    describe("mapKfsEventToAsgardEvent") {
      val eventTypeMap =
        mapOf(
          KfsEvent.Create to FileWatcherEventType.FileCreated,
          KfsEvent.Modify to FileWatcherEventType.FileModified,
          KfsEvent.Delete to FileWatcherEventType.FileDeleted,
        )
      var mockKfsEvent = Mocker.mock<KfsDirectoryWatcherEvent>()

      eventTypeMap.forEach { (kfsEvent, asgardEvent) ->

        every { mockKfsEvent.event } returns kfsEvent
        every { mockKfsEvent.path } returns "testPath"
        every { mockKfsEvent.targetDirectory } returns "testTargetDirectory"

        it("should map KfsEvent.$kfsEvent to FileWatcherEventType.$asgardEvent") {
          val returnedEvent = fileWatcherKfswatchImpl.mapKfsEventToAsgardEvent(mockKfsEvent)
          returnedEvent.eventType shouldBe eventTypeMap[kfsEvent]
          returnedEvent.filePath.relativeNormalizedPathStr shouldBe "testTargetDirectory${fileSeparator}testPath"
        }
      }
    }

    describe("startWatching") {
    }
  })
