package com.asgard.core.out.impl.consumers

import com.asgard.core.out.LogLevel
import com.asgard.core.out.OutConsumer
import com.asgard.core.out.data.OutDataLine
import com.asgard.core.out.impl.console.impl.ColorizedConsoleOutUtil
import com.asgard.core.out.sink.core.file.ExtraOutOptions

class ConsoleConsumer(
  private val extraOutOptions: ExtraOutOptions,
) : OutConsumer {
  val colorizedOut = ColorizedConsoleOutUtil()

  override suspend fun consume(outDataLine: OutDataLine) {
    processExtraOutputOptions(
      outDataLine.toJson(),
      outDataLine.logLevel,
    )
  }

  private fun processExtraOutputOptions(
    logLine: String,
    logLevel: LogLevel,
  ) {
    // This is added for optional extra visibility during development. So that
    // when we run thorg-server in the console or in intellij we can see output
    // without tailing the file.
    when (extraOutOptions) {
      ExtraOutOptions.OUTPUT_EVERYTHING_TO_STDOUT -> {
        consoleOutColorized(logLine, logLevel)
      }

      ExtraOutOptions.OUTPUT_INFO_HIGHLIGHT_AND_ABOVE_TO_STDOUT -> {
        if (logLevel.logLevelNumValue >= LogLevel.INFO_HIGHLIGHT.logLevelNumValue) {
          consoleOutColorized(logLine, logLevel)
        }
      }

      ExtraOutOptions.NONE -> {
        // do nothing extra
      }
    }
  }

  private fun consoleOutColorized(
    logLine: String,
    logLevel: LogLevel,
  ) {
    colorizedOut.consoleOutColorized(logLine, logLevel)
  }
}
