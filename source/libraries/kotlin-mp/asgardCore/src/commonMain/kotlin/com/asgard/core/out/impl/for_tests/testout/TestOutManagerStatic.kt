@file:OptIn(kotlin.time.ExperimentalTime::class)

package com.asgard.core.out.impl.for_tests.testout

import com.asgard.core.file.File
import com.asgard.core.out.LogLevel
import com.asgard.core.out.LogLevelProvider
import com.asgard.core.out.data.OutDataLine
import com.asgard.core.out.impl.for_tests.testout.impl.TestOutManagerImpl
import com.asgard.core.out.sink.core.console.AlmostDevNullOutFactory

/**
 * Static access facade for [TestOutManagerImpl].
 *
 * This class delegates all operations to a single [TestOutManagerImpl] instance.
 * This pattern provides backward compatibility with existing code that uses static access
 * while enabling proper dependency injection via [TestOutManager] interface.
 *
 * ### Usage notes
 * Typically we should not be interacting with this class directly in tests and rather
 * access its usage through AsgardDescribeSpec. For new code, prefer using [TestOutManager]
 * interface obtained via [getInstance].
 */
class TestOutManagerStatic {
  companion object {
    /**
     * The single instance that holds all state and logic.
     * All static methods delegate to this instance.
     */
    private val instance = TestOutManagerImpl()

    /**
     * File at $PWD/.out/tmp/last_dumped_out_lines_from_test.jsonl
     *
     * Which will hold the contents of the last dumped file from a test that
     * last dumped, for easy access. (It will be overwritten)
     *
     * Note: not all tests are going to dump out lines, typically only
     * failing tests will dump.
     */
    val CACHED_LAST_DUMPED_OUT_FILE: File = TestOutManagerImpl.CACHED_LAST_DUMPED_OUT_FILE

    /**
     * Lower level [com.asgard.core.out.OutFactory] for testing.
     *
     * This out factory is used by the likes of
     * [com.asgard.testTools.describe_spec.AsgardDescribeSpec]
     */
    val testOutFactory: AlmostDevNullOutFactory
      get() = instance.outFactory as AlmostDevNullOutFactory

    suspend fun accumulatedLines(): List<OutDataLine> = instance.accumulatedLines()

    suspend fun clearAccumulatedLines() = instance.clearAccumulatedLines()

    /**
     * Verifies that there are no accumulated out lines that are at or above the given level.
     *
     * For example if you check for ERROR level and there is a WARN that is logged
     * this method will pass.
     *
     * However, if you check for WARN and there is a WARN or ERROR
     * that is logged this method will throw.
     */
    suspend fun verifyNoLinesAtOrAbove(logLevel: LogLevel) = instance.verifyNoLinesAtOrAbove(logLevel)

    suspend fun dumpAccumulatedLinesToTmpFile(): File = instance.dumpAccumulatedLinesToTmpFile()

    suspend fun dumpAccumulatedLinesToFile(dstFile: File): File = instance.dumpAccumulatedLinesToFile(dstFile)

    fun getInstance(): TestOutManager = instance

    suspend fun anyLinesAtOrAbove(logLevel: LogLevel): Boolean = instance.anyLinesAtOrAbove(logLevel)

    fun overrideLogLevelProvider(logLevelProvider: LogLevelProvider) = instance.overrideLogLevelProvider(logLevelProvider)

    fun resetLogLevelProvider() = instance.resetLogLevelProvider()
  }
}
