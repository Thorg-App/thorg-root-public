@file:OptIn(kotlin.time.ExperimentalTime::class)

package com.asgard.core.out.impl

import com.asgard.AsgardEnvironment
import com.asgard.core.data.value.MessageWithValues
import com.asgard.core.data.value.Val
import com.asgard.core.out.*
import com.asgard.core.out.OutInput.Companion.LogSource
import com.asgard.core.out.impl.backup.OutFailureHandler
import com.asgard.core.out.impl.backup.logBackup.LogBackup
import com.asgard.core.out.sink.LogSink
import com.asgard.core.util.verify
import kotlin.reflect.KClass
import kotlin.time.Clock

/**
 * Notice that out consumers are going to be called only if the
 * log level of the message is met. We can consider adding some non log level gated out consumers
 * however the challenge comes with the following method:
 *
 * ```
 *   override fun log(
 *     logLevel: LogLevel,
 *     message: String,
 *     values: () -> List<Val>,
 *   )
 * ```
 *
 * Which only computes values if the log message is met. If we want to send values to all consumers
 * this computation would happen regardless if out consumers process these messages or not.
 *
 * Hence, for now if you want to rely on out consumers for things like Metrics make sure
 * the log level that you send is at least INFO as we AIM to have INFO turned on all the time.
 * */
class OutGeneral(
  clock: Clock,
  private val classHoldingOut: KClass<*>,
  private val outConsumers: List<OutConsumer>,
  private val logLevelProvider: LogLevelProvider,
  private val logSink: LogSink,
  private val logBackup: LogBackup,
) : Out {
  private val outDataLineBuilder: OutDataLineBuilder =
    OutDataLineBuilderImpl(
      clock,
      classHoldingOut,
    )
  private val failureHandler: OutFailureHandler =
    OutFailureHandler(
      logSink,
      logBackup = logBackup,
      clock = clock,
    )

  override suspend fun log(outInput: OutInput) {
    require(outInput.source == LogSource.LOCAL_PROCESS, {
      "For now we are only ready for local source."
    })

    if (shouldWeLog(outInput.logLevel)) {
      val outDataLine = outDataLineBuilder.buildOutDataLine(outInput)

      try {
        // Perform log implementation.
        logSink.logImpl(outDataLine)
      } catch (exc: Exception) {
        failureHandler.failureToToProcessOutDataLineOnLogSink(outDataLine, exc)
      }

      // Pass the values to out consumers.
      outConsumers.forEach { consumer ->
        try {
          consumer.consume(outDataLine)
        } catch (exc: Exception) {
          failureHandler.failureToToFeedOutDataLineToOutConsumer(
            consumer,
            outDataLine,
            exc,
          )
        }
      }
    }
  }

  final override suspend fun log(
    logLevel: LogLevel,
    message: String,
    vararg values: Val,
  ) {
    log(
      OutInput(
        logLevel,
        message,
        values.toList(),
        source = LogSource.LOCAL_PROCESS,
      ),
    )
  }

  final override suspend fun log(
    logLevel: LogLevel,
    message: String,
    values: () -> List<Val>,
  ) {
    if (shouldWeLog(logLevel)) {
      // We only compute the values() function if our log level is being met.
      log(logLevel, message, *values().toTypedArray())
    }
  }

  final override suspend fun log(
    logLevel: LogLevel,
    message: String,
    valueProviders: Map<LogLevel, () -> List<Val>>,
  ) {
    if (AsgardEnvironment.buildType.isNonRelease) {
      // Verify that log level of each value is less than or equal to the log level
      // of the message.
      //
      // This verification exists to prevent thinking that higher level log values
      // would be logged if the message log level does not pass the threshold.
      valueProviders.forEach {
        verify(it.key.logLevelNumValue <= logLevel.logLevelNumValue) {
          MessageWithValues(
            "Log level of the message is less than the log level of the value provider. " +
              "We are logging at ${logLevel.name} but the value provider is at ${it.key.name}",
          )
        }
      }
    }

    if (shouldWeLog(logLevel)) {
      // Filter and compute values only for the log levels that are being met.
      val relevantValues =
        valueProviders
          .entries
          // For each individual value we will check if it passes the logging threshold.
          .filter { shouldWeLog(it.key) }
          .sortedByDescending { it.key.logLevelNumValue } // We want to log the most important values first.
          .flatMap { it.value() }

      // Log the message with the computed values
      log(logLevel, message, *relevantValues.toTypedArray())
    }
  }

  private fun shouldWeLog(logLevel: LogLevel): Boolean = logLevelProvider.shouldWeLog(logLevel, classHoldingOut)
}
