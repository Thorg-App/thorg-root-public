@file:OptIn(kotlin.time.ExperimentalTime::class)

package com.asgard.core.out.sink.core.console

import com.asgard.core.out.LogLevelProvider
import com.asgard.core.out.NoOpOut
import com.asgard.core.out.Out
import com.asgard.core.out.OutConsumer
import com.asgard.core.out.OutFactory
import com.asgard.core.out.data.OutDataLine
import com.asgard.core.out.impl.OutGeneral
import com.asgard.core.out.impl.backup.logBackup.LogBackup
import com.asgard.core.out.impl.printlnToErrorOut
import com.asgard.core.out.sink.LogSink
import com.asgard.core.out.sink.core.console.util.ConsoleOutUtils
import kotlin.reflect.KClass
import kotlin.time.Clock

class AlmostDevNullOutFactory(
  private val clock: Clock = OutFactory.REAL_CLOCK,
  private val outConsumers: List<OutConsumer>,
  /** This is the typical log level provider that will be used for out consumers. */
  private var logLevelProvider: LogLevelProvider,
  /** This one will actually be used to log to console. */
  private val actuallyLogToConsoleLogLevelProvider: LogLevelProvider = LogLevelProvider.INFO_HIGHLIGHT,
) : OutFactory {
  override fun getOutForClass(classHoldingOut: KClass<*>): Out {
    val almostDevNullOut =
      AlmostDevNullOut(
        classHoldingOut = classHoldingOut,
        actuallyLogToConsoleLogLevelProvider = actuallyLogToConsoleLogLevelProvider,
      )

    return OutGeneral(
      clock = clock,
      classHoldingOut = classHoldingOut,
      outConsumers = outConsumers,
      logLevelProvider = logLevelProvider,
      almostDevNullOut,
      logBackup = LogBackup.STDERR_INSTANCE,
    )
  }

  override fun setLogLevelProvider(logLevelProvider: LogLevelProvider) {
    this.logLevelProvider = logLevelProvider
  }

  override fun getLogLevelProvider(): LogLevelProvider = logLevelProvider

  override suspend fun close() {
    // Nothing to do as sink of this factory just writes to console.
  }
}

/**
 * Like [NoOpOut] but [OutConsumer] are respected.
 *
 * Primary use case: tests where we generate lots of output that we don't want to log,
 * but we do want to accumulate the logs in case the test fails, and we want to dump the
 * log lines.
 * */
class AlmostDevNullOut(
  private val classHoldingOut: KClass<*>,
  private val actuallyLogToConsoleLogLevelProvider: LogLevelProvider,
) : LogSink {
  override suspend fun logImpl(outDataLine: OutDataLine) {
    if (actuallyLogToConsoleLogLevelProvider.shouldWeLog(outDataLine.logLevel, classHoldingOut)) {
      printlnToErrorOut(ConsoleOutUtils.formatMessageAsJson(outDataLine))
    }
  }

  override suspend fun close() {
  }
}
