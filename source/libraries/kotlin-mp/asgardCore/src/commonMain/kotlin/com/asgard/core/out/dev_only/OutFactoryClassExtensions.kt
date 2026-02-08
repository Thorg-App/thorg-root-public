@file:OptIn(kotlin.time.ExperimentalTime::class)

package com.asgard.core.out.dev_only

import com.asgard.core.out.LogLevelProvider
import com.asgard.core.out.Out
import com.asgard.core.out.OutFactory
import com.asgard.core.out.impl.OutGeneral
import com.asgard.core.out.impl.backup.logBackup.LogBackup
import com.asgard.core.out.sink.core.console.LogSinkSTDOUT
import kotlin.reflect.KClass

/** This file is to contain extension methods for 'OutFactory' class.
 *  Not the instances of 'OutFactory'. */

/**
 * Simplifies creation of out factory to logs to console
 * ```
 * OutFactory.consoleFactory()
 * ```
 *
 * This is [dev_only](thorg://notes/ev3z4v8v2rcy9geqbx0ke68) to avoid
 * accidental use in production code.
 */
fun OutFactory.Companion.consoleFactory(): OutFactory {
  val logLevelProvider = LogLevelProvider.LOG_ALWAYS

  return object : OutFactory {
    override fun getOutForClass(classHoldingOut: KClass<*>): Out {
      // Return a console-specific Out implementation
      val logSinkSTDOUT = LogSinkSTDOUT()

      return OutGeneral(
        REAL_CLOCK,
        classHoldingOut,
        outConsumers = listOf(),
        logLevelProvider = logLevelProvider,
        logSinkSTDOUT,
        logBackup = LogBackup.STDERR_INSTANCE,
      )
    }

    override fun setLogLevelProvider(logLevelProvider: LogLevelProvider) {
      TODO()
    }

    override fun getLogLevelProvider(): LogLevelProvider = logLevelProvider

    override suspend fun close() {
      // nothing to do for console log factory on close
    }
  }
}
