@file:OptIn(kotlin.time.ExperimentalTime::class)

package com.asgard.core.out.impl.backup.logBackup

import com.asgard.AsgardEnvironment
import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.annotation.ExpectsSingleInstance
import com.asgard.core.annotation.InitOnly
import com.asgard.core.annotation.NoThrow
import com.asgard.core.annotation.ThreadSafe
import com.asgard.core.file.Directory
import com.asgard.core.file.File
import com.asgard.core.file.impl.filePath
import com.asgard.core.util.getStackTraceAsString
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.Clock

/**
 * [Log Back up File When We Fail to Log](thorg://notes/zwnrzj9rh1j8do7128q8qqg)
 *
 * For location see: [failedToLogLogFilePathInTmpDir]
 *
 * This implementation only logs exception information to avoid leaking sensitive data
 * to the /tmp directory. The backup file contains only exception messages and stack traces
 * to help diagnose logging system failures.
 *
 * [ExpectsSingleInstance]: We are going to be doing synchronization to write to a file
 *    to avoid potential file corruption. The synchronization is only going to work if
 *    we have a single instance in the main application.
 * */
@ThreadSafe("Uses lock file to avoid file corruption.")
@ExpectsSingleInstance
class LogBackupFile constructor(
  private val logBackupStdErr: LogBackupStdErr,
  private val logParentDir: Directory,
  private val clock: Clock = Clock.System,
) : LogBackup {
  private val backupFile = failedToLogLogFilePathInTmpDir()

  /**
   * This is our backup, Let's make sure the writes to it are not corrupted due to
   * multiple threads using this, by adding a simple mutex around the appends
   * so even simple appends cannot corrupt our backup file.
   * [File Corruption Example with Append](http://www.glassthought.com/notes/hw5c0wrese0tqqasydhrffc)
   * */
  private val fileLock = Mutex()

  @NoThrow
  override suspend fun backupLogException(
    loggingFailureException: Throwable,
    contextMessageWithoutSensitiveData: String,
  ) {
    try {
      val timestamp = clock.now().toString()
      val stackTrace = getStackTraceAsString(loggingFailureException)
      val exceptionMessage = loggingFailureException.message ?: "No exception message"

      // Format: Only exception information, no original log data
      val logEntry =
        buildString {
          appendLine("=== LOGGING FAILURE ===")
          appendLine("Timestamp: $timestamp")
          appendLine("Context: $contextMessageWithoutSensitiveData")
          appendLine("Exception Type: ${loggingFailureException::class.simpleName}")
          appendLine("Exception Message: $exceptionMessage")
          appendLine("Stack Trace:")
          appendLine(stackTrace)
          appendLine("======================")
        }

      fileLock.withLock {
        backupFile.appendText(
          logEntry,
          asNewLine = false,
          createParentDirectories = true,
        )
      }
    } catch (exc: Exception) {
      // We failed to log to sink, and then we failed to log to back up file in
      // temporary directory. All we can do now is to log to STDERR, but in most
      // cases this is like just swallowing the error. But, not much we can do at
      // this point since our back-up failed as well. We do not foresee getting
      // here.
      logBackupStdErr.backupLogException(exc, "Failed to write to backup file: $contextMessageWithoutSensitiveData")
    }
  }

  /**
   * [Failed to Log Log](thorg://notes/zwnrzj9rh1j8do7128q8qqg)
   *  */
  @InitOnly
  @AnchorPoint("anchor_point.cIezT9pxNFPERMx9W3DyVfQq.E")
  private fun failedToLogLogFilePathInTmpDir(): File = logParentDir.resolve("asgard_failed_to_log_logs.log")
}
