@file:OptIn(ExperimentalTime::class)

package com.asgard.core.out.sink.core.file.rotating

import com.asgard.AsgardEnvironment
import com.asgard.core.annotation.ThreadSafe
import com.asgard.core.out.data.OutDataLine
import com.asgard.core.out.sink.LogSink
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.Instant
import kotlin.time.Duration
import kotlin.time.ExperimentalTime

/**
 * A rotating file-based JSON log sink that writes log lines to date-based files.
 *
 * This class is responsible for writing log lines to files, delegating file path
 * management to the provided RotatingLogFilePathProvider instance.
 *
 * Thread-safety: Uses Mutex to prevent file corruption during concurrent writes.
 *
 * @param filePathProvider The provider that manages file paths and rotation logic
 */
@ThreadSafe
class RotatingLogFileJsonSink(
  private val filePathProvider: RotatingLogFilePathProvider,
  private val delayOnLoggingForTesting: Duration = Duration.ZERO,
) : LogSink {
  init {
    if (AsgardEnvironment.buildType.isRelease) {
      require(delayOnLoggingForTesting == Duration.ZERO) {
        "delayOnLoggingForTesting SHOULD be ZERO in RELEASE builds"
      }
    }
  }

  /**
   * Mutex to prevent file corruption on appends.
   *
   * While for short lines OS appears to handle appends without corruption in multi threaded
   * environment, we can see that for longer lines this is not the case and file append
   * can very much corrupt files.
   * [File Corruption Example with Append](http://www.glassthought.com/notes/hw5c0wrese0tqqasydhrffc)
   * Hence, just to be safe will mutex the file append.
   * */
  private val fileWriteMutex = Mutex()

  override suspend fun logImpl(outDataLine: OutDataLine) {
    // Convert kotlin.time.Instant to kotlinx.datetime.Instant for timezone operations
    val timestampMillis = outDataLine.timestamp.toEpochMilliseconds()
    val kotlinxInstant = Instant.fromEpochMilliseconds(timestampMillis)
    val targetFile = filePathProvider.getFileForTimestamp(kotlinxInstant)

    if (this.delayOnLoggingForTesting != Duration.ZERO) {
      delay(this.delayOnLoggingForTesting)
    }

    fileWriteMutex.withLock {
      // Write the log line to the file
      targetFile.appendText(
        outDataLine.toJson(),
        asNewLine = true,
        createParentDirectories = true,
      )
    }
  }

  override suspend fun logImpl(lines: List<OutDataLine>) {
    // Process each line sequentially - simpler and clearer
    //
    // The overhead of checking current file is minimal since logs in a batch
    // are unlikely to span multiple days.
    //
    // The overhead of writing to a file is also quite minimal as we will be actually
    // writing to the OS buffer instead of directly to disk, as we aren' flushing
    // to disk when we write.
    lines.forEach { line ->
      logImpl(line)
    }
  }

  override suspend fun close() {
    filePathProvider.close()

    // Nothing special to do on close - OS will flush buffers
  }
}
