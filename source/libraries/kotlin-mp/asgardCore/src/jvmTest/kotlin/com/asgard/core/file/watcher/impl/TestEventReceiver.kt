package com.asgard.core.file.watcher.impl

import com.asgard.core.annotation.ThreadSafe
import com.asgard.core.file.File
import com.asgard.core.file.watcher.FileWatcherEvent
import com.asgard.core.out.OutFactory
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.Duration.Companion.milliseconds

@ThreadSafe("This class is thread safe, as it uses mutex on all public methods.")
class TestEventReceiver(
  outFactory: OutFactory,
) {
  private val out = outFactory.getOutForClass(TestEventReceiver::class)
  private val receivedEvents = mutableListOf<FileWatcherEvent>()
  private val mutex = Mutex()
  private val channel: Channel<FileWatcherEvent> = Channel(capacity = Channel.UNLIMITED)

  companion object {
    val POLL_DELAY_SINGLE_FILE_CHANGE = 50.milliseconds
    val POLL_DELAY_LARGE_BATCH = 300.milliseconds
  }

  suspend fun onFileWatcherEvent(event: FileWatcherEvent) {
    // Channel appeared to work faster than using lock to add to the list.
    // For DirectoryWatcherFileWatcherImplLoadTest the difference was test finished in 4 seconds
    // (with channel) instead of 6 seconds (with lock/add to list) for 10,000 files on M2-pro.
    channel.send(event)
  }

  fun containsEventForFile(file: File): Boolean =
    runBlocking {
      mutex.withLock {
        containsEventForFileImpl(file)
      }
    }

  fun containsEventForFiles(files: List<File>): Boolean =
    runBlocking {
      mutex.withLock {
        files.all {
          containsEventForFileImpl(it)
        }
      }
    }

  /** Clear any received events. */
  suspend fun clear() {
    mutex.withLock {
      receivedEvents.clear()
    }
  }

  suspend fun getReceivedEvents(): List<FileWatcherEvent> {
    mutex.withLock {
      return receivedEvents.toList()
    }
  }

  @OptIn(ExperimentalCoroutinesApi::class)
  private suspend fun containsEventForFileImpl(file: File): Boolean {
    while (!channel.isEmpty) {
      receivedEvents.add(channel.receive())
    }

    return receivedEvents.any {
      it.filePath == file.path
    }
  }
}
