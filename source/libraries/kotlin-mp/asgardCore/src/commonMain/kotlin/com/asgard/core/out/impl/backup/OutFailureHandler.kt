@file:OptIn(kotlin.time.ExperimentalTime::class)

package com.asgard.core.out.impl.backup

import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.extensions.toVal
import com.asgard.core.out.LogLevel
import com.asgard.core.out.OutConsumer
import com.asgard.core.out.OutInput
import com.asgard.core.out.data.OutDataLine
import com.asgard.core.out.impl.OutDataLineBuilder
import com.asgard.core.out.impl.OutDataLineBuilderImpl
import com.asgard.core.out.impl.backup.logBackup.LogBackup
import com.asgard.core.out.sink.LogSink
import kotlin.time.Clock

/** Failure handling logic for [com.asgard.core.out.impl.OutGeneral] */
class OutFailureHandler(
  private val logSink: LogSink,
  private val clock: Clock,
  val outDataLineBuilder: OutDataLineBuilder =
    OutDataLineBuilderImpl(
      clock = clock,
      OutFailureHandler::class,
    ),
  private val logBackup: LogBackup,
) {
  /**
   * IF this function is called we are in the following situation:
   * - Out consumer failed.
   * - Log sink could be operational.
   *
   * At this point so let's first  try to let our log sink know that out
   * consumer failed, but take into account that log sink could fail.
   * Hence, we need to wrap the log sink in a try catch itself.*/
  suspend fun failureToToFeedOutDataLineToOutConsumer(
    consumer: OutConsumer,
    outDataLine: OutDataLine,
    exc: Exception,
  ) {
    try {
      val outDataLineOfFailure =
        outDataLineBuilder.buildOutDataLine(
          OutInput(
            LogLevel.ERROR,
            "Out consumer failed to consume log line.",
            listOf(
              Val(consumer::class, ValType.CLASS, "class-of-consumer-that-failed"),
              Val(outDataLine, ValType.OUT_DATA_LINE, "out-data-line-it-failed-to-consume"),
              exc.toVal(),
            ),
            source = OutInput.Companion.LogSource.LOCAL_PROCESS,
          ),
        )

      logSink.logImpl(outDataLineOfFailure)
    } catch (e: Exception) {
      this.failureToToProcessOutDataLineOnLogSink(outDataLine, e)
    }
  }

  /**
   * IF this function is called:
   * - Log sink failed.
   *
   * Given that our production ready implementation log sink are envisioned NOT to log
   * directly to file system, and even if they do, file system write rarely is fixed
   * with a short retry to the same file. Hence, we will aim to go into backup strategy
   * for such examples.
   *
   * NOTE: We only log exception information, not the original log data, to avoid
   * leaking sensitive information to less secure locations like /tmp.
   *  */
  suspend fun failureToToProcessOutDataLineOnLogSink(
    outDataLine: OutDataLine,
    exceptionFromLogSink: Exception,
  ) {
    // Only log the exception information, not the original data
    val contextMessage = "LogSink failed while processing OutDataLine from class=[${outDataLine.clazz}]"
    logBackup.backupLogException(exceptionFromLogSink, contextMessage)
  }
}
