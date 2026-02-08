package com.asgard.core.out.sink.chanelled

import com.asgard.core.out.data.OutDataLine
import com.asgard.core.out.sink.LogSink
import com.asgard.core.threading.atomic.AsgardAtomicReference
import com.asgard.core.threading.channels.AwaitableChannel
import kotlinx.coroutines.channels.Channel
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/**
 * This is the front (implementation of [LogSink]) of the channelling log sink
 * implementation. This implementation will offload the processing onto a channel
 * and expect the background processor to read the channel and actually log
 * to the backing sink.
 * */
class OffloadsToChannelLogSink(
  val channel: AwaitableChannel<OutDataLine>,
  val loggingFlushTimeoutOnShutdown: Duration,
) : LogSink {
  private var isClosed = AsgardAtomicReference(false)

  override suspend fun logImpl(outDataLine: OutDataLine) {
    if (!isClosed.value) {
      channel.enqueueEventOntoChannel(outDataLine)
    }
  }

  override suspend fun close() {
    channel.awaitOrFalse(loggingFlushTimeoutOnShutdown)

    isClosed.value = true
  }
}
