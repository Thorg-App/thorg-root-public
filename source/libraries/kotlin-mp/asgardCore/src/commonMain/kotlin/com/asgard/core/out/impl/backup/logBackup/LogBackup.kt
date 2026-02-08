package com.asgard.core.out.impl.backup.logBackup

import com.asgard.core.annotation.NoThrow

/**
 * LogBackup is used to log exceptions about failures in the logging system itself.
 * This interface should only be used to log exception information about logging failures,
 * NOT the original log data, to avoid leaking sensitive information to less secure
 * locations like /tmp.
 */
interface LogBackup {
  /**
   * Logs exception information about a logging failure.
   *
   * @param loggingFailureException The exception that occurred during logging
   * @param contextMessageWithoutSensitiveData Optional context about what was being attempted when the failure occurred
   *                       Note we are aiming that this does NOT contain sensitive data to allow to
   *                       place backup file in directories that do not possess a high security level
   *                       like /tmp
   */
  @NoThrow
  suspend fun backupLogException(
    loggingFailureException: Throwable,
    contextMessageWithoutSensitiveData: String = "Logging system failure",
  )

  companion object {
    /**
     * Type should be LogBackupStdErr so that we place, that need
     * 'LogBackupStdErr' can use it. */
    val STDERR_INSTANCE: LogBackupStdErr = LogBackupStdErr.INSTANCE
  }
}
