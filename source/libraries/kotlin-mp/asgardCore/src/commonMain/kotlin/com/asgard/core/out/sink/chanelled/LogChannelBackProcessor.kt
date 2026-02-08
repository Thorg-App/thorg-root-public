package com.asgard.core.out.sink.chanelled

import com.asgard.core.out.data.OutDataLine
import com.asgard.core.out.sink.LogSink
import com.asgard.core.threading.atomic.AsgardAtomicReference
import com.asgard.core.threading.channels.AwaitableChannel
import com.asgard.core.threading.extensions.catching
import com.asgard.core.threading.scope.LoggingScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch

class LogChannelBackProcessor(
  val backingSink: LogSink,
  val loggingScope: LoggingScope,
  val channel: AwaitableChannel<OutDataLine>,
) {
  private var isStarted = AsgardAtomicReference(false)

  fun start() {
    if (isStarted.value) {
      throw IllegalStateException("LogChannelBackProcessor is already started")
    }
    isStarted.value = true

    loggingScope.launch {
      channel.startConsumingEventsBlocking(
        process = { line ->
          backingSink.logImpl(line)
        },
        onProcessFailure = { line, cause ->
          loggingScope.logBackup.backupLogException(cause)
        },
      )
    }
  }
}
