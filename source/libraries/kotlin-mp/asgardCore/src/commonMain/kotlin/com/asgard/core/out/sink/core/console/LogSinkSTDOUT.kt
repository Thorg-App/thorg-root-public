package com.asgard.core.out.sink.core.console

import com.asgard.core.out.data.OutDataLine
import com.asgard.core.out.sink.LogSink
import com.asgard.core.out.sink.core.console.util.ConsoleOutUtils

/**
 * Simple implementation of Out just prints to console.
 *
 * @param shouldIncludeElapsedTime if true, will include elapsed time since last log message
 * */
class LogSinkSTDOUT(
  private val shouldAddExtraNewLine: Boolean = Default.SHOULD_ADD_EXTRA_NEW_LINE,
) : LogSink {
  class Default {
    companion object {
      val SHOULD_ADD_EXTRA_NEW_LINE = false
    }
  }

  override suspend fun logImpl(outDataLine: OutDataLine) {
    println(ConsoleOutUtils.formatMessageAsJson(outDataLine))

    if (shouldAddExtraNewLine) {
      println()
    }
  }

  override suspend fun close() {
  }
}
