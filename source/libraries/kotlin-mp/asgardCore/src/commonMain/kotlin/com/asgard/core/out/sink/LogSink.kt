package com.asgard.core.out.sink

import com.asgard.core.lifecycle.AsgardCloseable
import com.asgard.core.out.data.OutDataLine

interface LogSink : AsgardCloseable {
  suspend fun logImpl(outDataLine: OutDataLine)

  // Default implementation, that should be overridden, in first class log sinks.
  suspend fun logImpl(lines: List<OutDataLine>) {
    lines.forEach { logImpl(it) }
  }
}
