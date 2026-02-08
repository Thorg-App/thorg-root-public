package com.asgard.core.out.impl.backup.logBackup

import com.asgard.core.annotation.NoThrow
import com.asgard.core.util.System
import com.asgard.core.util.getStackTraceAsString
import com.asgard.core.util.system

class LogBackupStdErr(
  private val system: System,
) : LogBackup {
  private var failedToLogCounter = 0
  private var lastFailureContext: String? = null

  @NoThrow
  override suspend fun backupLogException(
    loggingFailureException: Throwable,
    contextMessageWithoutSensitiveData: String,
  ) {
    try {
      val exceptionInfo =
        buildString {
          appendLine("LOGGING FAILURE: $contextMessageWithoutSensitiveData")
          appendLine("Exception: ${loggingFailureException::class.simpleName}: ${loggingFailureException.message}")
          appendLine("Stack: ${getStackTraceAsString(loggingFailureException)}")
        }

      system.printToError(exceptionInfo)
    } catch (e: Exception) {
      // Well that's it, outputting to STDERR was the backup, of the backup and it failed.
      // We cannot log to any files as by the time we are here the file log failed.

      // We will increment the failure logging, later we should collect it with some
      // health provider object.
      failedToLogCounter++
      lastFailureContext = contextMessageWithoutSensitiveData
    }
  }

  companion object {
    val INSTANCE: LogBackupStdErr = LogBackupStdErr(system())
  }
}
