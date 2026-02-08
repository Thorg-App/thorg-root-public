package com.asgard.core.file.watcher

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.coroutines.DispatcherProvider
import com.asgard.core.file.Directory
import com.asgard.core.lifecycle.AsgardCloseable
import com.asgard.core.out.OutFactory
import com.asgard.core.platform.AppRuntime

/**
 * [FileWatcher](thorg://notes/xjio9fhe90kkvvuhv4e0j5h)
 *
 * Executes a callback when a file in a directory is changed.
 *
 * Hoping to implement using https://github.com/irgaly/kfswatch, which is supposedly KMP-compatible.
 */
@AnchorPoint("anchor_point.BLJjmhrgIUpPXk7NJNm6rdTa")
interface FileWatcher : AsgardCloseable {
  /**
   * Note: at this time we have some implementations inconsistency on this method where
   * 'kfswatch' implementation does NOT support recursive directory watching. While
   * 'DirectoryWatcher' implementation does support recursive directory watching.
   * This is most relevant when we get to feature:
   * [Support Nested Directories](thorg://notes/d2mva0ipczbthxvc740u573)
   * */
  suspend fun addToWatchedDirectories(directories: List<Directory>)

  /**
   * @param fileEventCallback the callback method that will be called per file that was changed.
   * @param startedToWatchDirectoriesCallback the callback method that will be called when the
   *        watcher has finished its processing to start to watch the directories. So when this
   *        callback is called the watcher is expected to already be watching directories. Hence,
   *        the name "started" rather than "starting".
   * */
  suspend fun startWatching(
    fileEventCallback: suspend (FileWatcherEvent) -> Unit,
    startedToWatchDirectoriesCallback: (suspend () -> Unit)?,
  )

  suspend fun stopWatching()

  suspend fun removeFromWatchedDirectories(directory: List<Directory>)

  override suspend fun close() {
    stopWatching()
  }
}

suspend fun FileWatcher.addNewDirectoriesAndStartWatching(
  vararg directory: Directory,
  callback: suspend (FileWatcherEvent) -> Unit,
) {
  addToWatchedDirectories(listOf(*directory))
  startWatching(callback, null)
}

expect fun createFileWatcher(
  outFactory: OutFactory,
  dispatcherProvider: DispatcherProvider,
  appRuntime: AppRuntime,
): FileWatcher
