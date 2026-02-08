package com.thorg.core.health.impl

import com.asgard.core.coroutines.DispatcherProvider
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.file.watcher.FileWatcher
import com.asgard.core.file.watcher.FileWatcherEvent
import com.asgard.core.file.watcher.FileWatcherEventType
import com.asgard.core.file.watcher.FileWatcherFactory
import com.asgard.core.out.OutFactory
import com.asgard.core.platform.AppRuntime
import com.asgard.core.util.UUIDFactory
import com.thorg.core.data.environment.directories.DirectoryThorgWorkspaceTmp
import com.thorg.core.health.DeepHealthChecker
import com.thorg.core.health.DeepHealthChecker.Companion.DIRECTORY_WATCH_TIMEOUT_MILLIS
import com.thorg.core.health.DirectoryMonitoringHealthResult
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeout

class DeepHealthCheckerImpl(
  private val fileWatcherFactory: FileWatcherFactory,
  private val tmpDirectory: DirectoryThorgWorkspaceTmp,
  private val uuidFactory: UUIDFactory,
  private val outFactory: OutFactory,
  private val dispatcherProvider: DispatcherProvider,
  private val appRuntime: AppRuntime,
) : DeepHealthChecker {
  private val out = outFactory.getOutForClass(DeepHealthCheckerImpl::class)

  companion object {
    private const val TEST_FILE_NAME = "test.txt"
    private const val TEST_FILE_CONTENT = "health-check-test"
  }

  override suspend fun checkDirectoryMonitoring(): DirectoryMonitoringHealthResult {
    val result = singleCheckDirectoryMonitoring()

    if (!result.success) {
      // Arbitrary small delay before retrying
      delay(50)

      out.info("directory_monitoring_health_check_retrying_after_initial_failure", result.toVal())
      
      // There could be a case that File System just misses and event, since file system
      // monitoring is not perfect. Hence, if there was a single miss, we are going to
      // retry prior to deeming the health monitoring as failed.
      return singleCheckDirectoryMonitoring()
    }

    return result
  }

  private suspend fun singleCheckDirectoryMonitoring(): DirectoryMonitoringHealthResult {
    val uuid = uuidFactory.randomUUID()
    val testDirectory = tmpDirectory.resolveDirectory("file-monitoring-health-check-$uuid")

    testDirectory.mkdirs()

    var fileWatcher: FileWatcher? = null
    var result: DirectoryMonitoringHealthResult

    try {
      // Create file watcher
      fileWatcher =
        try {
          fileWatcherFactory.newFileWatcher(outFactory, dispatcherProvider, appRuntime)
        } catch (e: Exception) {
          throw DirectoryMonitoringSetupFailedException(
            "Failed to create file watcher",
            e,
          )
        }

      // Add directory to watch list
      try {
        fileWatcher.addToWatchedDirectories(listOf(testDirectory))
      } catch (e: Exception) {
        throw DirectoryMonitoringSetupFailedException(
          "Failed to add directory to file watcher",
          e,
        )
      }

      // Perform the health check
      result = performHealthCheck(fileWatcher, testDirectory)
    } finally {
      // Clean up file watcher
      fileWatcher?.let {
        try {
          it.stopWatching()
          out.debugWithoutValues("stopped_file_watcher")
        } catch (e: Exception) {
          out.warn("failed_to_stop_file_watcher", Val(e))
        }
      }

      // Clean up test directory
      try {
        testDirectory.deleteRecursively()
        out.debug("deleted_test_directory") {
          listOf(Val(testDirectory, ValType.DIRECTORY))
        }
      } catch (e: Exception) {
        out.warn(
          "failed_to_delete_test_directory",
          Val(testDirectory, ValType.DIRECTORY),
          Val(e),
        )
      }
    }

    return result
  }

  private suspend fun performHealthCheck(
    fileWatcher: FileWatcher,
    testDirectory: com.asgard.core.file.Directory,
  ): DirectoryMonitoringHealthResult {
    val testFile = testDirectory.resolve(TEST_FILE_NAME)

    // CRITICAL: Setup synchronization primitives BEFORE starting watcher
    // This avoids race condition where file is created before watcher is ready
    val watcherReady = CompletableDeferred<Unit>()
    val eventDeferred = CompletableDeferred<FileWatcherEvent>()
    val startTimeMs = System.currentTimeMillis()

    // Start watching with callbacks
    try {
      fileWatcher.startWatching(
        fileEventCallback = { event ->
          out.debug("received_file_event") {
            listOf(
              Val(event.eventType.toString(), ValType.EVENT_TYPE),
              Val(event.filePath, ValType.FILE_PATH_TYPED),
            )
          }

          // Complete the deferred with the event
          eventDeferred.complete(event)
        },
        startedToWatchDirectoriesCallback = {
          out.debugWithoutValues("file_watcher_started")
          // Signal that watcher is ready to receive events
          watcherReady.complete(Unit)
        },
      )
    } catch (e: Exception) {
      throw DirectoryMonitoringSetupFailedException(
        "Failed to start file watcher",
        e,
      )
    }

    // CRITICAL: Wait for watcher to be ready before creating file
    // Without this wait, there's a race condition where the file could be created
    // before the watcher starts watching, causing the FileCreated event to be missed.
    // This would result in a false negative (health check fails even though file
    // watcher is working, just wasn't ready yet).
    watcherReady.await()

    // NOW it's safe to create the test file - watcher is guaranteed to be watching
    try {
      testFile.writeText(TEST_FILE_CONTENT)
      out.debug("created_test_file") {
        listOf(Val(testFile, ValType.FILE))
      }
    } catch (e: Exception) {
      throw DirectoryMonitoringSetupFailedException(
        "Failed to create test file",
        e,
      )
    }

    // Wait for event with timeout
    return try {
      val receivedEvent =
        withTimeout(DIRECTORY_WATCH_TIMEOUT_MILLIS) {
          eventDeferred.await()
        }

      val durationMs = System.currentTimeMillis() - startTimeMs

      // Verify we got the right event type
      if (receivedEvent.eventType == FileWatcherEventType.FileCreated) {
        out.info(
          "directory_monitoring_health_check_passed",
          Val(durationMs, ValType.HEALTH_CHECK_DURATION_MS),
        )

        DirectoryMonitoringHealthResult(
          success = true,
          durationMs = durationMs,
          errorMessage = null,
          eventType = receivedEvent.eventType.toString(),
        )
      } else {
        val errorMsg = "Expected FileCreated event, got ${receivedEvent.eventType}"
        out.warn(
          "directory_monitoring_health_check_failed_wrong_event_type",
          Val(errorMsg, ValType.STRING_USER_AGNOSTIC),
          Val(receivedEvent.eventType.toString(), ValType.EVENT_TYPE),
        )

        DirectoryMonitoringHealthResult(
          success = false,
          durationMs = durationMs,
          errorMessage = errorMsg,
          eventType = receivedEvent.eventType.toString(),
        )
      }
    } catch (e: TimeoutCancellationException) {
      val durationMs = System.currentTimeMillis() - startTimeMs
      val errorMsg = "Timeout waiting for file event after ${DIRECTORY_WATCH_TIMEOUT_MILLIS}ms"

      out.warn(
        "directory_monitoring_health_check_failed_timeout",
        Val(errorMsg, ValType.STRING_USER_AGNOSTIC),
        Val(durationMs, ValType.HEALTH_CHECK_DURATION_MS),
      )

      DirectoryMonitoringHealthResult(
        success = false,
        durationMs = durationMs,
        errorMessage = errorMsg,
        eventType = null,
      )
    }
  }
}
