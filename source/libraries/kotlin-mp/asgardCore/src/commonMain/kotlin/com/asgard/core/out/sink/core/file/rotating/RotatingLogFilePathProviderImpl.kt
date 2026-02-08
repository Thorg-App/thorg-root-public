@file:OptIn(ExperimentalTime::class)

package com.asgard.core.out.sink.core.file.rotating

import com.asgard.core.annotation.ThreadSafe
import com.asgard.core.file.Directory
import com.asgard.core.file.File
import com.asgard.core.lifecycle.AsgardCloseable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.number
import kotlinx.datetime.toLocalDateTime
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

interface RotatingLogFilePathProvider : AsgardCloseable {
  /**
   * Gets or creates the log file for the given timestamp.
   *
   * This method is thread-safe and handles file rotation when the date changes.
   */
  suspend fun getFileForTimestamp(timestamp: Instant): File
}

/**
 * Manages file paths for date-based log rotation.
 *
 * This class is responsible for:
 * - Determining which file to use based on the current date in UTC
 * - Tracking the current active file
 * - Handling file rotation when the date changes
 *
 * All date calculations use UTC timezone for consistency across deployments and
 * to avoid DST-related complications.
 *
 * Thread-safety: Uses Mutex to ensure thread-safe file path management.
 *
 * @param logDirectory The directory where rotating log files will be stored
 * @param filePrefix Optional prefix for log files (default: "logs")
 *
 * Uses UTC timezone for date determination.
 *
 * Example:
 * ```kotlin
 * val provider = RotatingLogFilePathProviderImpl(
 *   logDirectory = File("/var/log/myapp"),
 *   filePrefix = "application"
 * )
 * // Timestamp 2025-01-15T23:30:00Z creates: application.2025_01_15.log
 * // Timestamp 2025-01-16T00:30:00Z creates: application.2025_01_16.log
 * ```
 */
@ThreadSafe
class RotatingLogFilePathProviderImpl(
  private val logDirectory: Directory,
  private val filePrefix: String,
) : RotatingLogFilePathProvider {
  // Current active file and its date
  private var currentFile: File? = null

  /** Date representing the current file. */
  private var currentFileDate: LocalDate? = null

  // Mutex for thread-safe file path management
  private val mutex = Mutex()

  /**
   * Gets or creates the log file for the given timestamp.
   * This method is thread-safe and handles file rotation when the date changes.
   */
  override suspend fun getFileForTimestamp(timestamp: Instant): File {
    val date = extractDateFromTimestamp(timestamp)

    return getOrCreateFileForDate(date)
  }

  /**
   * Gets or creates the log file for the given date.
   *
   * This method is thread-safe and handles file rotation when the date changes.
   */
  private suspend fun getOrCreateFileForDate(logEntryDate: LocalDate): File =
    mutex.withLock {
      // Check if we need to rotate to a new file
      if (currentFileDate != logEntryDate || currentFile == null) {
        // Create new file for this date
        val fileName = formatFileName(logEntryDate)

        currentFile = logDirectory.resolve(fileName)
        currentFileDate = logEntryDate
      }

      currentFile!!
    }

  /**
   * Extracts the local date from the given timestamp using UTC timezone.
   */
  private fun extractDateFromTimestamp(timestamp: Instant): LocalDate = timestamp.toLocalDateTime(TimeZone.UTC).date

  /**
   * Formats the file name for the given date.
   * Format: {prefix}.YYYY_MM_DD.log
   */
  private fun formatFileName(date: LocalDate): String {
    val year = date.year.toString().padStart(4, '0')
    val month =
      date.month.number
        .toString()
        .padStart(2, '0')
    val day = date.day.toString().padStart(2, '0')

    return "$filePrefix.${year}_${month}_$day.log"
  }

  /**
   * Gets the currently active log file, if any.
   * Useful for testing and debugging.
   */
  suspend fun getCurrentFile(): File? =
    mutex.withLock {
      currentFile
    }

  /**
   * Gets the date of the currently active log file, if any.
   * Useful for testing and debugging.
   */
  suspend fun getCurrentFileDate(): LocalDate? =
    mutex.withLock {
      currentFileDate
    }

  override suspend fun close() {
    /**
     * Clears the current file and date tracking.
     * Useful when closing the sink.
     */
    mutex.withLock {
      currentFile = null
      currentFileDate = null
    }
  }
}
