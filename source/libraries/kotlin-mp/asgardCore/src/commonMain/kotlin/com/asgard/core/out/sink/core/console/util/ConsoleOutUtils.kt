package com.asgard.core.out.sink.core.console.util

import com.asgard.core.CommonMetadata
import com.asgard.core.out.LogLevel
import com.asgard.core.out.data.OutDataLine
import com.asgard.core.out.impl.ANSIColors
import com.asgard.core.out.threadInfoProvider
import com.asgard.core.util.time.currentMillis
import com.asgard.core.util.time.currentTimeLocalTZISO8601

object ConsoleOutUtils {
  private val threadInfoProvider = threadInfoProvider()

  /**
   * Formats log message as colored single-line JSON.
   *
   * Uses existing [OutDataLine.toJson] for JSON structure,
   * and applies ANSI colors based on log level.
   */
  fun formatMessageAsJson(outDataLine: OutDataLine): String {
    val jsonString = outDataLine.toJson()
    val colorCode = getColorForLogLevel(outDataLine.logLevel)
    return "${colorCode}${jsonString}${ANSIColors.RESET}"
  }

  /**
   * Legacy plain string format for backward compatibility.
   *
   * @deprecated Use [formatMessageAsJson] for structured JSON output.
   */
  @Deprecated("Use formatMessageAsJson for JSON output")
  fun formatMessage(outDataLine: OutDataLine): String {
    val builder = StringBuilder()

    appendColor(outDataLine.logLevel, builder)
    val shouldIncludeElapsedTime = true
    val shouldAddThreadInfo = true

    if (shouldIncludeElapsedTime) {
      val elapsedMillis = currentMillis() - CommonMetadata.Companion.appStartTimeMillis
      builder.append("[elapsed=${elapsedMillis}ms]")
    }

    if (shouldAddThreadInfo) {
      builder.append("[${threadInfoProvider.getThreadInfo()}]")
    }

    builder.append("[${outDataLine.clazz}]")
    builder.append("[${outDataLine.logLevel.name}]")
    builder.append("[${currentTimeLocalTZISO8601()}]")

    builder.append(" ${outDataLine.message}")

    if (outDataLine.values.isNotEmpty()) {
      builder.append(" ${StandardOutUtils.formatValues(outDataLine.values)}")
    }

    builder.append(ANSIColors.RESET)

    return builder.toString()
  }

  private fun getColorForLogLevel(logLevel: LogLevel): String =
    when (logLevel) {
      LogLevel.TRACE -> ANSIColors.GRAY
      LogLevel.DEBUG -> ANSIColors.GRAY
      LogLevel.INFO_CHATTER -> ANSIColors.GRAY
      LogLevel.INFO_VERBOSE -> ANSIColors.GRAY
      LogLevel.INFO -> ANSIColors.DEFAULT
      LogLevel.INFO_HIGHLIGHT -> ANSIColors.BLUE
      LogLevel.ERROR -> ANSIColors.RED
      LogLevel.FATAL -> ANSIColors.RED
      LogLevel.WARN -> ANSIColors.ORANGE
      LogLevel.DATA_ERROR -> ANSIColors.YELLOW
    }

  private fun appendColor(
    logLevel: LogLevel,
    builder: StringBuilder,
  ) {
    val color = getColorForLogLevel(logLevel)
    if (color != ANSIColors.DEFAULT) {
      builder.append(color)
    }
  }
}
