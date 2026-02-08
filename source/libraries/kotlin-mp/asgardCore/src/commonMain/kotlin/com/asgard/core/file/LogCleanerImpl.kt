package com.asgard.core.file

import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.out.OutFactory
import com.asgard.core.util.System
import kotlin.time.DurationUnit
import kotlin.time.toDuration

/**
 * Implementation of [LogCleaner] for cleaning old log files.
 *
 * This implementation:
 * - Scans only top-level files in each directory (non-recursive)
 * - Deletes files with extensions: .log and .log.[NUMBER] (rotated logs)
 * - Uses file modification time to determine age
 * - Logs errors for individual file deletion failures but continues processing
 *
 * @param outFactory Factory for creating structured logging output
 * @param system System utilities for getting current time
 */
class LogCleanerImpl(
  private val outFactory: OutFactory,
  private val system: System,
) : LogCleaner {
  private val out = outFactory.getOutForClass(LogCleaner::class)

  /**
   * File name suffixes to target for cleanup (case-sensitive).
   *
   * Note: We check full filename suffixes instead of just extensions
   * because File.extension only returns the part after the last dot.
   * Rotated logs (.log.1, .log.2, etc.) are handled separately by [isRotatedLog].
   */
  private val targetSuffixes = listOf(".log")

  /**
   * Checks if a filename matches the rotated log pattern: .log.[NUMBER]
   *
   * Examples of matching names:
   * - app.log.1
   * - app.log.2
   * - app.log.999
   *
   * Examples of non-matching names:
   * - app.log (handled by targetSuffixes)
   * - app.log.gz (compressed format, not rotated)
   * - app.log.abc (not a number)
   * - app.log. (no number after dot)
   *
   * @param fileName The filename to check
   * @return true if the filename matches the rotated log pattern
   */
  private fun isRotatedLog(fileName: String): Boolean {
    val logDotIndex = fileName.indexOf(".log.")
    if (logDotIndex == -1) return false

    val afterLogDot = fileName.substring(logDotIndex + ".log.".length)
    if (afterLogDot.isEmpty()) return false

    // Check if all characters after .log. are digits
    return afterLogDot.all { it.isDigit() }
  }

  override suspend fun cleanLogs(
    directories: List<Directory>,
    retentionDays: Int,
  ) {
    require(retentionDays > 0) { "retentionDays must be positive, got $retentionDays" }

    val cutoffTimeMillis =
      system.currentTimeMillis() - retentionDays.toDuration(DurationUnit.DAYS).inWholeMilliseconds
    var totalDeleted = 0

    out.info("log_cleaner_started") {
      listOf(
        Val(directories.size, ValType.COUNT),
        Val(retentionDays, ValType.COUNT), // Retention period in days
      )
    }

    directories
      .filter { it.exists() }
      .forEach { directory ->
        val deletedInDir = cleanDirectory(directory, cutoffTimeMillis)
        totalDeleted += deletedInDir
      }

    out.info("log_cleaner_completed") { listOf(Val(totalDeleted, ValType.COUNT)) }
  }

  /**
   * Cleans old log files from a single directory.
   *
   * @param directory The directory to clean
   * @param cutoffTimeMillis Files modified before this time will be deleted
   * @return Number of files successfully deleted
   */
  private suspend fun cleanDirectory(
    directory: Directory,
    cutoffTimeMillis: Long,
  ): Int {
    var deleted = 0

    directory
      .listFiles()
      .filter { !it.isDirectory() }
      .filter { file ->
        targetSuffixes.any { suffix -> file.name.endsWith(suffix) } ||
          isRotatedLog(file.name)
      }.filter { it.lastModifiedEpochMillis() < cutoffTimeMillis }
      .forEach { file ->
        try {
          file.delete()
          deleted++
          out.debug("log_file_deleted") { listOf(Val(file, ValType.FILE)) }
        } catch (e: Exception) {
          out.error(
            "log_file_deletion_failed",
            Val(file, ValType.FILE),
            Val(e, ValType.THROWABLE_KT),
          )
        }
      }

    return deleted
  }
}
