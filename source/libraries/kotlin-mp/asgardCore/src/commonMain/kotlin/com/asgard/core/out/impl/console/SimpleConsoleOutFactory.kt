@file:OptIn(kotlin.time.ExperimentalTime::class)

package com.asgard.core.out.impl.console

import com.asgard.core.out.LogLevelProvider
import com.asgard.core.out.MostInclusiveLogLevelProvider
import com.asgard.core.out.Out
import com.asgard.core.out.OutConsumer
import com.asgard.core.out.OutFactory
import com.asgard.core.out.impl.OutGeneral
import com.asgard.core.out.impl.backup.logBackup.LogBackup
import com.asgard.core.out.sink.core.console.LogSinkSTDOUT
import kotlin.reflect.KClass

class SimpleConsoleOutFactory private constructor(
  private var logLevelProvider: LogLevelProvider = MostInclusiveLogLevelProvider(),
  private val outConsumers: List<OutConsumer> = listOf(),
  private val shouldAddExtraNewLine: Boolean = LogSinkSTDOUT.Default.SHOULD_ADD_EXTRA_NEW_LINE,
) : OutFactory {
  val logSinkSTDOUT =
    LogSinkSTDOUT(
      shouldAddExtraNewLine = shouldAddExtraNewLine,
    )

  override fun getOutForClass(classHoldingOut: KClass<*>): Out =
    OutGeneral(
      clock = OutFactory.REAL_CLOCK,
      classHoldingOut,
      logLevelProvider = logLevelProvider,
      outConsumers = outConsumers,
      logSink = logSinkSTDOUT,
      logBackup = LogBackup.STDERR_INSTANCE,
    )

  override fun setLogLevelProvider(logLevelProvider: LogLevelProvider) {
    this.logLevelProvider = logLevelProvider
  }

  override fun getLogLevelProvider(): LogLevelProvider = logLevelProvider

  override suspend fun close() {
    logSinkSTDOUT.close()
  }

  companion object {
    /** Provides a simple console out factory that creates Out instances which output
     *  everything that is given to it. */
    fun standard(
      shouldAddExtraNewLine: Boolean = LogSinkSTDOUT.Default.SHOULD_ADD_EXTRA_NEW_LINE,
      logLevelProvider: LogLevelProvider = MostInclusiveLogLevelProvider(),
      outConsumers: List<OutConsumer> = listOf(),
    ): SimpleConsoleOutFactory =
      SimpleConsoleOutFactory(
        logLevelProvider,
        outConsumers = outConsumers,
        shouldAddExtraNewLine = shouldAddExtraNewLine,
      )
  }
}
