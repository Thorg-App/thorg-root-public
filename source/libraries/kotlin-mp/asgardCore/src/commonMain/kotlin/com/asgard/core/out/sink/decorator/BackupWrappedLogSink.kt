package com.asgard.core.out.sink.decorator

import com.asgard.core.out.data.OutDataLine
import com.asgard.core.out.impl.backup.logBackup.LogBackup
import com.asgard.core.out.sink.LogSink

class BackupWrappedLogSink(
  private val backingSink: LogSink,
  private val backupSink: LogSink,
  private val finalLogBackup: LogBackup,
) : LogSink {
  override suspend fun logImpl(outDataLine: OutDataLine) {
    try {
      this.backingSink.logImpl(outDataLine)
    } catch (e: Exception) {
      try {
        this.backupSink.logImpl(outDataLine)
      } catch (e: Exception) {
        // Only log exception information, not the original log data.
        val contextMessage =
          "BackingSink and backup sink failed while processing OutDataLine from class=[${outDataLine.clazz}]"
        finalLogBackup.backupLogException(e, contextMessage)
      }
    }
  }

  override suspend fun close() {
    backingSink.close()
  }
}
