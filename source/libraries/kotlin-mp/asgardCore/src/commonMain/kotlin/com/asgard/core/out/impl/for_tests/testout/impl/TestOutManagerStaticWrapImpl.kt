package com.asgard.core.out.impl.for_tests.testout.impl

import com.asgard.core.file.File
import com.asgard.core.out.LogLevel
import com.asgard.core.out.LogLevelProvider
import com.asgard.core.out.OutFactory
import com.asgard.core.out.data.OutDataLine
import com.asgard.core.out.impl.for_tests.testout.TestOutManager
import com.asgard.core.out.impl.for_tests.testout.TestOutManagerStatic

class TestOutManagerStaticWrapImpl : TestOutManager {
  companion object {
    fun standard(): TestOutManager = TestOutManagerStaticWrapImpl()
  }

  override val outFactory: OutFactory
    get() {
      return TestOutManagerStatic.testOutFactory
    }

  override suspend fun clearAccumulatedLines() {
    TestOutManagerStatic.clearAccumulatedLines()
  }

  override suspend fun verifyNoLinesAtOrAbove(logLevel: LogLevel) {
    TestOutManagerStatic.verifyNoLinesAtOrAbove(logLevel)
  }

  override suspend fun anyLinesAtOrAbove(logLevel: LogLevel): Boolean = TestOutManagerStatic.anyLinesAtOrAbove(logLevel)

  override suspend fun linesAtOrAbove(logLevel: LogLevel): List<OutDataLine> = TestOutManagerStatic.getInstance().linesAtOrAbove(logLevel)

  override suspend fun accumulatedLines(): List<OutDataLine> = TestOutManagerStatic.accumulatedLines()

  override suspend fun dumpAccumulatedLinesToTmpFile(): File = TestOutManagerStatic.dumpAccumulatedLinesToTmpFile()

  override suspend fun dumpAccumulatedLinesToFile(fileToDumpTo: File): File = TestOutManagerStatic.dumpAccumulatedLinesToFile(fileToDumpTo)

  override fun overrideLogLevelProvider(logLevelProvider: LogLevelProvider) {
    TestOutManagerStatic.overrideLogLevelProvider(logLevelProvider)
  }

  override fun resetLogLevelProvider() {
    TestOutManagerStatic.resetLogLevelProvider()
  }

  override suspend fun createMessageForOffendingLinesBreachDumpsLogs(breachThresholdLevel: LogLevel): String =
    TestOutManagerStatic.getInstance().createMessageForOffendingLinesBreachDumpsLogs(breachThresholdLevel)
}
