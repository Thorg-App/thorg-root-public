package com.asgard.core.out.impl.console.impl

import com.asgard.core.out.LogLevel

class ColorizedConsoleOutUtil {
  fun consoleOutColorized(
    logLine: String,
    logLevel: LogLevel,
  ) {
    val color = getColorForLogLevel(logLevel)

    ConsoleOutputUtil.println(logLine, color)
  }

  private fun getColorForLogLevel(logLevel: LogLevel): Color {
    if (logLevel.logLevelNumValue >= LogLevel.ERROR.logLevelNumValue) {
      return Color.RED
    }

    return when (logLevel) {
      LogLevel.TRACE -> Color.DIM
      LogLevel.DEBUG -> Color.DIM
      LogLevel.INFO_CHATTER -> Color.DIM
      LogLevel.INFO_VERBOSE -> Color.DIM
      LogLevel.INFO -> Color.DEFAULT
      LogLevel.INFO_HIGHLIGHT -> Color.BLUE
      LogLevel.WARN -> Color.YELLOW
      LogLevel.ERROR -> Color.RED
      LogLevel.FATAL -> Color.RED
      LogLevel.DATA_ERROR -> Color.BLUE
    }
  }
}
