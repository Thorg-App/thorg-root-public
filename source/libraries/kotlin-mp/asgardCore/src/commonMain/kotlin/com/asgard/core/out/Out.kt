package com.asgard.core.out

import com.asgard.core.data.value.MessageWithValues
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.exception.base.getLogLevel
import com.asgard.core.extensions.toVal
import com.asgard.core.out.sink.core.console.AlmostDevNullOut

data class OutInput(
  val logLevel: LogLevel,
  val message: String,
  val values: List<Val>,
  val source: LogSource = LogSource.LOCAL_PROCESS,
  /** Allows you to override the class the use case is when we receive logs from the client.
   * [Out.ReceivingLogsFromClient](thorg://notes/ut2gj0k8wf3ey1lgyfjjrf1) */
  val clazz: String? = null,
  /**
   * Setting this value overrides thread info being logged.
   *
   * Set this value when you do NOT want log implementation to gather this value for you.
   *
   * The only use case right now for NOT allowing log implementation to gather
   * this value is when we are receiving logs from the client.
   * [Out.ReceivingLogsFromClient](thorg://notes/ut2gj0k8wf3ey1lgyfjjrf1)
   * */
  val threadInfo: ThreadInfo? = null,
) {
  companion object {
    // TODO: REMOVE
    enum class LogSource {
      /**
       * Logs received from the client, Example logs we received from
       * Thorg visual studio code extension. */
      CLIENT,

      /**
       * Example: Thorg Server logging its logs.
       * */
      LOCAL_PROCESS,
    }
  }
}

/**
 * Akin to a logger, with special attention to the
 * log sensitivity of values that are being logged.
 *
 * To use this interface properly NEVER embed values directly into the message.
 * Instead, use the values parameter.
 *
 * Related notes:
 * - [Log Parsing](thorg://notes/k3qtdjvwzrc7n09kbeuidoi)
 * - [Out](thorg://notes/hwpsgqdpjy6qensfc4f6apf)
 *  */
interface Out {
  suspend fun log(outInput: OutInput)

  suspend fun log(
    logLevel: LogLevel,
    message: String,
    vararg values: Val,
  )

  /**
   * This method allows to compute the values only if the log level is actually being met.
   * By wrapping the value computation in a lambda, we can avoid the computation if the log level
   * is not being met.
   *
   * This is most useful for DEBUG level messaging. Since the debug level is not always enabled,
   * and we often want to have more data dumped when we are debugging.
   *
   * Example use case is when we want to serialize some reference value to JSON for the sake
   * providing debugging output.
   * */
  suspend fun log(
    logLevel: LogLevel,
    message: String,
    values: () -> List<Val>,
  )

  // [Optimization Candidate](thorg://notes/p9ctz0lssyyt3rlrarzli0v)
  // avoid conversion to typed array and implement the log functionality
  // for the MessageWithValues
  suspend fun log(
    logLevel: LogLevel,
    messageWithValues: MessageWithValues,
  ) = log(logLevel, messageWithValues.message, *messageWithValues.values.toTypedArray())

  /**
   * Logs a message with computed values based on the specified log level.
   *
   * This method evaluates and logs values conditionally based on the log level provided.
   * Only lambdas associated with log levels that meet or exceed the current log level threshold
   * will be executed. The values produced by these lambdas are sorted by log level priority,
   * with the most important values (higher log levels) being logged first.
   *
   * **Key Features:**
   * - **Lazy Evaluation:** Values are computed only if the log level threshold is met.
   *   This avoids unnecessary computation for levels that do not meet the criteria.
   *   And allows us to have a single log statement with multiple levels of value instead
   *   of having multiple log statements that follow each other to log different levels of detail
   *   (different amount of values)
   * - **Sorted by Priority:** Values are logged in descending order of their associated log levels,
   *   ensuring the most critical information appears first in the log output.
   *
   * **Example Use Case:**
   * ```
   *   out.log(
   *     LogLevel.INFO, "message-1", mapOf(
   *       LogLevel.INFO to { listOf(Val(name, ValType.JUST_NAME)) },
   *       LogLevel.DEBUG to { listOf(Val(fully_expanded_value, ValType.FULLY_EXPANDED_VALUE)) },
   *     )
   *   )
   * ```
   *
   * - If the current log level is `INFO`, only the `INFO` lambda will be executed.
   * - If the current log level is `DEBUG`, both `INFO` and `DEBUG` lambdas will be executed,
   *   and their values will be included in the log output, with `INFO` values appearing before `DEBUG`.
   *
   * @param logLevel The level at which this log is executed. This determines the threshold for
   *                 evaluating whether we want to log the message, prior to even getting to the values.
   *                 This MUST have higher or equal priority to the highest priority in the
   *                 value providers map.
   * @param message The log message to display.
   * @param valueProviders A map of log levels to lambdas that compute values. Each log level is
   *                       associated with a lambda that returns a list of values to log.
   *                       Only lambdas corresponding to log level that is greater than or equal
   *                       to the currently set log level at the [[Out]] level will be logged.
   *                       Lambdas not meeting the log level threshold will NOT be evaluated.
   */
  suspend fun log(
    logLevel: LogLevel,
    message: String,
    valueProviders: Map<LogLevel, () -> List<Val>>,
  )

