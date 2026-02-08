package com.asgard.core.file.watcher

import com.asgard.core.file.FilePath

data class FileWatcherEvent(
  val eventType: FileWatcherEventType,
  val filePath: FilePath,
)
