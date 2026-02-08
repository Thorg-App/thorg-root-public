package com.asgard.core.file.watcher.impl

import kotlinx.atomicfu.atomic

/**
 * Class created from suspicion that directory watchers are not being closed correctly in tests.
 *
 * This class has responsibility of keeping count of how many DirectoryWatcherFileWatcherImpl are currently watching directories.
 *  */
class ActiveDirectoryWatcherCounter {
  companion object {
    private val activeCount = atomic(0)

    fun increment() {
      activeCount.incrementAndGet()
    }

    fun decrement() {
      activeCount.decrementAndGet()
    }

    fun getActiveCount(): Int = activeCount.value
  }
}
