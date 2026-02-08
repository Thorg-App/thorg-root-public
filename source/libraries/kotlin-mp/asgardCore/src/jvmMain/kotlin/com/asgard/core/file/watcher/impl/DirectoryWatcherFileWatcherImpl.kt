package com.asgard.core.file.watcher.impl

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.annotation.ThreadSafe
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.file.Directory
import com.asgard.core.file.file
import com.asgard.core.file.impl.filePath
import com.asgard.core.file.watcher.FileWatcher
import com.asgard.core.file.watcher.FileWatcherEvent
import com.asgard.core.file.watcher.FileWatcherEventType
import com.asgard.core.file.watcher.InotifyUserLimitExceededException
import com.asgard.core.out.Out
import com.asgard.core.out.OutFactory
import com.asgard.core.util.verify
import io.methvin.watcher.DirectoryChangeEvent
import io.methvin.watcher.DirectoryWatcher
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.nio.file.Paths
import java.util.concurrent.CompletableFuture
import kotlin.io.path.absolutePathString

/**
 * Implementation for non-mobile JVM which uses [[io.methvin.watcher.DirectoryWatcher]].
 *
 * Related notes:
 * - [Directory Watcher](thorg://notes/7qhk23wq2k6wkehzvjvakm2)
 * - [kfswatch](thorg://notes/rta01bjfi52kftlv6ejtu98).
 */
