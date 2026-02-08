@file:OptIn(kotlin.time.ExperimentalTime::class)

package com.asgard.core.out.impl.for_tests.testout.impl

import com.asgard.core.data.value.MessageWithValues
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.exception.surface.AsgardVerifyException
import com.asgard.core.file.Directory
import com.asgard.core.file.File
import com.asgard.core.file.FileExtension
import com.asgard.core.out.LogLevel
import com.asgard.core.out.LogLevelProvider
import com.asgard.core.out.OutFactory
import com.asgard.core.out.data.OutDataLine
import com.asgard.core.out.impl.for_tests.testout.OutLinesAccumulator
import com.asgard.core.out.impl.for_tests.testout.TestOutManager
import com.asgard.core.out.sink.core.console.AlmostDevNullOutFactory
import com.asgard.core.testTools.tmpFileInOutDirectory

/**
 * Instance-based implementation of [TestOutManager].
 *
 * This class contains the actual logic for managing test output lines.
 * [TestOutManagerStatic] delegates to a single instance of this class
 * for backward compatibility with code that uses static access.
 */
class TestOutManagerImpl : TestOutManager {
  companion object {
    /**
     * File at $PWD/.out/tmp/last_dumped_out_lines_from_test.jsonl
     *
     * Which will hold the contents of the last dumped file from a test that
     * last dumped, for easy access. (It will be overwritten)
     *
     * Note: not all tests are going to dump out lines, typically only
     * failing tests will dump.
     */
    val CACHED_LAST_DUMPED_OUT_FILE: File =
      Directory
        .workingDir()
        .resolveDirectory(".out")
        .resolveDirectory("tmp")
        .mkdirs()
        .resolve("last_dumped_out_lines_from_test.jsonl")
  }

  private val defaultLogLevelProvider = LogLevelProvider.DEBUG

  private val outLinesAccumulator = OutLinesAccumulator()

  /**
   * Lower level [OutFactory] for testing.
   *
   * This out factory is used by the likes of
   * [com.asgard.testTools.describe_spec.AsgardDescribeSpec]
   */
  private val _testOutFactory =
    AlmostDevNullOutFactory(
      logLevelProvider = defaultLogLevelProvider,
      outConsumers =
        listOf(
          outLinesAccumulator,
        ),
    )

  override val outFactory: OutFactory
    get() = _testOutFactory

  override suspend fun accumulatedLines(): List<OutDataLine> = outLinesAccumulator.lines()

  override suspend fun clearAccumulatedLines() {
    outLinesAccumulator.clear()
  }

  override suspend fun verifyNoLinesAtOrAbove(logLevel: LogLevel) {
    if (anyLinesAtOrAboveImpl(logLevel)) {
      val dumpFile = dumpAccumulatedLinesToTmpFile()

      val offendingLines =
        accumulatedLines()
          .filter { it.logLevel.logLevelNumValue >= logLevel.logLevelNumValue }

      val offendingLogLevels =
        offendingLines
          .map { it.logLevel }
          .distinct()

      throw AsgardVerifyException(
        MessageWithValues(
          "There are lines at or above level=[$logLevel] in the accumulated lines," +
            " offending_log_levels=[$offendingLogLevels]. The lines are in file=[$dumpFile]",
          Val(offendingLogLevels, ValType.LOG_LEVEL_LIST),
          Val(dumpFile, ValType.FILE),
          Val(offendingLines.first(), ValType.OUT_DATA_LINE, "first_offending_line"),
        ),
      )
    }
  }

  override suspend fun anyLinesAtOrAbove(logLevel: LogLevel): Boolean = anyLinesAtOrAboveImpl(logLevel)

  private suspend fun anyLinesAtOrAboveImpl(logLevel: LogLevel): Boolean {
    val lines = accumulatedLines()
    val anyLineAtOrAbove =
      lines.any {
        it.logLevel.logLevelNumValue >= logLevel.logLevelNumValue
      }
    return anyLineAtOrAbove
  }

  override suspend fun linesAtOrAbove(logLevel: LogLevel): List<OutDataLine> =
    accumulatedLines().filter { it.logLevel >= logLevel }

  override suspend fun dumpAccumulatedLinesToTmpFile(): File {
    val fileToDumpTo = tmpFileInOutDirectory(FileExtension.JSONL, namePrefix = "out_lines_")

    return dumpAccumulatedLinesToFile(fileToDumpTo)
  }

  override suspend fun dumpAccumulatedLinesToFile(fileToDumpTo: File): File {
    val lines = accumulatedLines()

    val jsonList =
      lines.map {
        it.toJson()
      }

    fileToDumpTo
      .writeText(jsonList.joinToString("\n"))

    overwriteLastDumped(fileToDumpTo)

    return fileToDumpTo
  }

  private fun overwriteLastDumped(dumpedFile: File) {
    val lastDumpedFile = CACHED_LAST_DUMPED_OUT_FILE
    lastDumpedFile.delete()

    dumpedFile.copyTo(lastDumpedFile.path)
  }

  override fun overrideLogLevelProvider(logLevelProvider: LogLevelProvider) {
    _testOutFactory.setLogLevelProvider(logLevelProvider)
  }

  override fun resetLogLevelProvider() {
    _testOutFactory.setLogLevelProvider(defaultLogLevelProvider)
  }

  override suspend fun createMessageForOffendingLinesBreachDumpsLogs(breachThresholdLevel: LogLevel): String {
    val offendingLines = this.linesAtOrAbove(breachThresholdLevel)

    check(offendingLines.isNotEmpty()) {
      "There were no offending lines at or above level [$breachThresholdLevel]. " +
        "This is unexpected as this method should only be called when there are offending lines."
    }

    val offendingLevels = offendingLines.map { it.logLevel }.distinct()
    val msg =
      "There were out lines logged at or above log level [$breachThresholdLevel] offending " +
        "levels=[$offendingLevels] which are detected as part of " +
        "Please check the logs=[${this.dumpAccumulatedLinesToTmpFile()}] for more details. " +
        "Note: if your tests are clear of log errors and failures, then " +
        "something could have happened during the close operations, that have occurred as part " +
        "of afterSpec, processing.\n\n##Offending lines:\n${offendingLines.joinToString("\n")}"

    return msg
  }
}
