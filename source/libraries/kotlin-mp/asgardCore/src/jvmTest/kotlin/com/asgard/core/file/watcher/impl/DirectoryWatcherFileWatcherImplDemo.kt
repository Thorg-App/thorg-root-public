package com.asgard.core.file.watcher.impl

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.file.Directory
import com.asgard.core.file.directory
import com.asgard.core.file.watcher.addNewDirectoriesAndStartWatching
import com.asgard.core.testTools.out.CommonTestFactory
import com.asgard.core.threading.coordination.CountingLatch
import com.asgard.core.util.time.Stopwatch
import kotlinx.coroutines.delay

class DirectoryWatcherFileWatcherImplDemo

private val outFactory = CommonTestFactory.outFactory()
private val out = outFactory.getOutForClass(DirectoryWatcherFileWatcherImplDemo::class)

/**
 * This demo shows that file write to a non-existent file triggers 2 events
 * FileCreate & FileModify back to back. */
@AnchorPoint("anchor_point.TtuxV697cEusA8ldMvvLSWKz")
suspend fun main(args: Array<String>) {
  val directoryWatcher = DirectoryWatcherFileWatcherImpl(outFactory)

  val dir = recreateDemoDirectory()

  // We will use the latch to synchronize,  such that we wait for any changes
  // until the previous one is processed.
  val latch = CountingLatch()

  // We will use the stopwatch to measure the time it takes to receive event update
  // after the file CREATE/MODIFY event is triggered
  val stopWatch = Stopwatch()

  directoryWatcher.addNewDirectoriesAndStartWatching(
    directory = arrayOf(dir),
    callback = { event ->
      stopWatch.stop()

      out.info("Received event: $event, took: ${stopWatch.elapsed()}")

      stopWatch.reset()
      latch.decrement()
    },
  )

  val targetFile = dir.resolve("file.txt")
  val howManyIterations = 10
  for (i in 1..howManyIterations) {
    latch.awaitZeroedOut()

    stopWatch.start()
    targetFile.writeText("content-$i")

    latch.increment()
  }

  delay(100)
}

private fun recreateDemoDirectory(): Directory {
  val dir = directory("/tmp/directoryWatcher__demo_watched_dir")
  dir.deleteRecursively()
  dir.mkdirs()
  return dir
}