@AnchorPoint("anchor_point.pLVMmVhBPuJDcL9uA6BLFCTM.E")
@ThreadSafe("Uses mutex to ensure thread safety.")
class DirectoryWatcherFileWatcherImpl(
  outFactory: OutFactory,
) : FileWatcher {
  private val out = outFactory.getOutForClass(DirectoryWatcherFileWatcherImpl::class)
  private val watchedDirectories = mutableSetOf<Directory>()
  private val logHelper: LogHelper = LogHelper(out, watchedDirectories)

  private var directoryWatcher: DirectoryWatcher? = null
  private var watcherFuture: CompletableFuture<Void>? = null
  private var callback: (suspend (FileWatcherEvent) -> Unit)? = null
  private var isWatching = false

  /**
   * [Mutex is non-reentrant](http://www.glassthought.com/notes/c5yy5tsej0myn5ho37a3t37)
   *
   * Hence, to avoid deadlocks due to non-reentrancy this implementation will follow the
   * convention:
   * - only public method (override) methods are allowed to acquire the lock.
   * - public methods are NOT allowed to call other public methods.
   * - private methods will have 'Impl' suffix.
   *
   * This isn't the most ideal locking solution as we should strive to keep the locked
   * sections as small as possible. However, this is a simple solution that should work
   * quite well for this implementation, as we do not envision a high TPS for the methods
   * of this class as they are more of configuration methods of the file watcher, rather
   * than handling the file watcher events.
   * */
  private val mutex = Mutex()

  /**
   * This implementation is supposed to already support recursive watching */
  override suspend fun addToWatchedDirectories(directories: List<Directory>) {
    mutex.withLock {
      watchedDirectories.addAll(directories)

      restartIfAlreadyRunningImpl()
    }
  }

  override suspend fun removeFromWatchedDirectories(directory: List<Directory>) {
    mutex.withLock {
      watchedDirectories.removeAll(directory.toSet())

      restartIfAlreadyRunningImpl()
    }
  }

  override suspend fun startWatching(
    fileEventCallback: suspend (FileWatcherEvent) -> Unit,
    startedToWatchDirectoriesCallback: (suspend () -> Unit)?,
  ) {
    mutex.withLock {
      verify(watchedDirectories.isNotEmpty(), "There are no directories to watch")

      if (isWatching) {
        stopWatchingImpl()
      }

      startWatchingImpl(fileEventCallback, startedToWatchDirectoriesCallback)
    }
  }

  override suspend fun stopWatching() {
    mutex.withLock {
      stopWatchingImpl()
    }
  }

  private suspend fun stopWatchingImpl() {
    out.info("Stopping file watcher...")
    directoryWatcher?.close()
    directoryWatcher = null

    // This cancel is quite weak at stopping the tasks.
    // The signature with `(boolean mayInterruptIfRunning=true)` is misleading. As
    // when we look at documentation it states:
    // mayInterruptIfRunning – this value has no effect in this implementation because
    //                         interrupts are not used to control processing.
    // Further testing on cancelling does confirm that 'cancel' on CompletableFuture
    // does not work as one would expect. See
    // [Cancellation does NOT work well with CompletableFutures](http://www.glassthought.com/notes/u7ox6ra9bc6qdn3zoh7plfm)
    //
    // However, we will call it for the sake of it, while mostly relying on
    // `directoryWatcher?.close()` do the actual stopping.
    watcherFuture?.cancel(true)

    if (isWatching) {
      // If we weren't watching then we shouldn't be decrementing either as that
      // will allow us to go into -1 territory.
      ActiveDirectoryWatcherCounter.decrement()
    }

    isWatching = false
  }

  private suspend fun DirectoryWatcherFileWatcherImpl.restartIfAlreadyRunningImpl() {
    if (isWatching) {
      // If we are already watching and adding to new directories, we need to restart the watcher.
      // If we have not started watching yet, we will start watching when the user calls `startWatching`.
      startWatching(this.callback!!, null)
    }
  }

  private suspend fun startWatchingImpl(
    fileEventCallback: suspend (FileWatcherEvent) -> Unit,
    startedToWatchDirectoriesCallback: (suspend () -> Unit)?,
  ) {
    logHelper.logStartingToWatch()

    // We need to keep the callback as a field in case we want to restart the watcher.
    this.callback = fileEventCallback

    directoryWatcher = buildDirectoryWatcher()

    watcherFuture = directoryWatcher!!.watchAsync()
    isWatching = true
    startedToWatchDirectoriesCallback?.invoke()

    logHelper.logStartedToWatch()
    ActiveDirectoryWatcherCounter.increment()
  }

  private fun buildDirectoryWatcher(): DirectoryWatcher? {
    val newDirectoryWatcher =
      try {
        DirectoryWatcher
          .builder()
          .paths(watchedDirectories.map { Paths.get(it.absoluteNormalizedPathStr) })
          .listener { event ->
            val thisCallback = this.callback!!

            runBlocking {
              val fileWatcherEvent = mapDirectoryChangeEventImpl(event)
              thisCallback.invoke(fileWatcherEvent)
            }
          }
          // Disabling file hashing will considerably speed up the start-up time
          // (order of magnitude speed up for larger workspaces). Current understanding is that
          // disabling file hashing increases the chance of duplicate events.
          //
          // Related note:
          // [Directory Watcher has Slow Startup or has duplicate events](thorg://notes/eaknzbn8hyvmzkxk4uy8tvj)
          //
          // Prior to disabling file hashing we have added additional tests to make sure
          // our note state updater is ready for potential duplicate events
          // ([merge-request](https://gitlab.com/thorg/thorg-root/-/merge_requests/721))
          .fileHashing(false)
          .build()
      } catch (e: java.io.IOException) {
        if (e.message?.contains("User limit of inotify instances reached or too many open files") == true) {
          throw InotifyUserLimitExceededException(e)
        }
        throw e
      }

    verify(
      newDirectoryWatcher != null,
      "Directory watcher is null post initialization",
    )

    return newDirectoryWatcher
  }

  private suspend fun mapDirectoryChangeEventImpl(event: DirectoryChangeEvent): FileWatcherEvent {
    val eventType =
      when (event.eventType()) {
        DirectoryChangeEvent.EventType.CREATE -> FileWatcherEventType.FileCreated
        DirectoryChangeEvent.EventType.MODIFY -> FileWatcherEventType.FileModified
        DirectoryChangeEvent.EventType.DELETE -> FileWatcherEventType.FileDeleted
        DirectoryChangeEvent.EventType.OVERFLOW -> mapOverflowEventType(event)
        null -> mapUnknownEventType(event)
      }
    val filePath = filePath(event.path().toString())

    return FileWatcherEvent(eventType = eventType, filePath = filePath)
  }

  private suspend fun mapUnknownEventType(event: DirectoryChangeEvent): FileWatcherEventType {
    out.warn("FileChanges: An unknown event type occurred.")

    return if (file(event.path().absolutePathString()).exists()) {
      FileWatcherEventType.UnknownFilePresent
    } else {
      FileWatcherEventType.UnknownFileAbsent
    }
  }

  private suspend fun mapOverflowEventType(event: DirectoryChangeEvent): FileWatcherEventType {
    out.warn("FileChanges: An overflow occurred; some file change events were lost.")

    return if (file(event.path().absolutePathString()).exists()) {
      FileWatcherEventType.OverflowOccurredFileChangeEventsWereLostFilePresent
    } else {
      FileWatcherEventType.OverflowOccurredFileChangeEventsWereLostFileAbsent
    }
  }
}

/** Class to push out verbose log methods out of our main implementation class,
 *  so that it's easier to focus on logical implementation code without
 *  having to mentally filter verbose log methods. (While still being able to
 *  have log nice log statements for operations). */
private class LogHelper(
  val out: Out,
  val watchedDirectories: Set<Directory>,
) {
  suspend fun logStartedToWatch() {
    out.info("Started to watch directories (we are now watching directories)...") {
      watchedDirectories.map {
        Val(it, ValType.DIRECTORY)
      }
    }
  }

  suspend fun logStartingToWatch() {
    out.info("Starting to watch directories (we are NOT yet watching them)...") {
      watchedDirectories.map {
        Val(it, ValType.DIRECTORY)
      }
    }
  }
}
