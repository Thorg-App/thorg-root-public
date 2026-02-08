@file:OptIn(kotlin.time.ExperimentalTime::class)

package com.asgard.core.out.impl

import com.asgard.core.out.*
import com.asgard.core.out.impl.backup.logBackup.LogBackup
import com.asgard.core.out.sink.LogSink
import kotlin.reflect.KClass

class OutGeneralFactory(
  private val sink: LogSink,
  private var logLevelProvider: LogLevelProvider = MostInclusiveLogLevelProvider(),
  private val outConsumers: List<OutConsumer> = listOf(),
  private val logBackup: LogBackup,
) : OutFactory {
  override fun getOutForClass(classHoldingOut: KClass<*>): Out {
    val outGeneral =
      OutGeneral(
        OutFactory.REAL_CLOCK,
        classHoldingOut,
        outConsumers,
        logLevelProvider,
        sink,
        logBackup,
      )

    return outGeneral
  }

  override fun setLogLevelProvider(logLevelProvider: LogLevelProvider) {
    this.logLevelProvider = logLevelProvider
  }

  override fun getLogLevelProvider(): LogLevelProvider = logLevelProvider

  override suspend fun close() {
    sink.close()
  }
}