  suspend fun fatal(
    message: String,
    vararg values: Val,
  ) = log(LogLevel.FATAL, message, *values)

  suspend fun error(
    message: String,
    vararg values: Val,
  ) = log(LogLevel.ERROR, message, *values)

  suspend fun warn(messageWithValues: MessageWithValues) = log(LogLevel.WARN, messageWithValues)

  suspend fun warn(
    message: String,
    vararg values: Val,
  ) = log(LogLevel.WARN, message, *values)

  suspend fun warn(
    message: String,
    valueProviders: Map<LogLevel, () -> List<Val>>,
  ) = log(LogLevel.WARN, message, valueProviders)

  suspend fun warn(
    message: String,
    values: List<Val>,
  ) = log(LogLevel.WARN, message) {
    values
  }

  suspend fun error(
    exception: Exception,
    vararg values: Val,
  ) {
    log(LogLevel.ERROR, exception.message ?: "NO_MSG_PROVIDED_FOR_EXCEPTION") {
      values.toList() + Val(exception, ValType.THROWABLE_KT)
    }
  }

  suspend fun error(
    message: String,
    valueProviders: Map<LogLevel, () -> List<Val>>,
  ) = log(LogLevel.ERROR, message, valueProviders)

  suspend fun infoChatter(
    message: String,
    vararg values: Val,
  ) = log(LogLevel.INFO_CHATTER, message, *values)

  suspend fun infoVerbose(
    message: String,
    vararg values: Val,
  ) = log(LogLevel.INFO_VERBOSE, message, *values)

  suspend fun info(
    message: String,
    vararg values: Val,
  ) = log(LogLevel.INFO, message, *values)

  suspend fun infoHighlight(
    message: String,
    vararg values: Val,
  ) = log(LogLevel.INFO_HIGHLIGHT, message, *values)

  suspend fun info(
    message: String,
    values: () -> List<Val>,
  ) = log(LogLevel.INFO, message, values)

  suspend fun info(
    message: String,
    valueProviders: Map<LogLevel, () -> List<Val>>,
  ) = log(LogLevel.INFO, message, valueProviders)

  suspend fun dataError(
    message: String,
    vararg values: Val,
  ) = log(LogLevel.DATA_ERROR, message, *values)

  suspend fun dataError(
    message: String,
    values: List<Val>,
  ) = log(LogLevel.DATA_ERROR, message) {
    values
  }

  /**
   * Example syntax:
   * ```
   *         out.debug(
   *             "FoundNoteBundle",
   *             values = {
   *                 listOf(
   *                     Val(
   *                         JsonUtil.toJson(FoundNoteBundle.serializer(), foundNoteBundle),
   *                         ValType.JSON_USER_SPECIFIC,
   *                     ),
   *                 )
   *             },
   *         )
   * ```
   *
   * Note: do NOT add
   * ```
   *  fun debug(
   *         message: String,
   *         vararg values: Val,
   *     )
   * ```
   * Function to make sure we encourage the usage of the lambda wrapped
   * version as the lambda wrapped version does not incur the penalty of
   * serializing values (eg. toString) if the log level is not enabled.
   * */
  suspend fun debug(
    message: String,
    values: () -> List<Val>,
  ) = log(LogLevel.DEBUG, message, values)

  /**
   * This should be rarely used but at times we do need debug statement that doesn't have
   * values mainly when dealing with timing troubleshooting.
   * */
  suspend fun debugWithoutValues(message: String) = log(LogLevel.DEBUG, message)

  suspend fun trace(
    message: String,
    values: () -> List<Val>,
  ) = log(LogLevel.TRACE, message, values)

  suspend fun functionMarker(functionName: String) =
    log(
      LogLevel.DEBUG,
      "function_marker",
      Val(functionName, ValType.FUNCTION_MARKER),
    )
}

/** Null-Object Pattern.
 *
 *  If you need to respect out consumers look at [AlmostDevNullOut]*/
class NoOpOut : Out {
  override suspend fun log(outInput: OutInput) {
  }

  override suspend fun log(
    logLevel: LogLevel,
    message: String,
    vararg values: Val,
  ) {
    // NoOp
  }

  override suspend fun log(
    logLevel: LogLevel,
    message: String,
    values: () -> List<Val>,
  ) {
    // NoOp
  }

  override suspend fun log(
    logLevel: LogLevel,
    message: String,
    valueProviders: Map<LogLevel, () -> List<Val>>,
  ) {
    // NoOp
  }

  companion object
}

fun Throwable.toOutInput(message: String): OutInput =
  OutInput(
    this.getLogLevel(),
    message,
    values = listOf(this.toVal()),
  )
