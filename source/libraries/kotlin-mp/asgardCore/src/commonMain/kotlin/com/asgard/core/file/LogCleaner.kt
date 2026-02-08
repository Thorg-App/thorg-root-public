package com.asgard.core.file

/**
 * Cleans old log files from configured directories.
 *
 * Deletes log files (with extensions: .log, .log.gz, .log.zip) that are older
 * than the specified retention period based on file modification time.
 */
interface LogCleaner {
  /**
   * Cleans old log files from the specified directories.
   *
   * Deletes files with extensions [.log, .log.gz, .log.zip] (case-sensitive)
   * that are older than the retention period based on file modification time.
   *
   * Only scans top-level files in each directory (non-recursive).
   *
   * If a file cannot be deleted, an error is logged and processing continues
   * with remaining files.
   *
   * @param directories List of directories to clean
   * @param retentionDays Number of days to retain files
   * @throws DirectoryNotFoundException if any directory doesn't exist
   * @throws IllegalArgumentException if retentionDays <= 0
   */
  suspend fun cleanLogs(
    directories: List<Directory>,
    retentionDays: Int = 30,
  )
}
