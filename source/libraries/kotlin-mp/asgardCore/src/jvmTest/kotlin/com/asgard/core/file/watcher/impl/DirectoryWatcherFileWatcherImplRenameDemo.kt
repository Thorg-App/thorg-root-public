package com.asgard.core.file.watcher.impl

import com.asgard.core.file.Directory
import com.asgard.core.file.directory
import com.asgard.core.file.toJavaFile
import com.asgard.core.file.watcher.addNewDirectoriesAndStartWatching
import com.asgard.core.testTools.out.CommonTestFactory
import com.asgard.core.threading.coordination.CountingLatch
import kotlinx.coroutines.delay
import java.nio.file.Files

private val outFactory = CommonTestFactory.outFactory()
private val out = outFactory.getOutForClass(DirectoryWatcherFileWatcherImplDemo::class)

suspend fun main(args: Array<String>) {
  val directoryWatcher = DirectoryWatcherFileWatcherImpl(outFactory)

  val dir = recreateDemoDirectory()

  // We will use the latch to synchronize,  such that we wait for any changes
  // until the previous one is processed.
  val latch = CountingLatch()

  directoryWatcher.addNewDirectoriesAndStartWatching(
    directory = arrayOf(dir),
    callback = { event ->

      out.info("Received event: $event")

      latch.decrement()
    },
  )

  val targetFile = dir.resolve("file")
  targetFile.writeText("hi")
  delay(500)
  println("File created. Renaming the file")

  Files.move(
    targetFile.toJavaFile().toPath(),
    targetFile.toJavaFile().toPath().resolveSibling("file-renamed"),
  )

  delay(100)
}

private fun recreateDemoDirectory(): Directory {
  val dir = directory("/tmp/directoryWatcher__demo_watched_dir")
  dir.deleteRecursively()
  dir.mkdirs()
  return dir
}
