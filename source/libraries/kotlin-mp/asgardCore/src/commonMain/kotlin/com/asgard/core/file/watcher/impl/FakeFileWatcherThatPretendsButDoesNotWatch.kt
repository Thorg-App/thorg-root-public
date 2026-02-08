package com.asgard.core.file.watcher.impl

import com.asgard.core.file.Directory
import com.asgard.core.file.watcher.FileWatcher
import com.asgard.core.file.watcher.FileWatcherEvent

class FakeFileWatcherThatPretendsButDoesNotWatch : FileWatcher {
  override suspend fun addToWatchedDirectories(directories: List<Directory>) {
    // I am pretending, so I am not going to add your directory anywhere.
  }

  override suspend fun startWatching(
    fileEventCallback: suspend (FileWatcherEvent) -> Unit,
    startedToWatchDirectoriesCallback: (suspend () -> Unit)?,
  ) {
    // I pretend to watch, so I send started to watch signal right away, even though
    // I am not really watching just pretending.
    startedToWatchDirectoriesCallback?.invoke()
  }

  override suspend fun stopWatching() {
    // I wasn't really watching so there is nothing for me to do here.
  }

  override suspend fun removeFromWatchedDirectories(directory: List<Directory>) {
    // I wasn't really watching so there is nothing for me to do here.
  }
}
