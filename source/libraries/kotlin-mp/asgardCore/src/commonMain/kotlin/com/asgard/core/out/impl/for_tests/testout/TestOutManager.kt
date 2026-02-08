package com.asgard.core.out.impl.for_tests.testout

import com.asgard.core.file.File
import com.asgard.core.file.FileExtension
import com.asgard.core.out.LogLevel
import com.asgard.core.out.LogLevelProvider
import com.asgard.core.out.OutFactory
import com.asgard.core.out.data.OutDataLine
import com.asgard.core.out.impl.for_tests.testout.impl.TestOutManagerStaticWrapImpl
import com.asgard.core.testTools.tmpFileInOutDirectory

/**
 * Interface to wrap access to [[TestOutManagerStatic]] without having
 * to rely on static access. */
interface TestOutManager {
  companion object {
    fun standard(): TestOutManager = TestOutManagerStaticWrapImpl.standard()
  }

  val outFactory: OutFactory

  /**
   * Clear out any log lines that have been accumulated. */
  suspend fun clearAccumulatedLines()

  /** Verifies that there are no accumulated out lines that are at or above the given level.
   *
   *  For example if you check for ERROR level and there is a WARN that is logged
   *  this method will pass.
   *
   *  However, if you check for WARN and there is a WARN or ERROR
   *  that is logged this method will throw. */
  suspend fun verifyNoLinesAtOrAbove(logLevel: LogLevel)

  suspend fun anyLinesAtOrAbove(logLevel: LogLevel): Boolean

  suspend fun linesAtOrAbove(logLevel: LogLevel): List<OutDataLine>

  /** Get the currently accumulated lines.
   *
   *  Refer to [[clearAccumulatedLines]] for clearing these lines. */
  suspend fun accumulatedLines(): List<OutDataLine>

  /**
   * ### Related Dev Tip
   * - [File.openInIntellij](thorg://notes/pchg9kv8x4ryjsyfkpgzai2)
   * */
  suspend fun dumpAccumulatedLinesToTmpFile(): File

  suspend fun dumpAccumulatedLinesToFile(fileToDumpTo: File = tmpFileInOutDirectory(FileExtension.JSONL)): File

  /** If you do override log level provider you can reset it to default using
   * [[resetLogLevelProvider]] */
  fun overrideLogLevelProvider(logLevelProvider: LogLevelProvider)

  /**
   * Companion method for [[overrideLogLevelProvider]] to reset the log level
   * provider back to default. */
  fun resetLogLevelProvider()

  suspend fun createMessageForOffendingLinesBreachDumpsLogs(breachThresholdLevel: LogLevel): String
}
