@file:OptIn(kotlin.time.ExperimentalTime::class)

package com.asgard.core.out.impl.console

import com.asgard.core.out.LogLevelProvider
import com.asgard.core.out.MostInclusiveLogLevelProvider
import com.asgard.core.out.Out
import com.asgard.core.out.OutConsumer
import com.asgard.core.out.OutFactory
import com.asgard.core.out.impl.OutGeneral
import com.asgard.core.out.impl.backup.logBackup.LogBackup
import com.asgard.core.out.sink.core.console.LogSinkSTDERR
import kotlin.reflect.KClass

/** Gives instance of [[LogSinkSTDERR]] as Out.
 * */
class ConsoleOutToErrorStreamFactory(
  private var logLevelProvider: LogLevelProvider,
  private val outConsumers: List<OutConsumer>,
) : OutFactory {
  val LogSinkSTDERR = LogSinkSTDERR()

  override fun getOutForClass(classHoldingOut: KClass<*>): Out =
    OutGeneral(
      clock = OutFactory.REAL_CLOCK,
      classHoldingOut,
      logLevelProvider = this.logLevelProvider,
      outConsumers = outConsumers,
      logSink = LogSinkSTDERR,
      logBackup = LogBackup.STDERR_INSTANCE,
    )

  override fun setLogLevelProvider(logLevelProvider: LogLevelProvider) {
    this.logLevelProvider = logLevelProvider
  }

  override fun getLogLevelProvider(): LogLevelProvider = logLevelProvider

  override suspend fun close() {
    LogSinkSTDERR.close()
  }

  companion object {
    fun standard(
      logLevelProvider: LogLevelProvider = MostInclusiveLogLevelProvider(),
      outConsumers: List<OutConsumer> = listOf(),
    ): OutFactory =
      ConsoleOutToErrorStreamFactory(
        logLevelProvider,
        outConsumers,
      )
  }
}
