package com.asgard.core.out.sink.core.console

import com.asgard.core.out.data.OutDataLine
import com.asgard.core.out.impl.printlnToErrorOut
import com.asgard.core.out.sink.LogSink
import com.asgard.core.out.sink.core.console.util.ConsoleOutUtils

/**
 * A console out that writes to the error stream.
 *
 * [Standard Output (stdout) and Standard Error (stderr)](http://www.glassthought.com/notes/muzho4kwafc07paodv72knn) */
class LogSinkSTDERR : LogSink {
  override suspend fun logImpl(outDataLine: OutDataLine) {
    printlnToErrorOut(ConsoleOutUtils.formatMessageAsJson(outDataLine))
  }

  override suspend fun close() {
  }
}
