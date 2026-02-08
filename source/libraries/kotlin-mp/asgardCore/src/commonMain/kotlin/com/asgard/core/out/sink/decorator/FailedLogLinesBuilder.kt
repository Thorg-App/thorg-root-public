@file:OptIn(kotlin.time.ExperimentalTime::class)

package com.asgard.core.out.sink.decorator

import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.extensions.toVal
import com.asgard.core.out.LogLevel
import com.asgard.core.out.OutInput
import com.asgard.core.out.data.OutDataLine
import com.asgard.core.out.impl.OutDataLineBuilder
import com.asgard.core.out.impl.OutDataLineBuilderImpl
import com.asgard.core.util.getStackTraceAsString
import kotlin.time.Clock

class FailedLogLinesBuilder(
  private val clock: Clock,
  val outDataLineBuilder: OutDataLineBuilder =
    OutDataLineBuilderImpl(
      clock = clock,
      BackupWrappedLogSink::class,
    ),
) {
  suspend fun buildFailedToLogOutLineAsJsonNoThrow(
    exceptionFromLogSink: Exception,
    outDataLine: OutDataLine,
  ): String {
    try {
      val failedOutLine =
        outDataLineBuilder.buildOutDataLine(
          OutInput(
            LogLevel.ERROR,
            "Failed to log line.",
            listOf(
              exceptionFromLogSink.toVal(),
              Val(outDataLine, ValType.OUT_DATA_LINE, "original-out-data-line-that-we-failed-to-log"),
            ),
            source = OutInput.Companion.LogSource.LOCAL_PROCESS,
          ),
        )

      return failedOutLine.toJson()
    } catch (exc: Exception) {
      // We tried our best to serialize the failed outline, but it failed.
      // Let's just return a simple string with the exception message.
      val stackTraceLogSinkFailure = formatStackTrace(exceptionFromLogSink)
      val stackTraceFailedToSerialize = formatStackTrace(exc)

      return "Things are not good. We tried to log and failed to sink. Then we tried to go to backup file, to log a message about failed sink and we failed to serialize information about failed out line. So we cannot even give ourselves the proper failed out line at this point. Let's give ourselves something to work with. Here is the stack trace from the exception which failed log sink: $stackTraceLogSinkFailure. Here is the stack trace of failure to serialize: $stackTraceFailedToSerialize. I hope this helps future us, but sympathies from past us that this isn't the place we want to be at."
    }
  }

  private fun formatStackTrace(exceptionFromLogSink: Exception): String =
    "BEGIN_STACK_TRACE " +
      getStackTraceAsString(
        exceptionFromLogSink,
      ) + " END_STACK_TRACE"
}
