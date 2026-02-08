package com.asgard.core.out.sink.chanelled

import com.asgard.core.out.data.OutDataLine
import com.asgard.core.out.impl.NoOpOutFactory
import com.asgard.core.out.sink.LogSink
import com.asgard.core.threading.channels.AwaitableChannel
import com.asgard.core.threading.scope.LoggingScope
import kotlinx.coroutines.channels.Channel
import kotlin.time.Duration

class ChanelledSinkFactory(
  private val loggingScope: LoggingScope,
  private val loggingFlushTimeoutOnShutdown: Duration,
) {
  fun getSink(backingLogSink: LogSink): LogSink {
    val channel = AwaitableChannel<OutDataLine>(NoOpOutFactory.INSTANCE)

    val frontEnd = OffloadsToChannelLogSink(channel, loggingFlushTimeoutOnShutdown)

    val backProcessor = LogChannelBackProcessor(backingLogSink, loggingScope, channel)
    backProcessor.start()

    return frontEnd
  }
}
