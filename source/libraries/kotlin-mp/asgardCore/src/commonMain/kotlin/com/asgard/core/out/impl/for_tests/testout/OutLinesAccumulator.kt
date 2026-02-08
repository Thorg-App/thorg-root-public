package com.asgard.core.out.impl.for_tests.testout

import com.asgard.core.annotation.ThreadSafe
import com.asgard.core.out.OutConsumer
import com.asgard.core.out.data.OutDataLine
import com.asgard.core.threading.collections.MutableSynchronizedList

@ThreadSafe
class OutLinesAccumulator : OutConsumer {
  private val _lines = MutableSynchronizedList<OutDataLine>()

  // Copy of the list to prevent modification
  suspend fun lines() = _lines.toList()

  override suspend fun consume(outDataLine: OutDataLine) {
    _lines.add(outDataLine)
  }

  suspend fun clear() {
    _lines.clear()
  }
}
