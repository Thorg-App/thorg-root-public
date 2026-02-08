package com.benchmark.directoryWatcher

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.file.Directory
import com.asgard.core.file.File
import com.asgard.core.file.watcher.FileWatcherEvent
import com.asgard.core.file.watcher.FileWatcherEventType
import com.asgard.core.file.watcher.impl.DirectoryWatcherFileWatcherImpl
import com.asgard.core.misc.SLA
import com.asgard.core.out.LogLevelProvider
import com.asgard.core.out.OutFactory
import com.asgard.core.out.OutInput
import com.asgard.core.testTools.out.CommonTestFactory // Assuming accessible
import com.asgard.testTools.benchmarker.BenchmarkResult
import com.asgard.testTools.testPathMaker // Assuming accessible
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import java.nio.file.Files
import kotlin.io.path.absolutePathString
import kotlin.time.Duration.Companion.seconds

/** [DirectoryWatcherFileWatcher-reacting-to-file-changes](thorg://notes/q8vkwyf5euii8vh28bzw4ye) */
@AnchorPoint("anchor_point.wTksRg95TY3bxzHF37Y61yUy")
object DirectoryWatcherModificationBenchmark {
  private const val DEFAULT_MEASUREMENT_ITERATIONS = 500 // Number of actual benchmark runs

  // Timeout for waiting for a single file event, based on SLA + buffer
  private val WATCH_EVENT_TIMEOUT = SLA.FileWatcher.DetectionAfterSingleFileChange + 2.seconds

  @JvmStatic
  fun main(args: Array<String>) =
    runBlocking {
      // Attempt to use existing test utilities for OutFactory and PathMaker
      // Fallback to manual setup if these are not available in thorgSandbox's classpath
      val outFactory: OutFactory =
        try {
          CommonTestFactory.outFactory()
        } catch (e: NoClassDefFoundError) {
          println("Warning: CommonTestFactory not found, using basic PrintStreamOutFactory.")
          PrintStreamOutFactory(System.out) // Basic fallback
        }

      val pathMaker =
        try {
          testPathMaker() // testPathMaker is a function returning a path maker instance
        } catch (e: NoClassDefFoundError) {
          println("Warning: testPathMaker not found, using manual path creation.")
          null // Will trigger manual path creation logic
        }

      val tempDir: Directory
      val targetFile: File

      if (pathMaker != null) {
        tempDir = pathMaker.getBrandNewFolderInTmpDir("dw_benchmark_${System.currentTimeMillis()}", mkdirs = true)
        targetFile = tempDir.resolve("benchmark_file.txt")
      } else {
        // Manual path creation using java.nio.file.Files and Asgard wrappers
        val baseTempPath = kotlin.io.path.Path(System.getProperty("java.io.tmpdir"))
        val benchmarkRunId = "dw_bm_manual_${System.currentTimeMillis()}"
        val tempDirPathNio = Files.createDirectory(baseTempPath.resolve(benchmarkRunId))

        tempDir =
          com.asgard.core.file
            .directory(tempDirPathNio.absolutePathString())
        val targetFileNioPath = tempDirPathNio.resolve("benchmark_file.txt")
        Files.writeString(targetFileNioPath, "Initial content for manual setup")
        targetFile =
          com.asgard.core.file
            .file(targetFileNioPath.absolutePathString())
      }
      targetFile.writeText("Initial content for benchmark")

      println("Benchmarking DirectoryWatcherFileWatcherImpl file modification detection.")
      println("Temporary directory: ${tempDir.absoluteNormalizedPathStr}")
      println("Target file: ${targetFile.absoluteNormalizedPathStr}")
      println("Measurement iterations: $DEFAULT_MEASUREMENT_ITERATIONS")
      println("Event timeout per iteration: $WATCH_EVENT_TIMEOUT")

      val watcher = DirectoryWatcherFileWatcherImpl(outFactory)
      val timesNano = mutableListOf<Long>()

      try {
        // Measurement phase
        println("--- Starting measurement phase ---")
        runBenchmarkPhase(
          watcher,
          tempDir,
          targetFile,
          DEFAULT_MEASUREMENT_ITERATIONS,
          isWarmup = false,
          timesNano,
        )
        println("--- Measurement complete ---\n")

        if (timesNano.isNotEmpty()) {
          val result = BenchmarkResult(timesNano.toList(), "DirectoryWatcher File Modification Detection")
          result.printFormattedTable()
        } else {
          println("No successful measurements recorded. Check timeouts or watcher setup.")
        }
      } finally {
        println("\n--- Cleaning up ---")
        try {
          watcher.stopWatching()
          println("Watcher stopped.")
        } catch (e: CancellationException) {
          throw e
        } catch (e: Exception) {
          System.err.println("Error stopping watcher: ${e.message}")
        }

        try {
          // Ensure tempDir.toPath() is valid if using NIO directly for deletion
          val nioPathToDelete = kotlin.io.path.Path(tempDir.absoluteNormalizedPathStr)
          Files
            .walk(nioPathToDelete)
            .sorted(Comparator.reverseOrder())
            .forEach { Files.deleteIfExists(it) }
          println("Cleaned up temporary directory: ${tempDir.absoluteNormalizedPathStr}")
        } catch (e: CancellationException) {
          throw e
        } catch (e: Exception) {
          System.err.println("Error cleaning up temp directory ${tempDir.absoluteNormalizedPathStr}: ${e.message}")
          // e.printStackTrace(System.err) // Uncomment for more detail
        }
      }
    }

  private suspend fun runBenchmarkPhase(
    watcher: DirectoryWatcherFileWatcherImpl,
    watchedDir: Directory,
    targetFile: File,
    iterations: Int,
    isWarmup: Boolean,
    timesNanoCollector: MutableList<Long>, // Only used if not warmup
  ) {
    // Channel to receive the timestamp of when the event was detected by our callback.
    // CONFLATED: if multiple events arrive before one is processed, only the latest is kept.
    val eventReceptionTimeChannel = Channel<Long>(Channel.CONFLATED)

    val callback: suspend (FileWatcherEvent) -> Unit = { event ->
      if (event.filePath.absoluteNormalizedPathStr == targetFile.absoluteNormalizedPathStr &&
        event.eventType == FileWatcherEventType.FileModified
      ) {
        val eventTime = System.nanoTime()
        eventReceptionTimeChannel.trySend(eventTime) // Non-blocking send
      }
    }

    // Ensure the watcher is watching the correct directory with the correct callback.
    // DirectoryWatcherFileWatcherImpl's startWatching handles stopping previous watching if active.
    watcher.addToWatchedDirectories(listOf(watchedDir)) // This might restart with its stored callback
    watcher.startWatching(callback, null) // This ensures our new callback is set and watcher (re)started

    // Wait a brief moment for the watcher to initialize fully after starting.
    // This can be important for the very first event detection.
    delay(500) // 0.5 seconds, adjust as needed

    for (i in 1..iterations) {
      val iterationPrefix = if (isWarmup) "Warm-up Iteration $i/$iterations" else "Measurement Iteration $i/$iterations"
      print("$iterationPrefix: Modifying file... ")

      // Clear any stale event from the channel before triggering a new one
      while (eventReceptionTimeChannel.tryReceive().isSuccess) { // consume any pending
      }

      val modificationTime = System.nanoTime()
      targetFile.writeText("Benchmark content update ${System.nanoTime()} - Iteration $i")

      val eventReceptionTime: Long? =
        try {
          withTimeout(WATCH_EVENT_TIMEOUT) {
            eventReceptionTimeChannel.receive() // Wait for the event callback to send the time
          }
        } catch (e: TimeoutCancellationException) {
          println("Timeout waiting for event.")
          null
        }

      if (eventReceptionTime != null) {
        val duration = eventReceptionTime - modificationTime
        if (duration >= 0) {
          if (!isWarmup) {
            timesNanoCollector.add(duration)
          }
          // Using 1_000_000.0 for double division to get milliseconds
          println("Detected in %.3f ms.".format(duration / 1_000_000.0))
        } else {
          // This can happen if System.nanoTime() wraps or due to timer resolution issues, though rare.
          println("Negative duration detected ($duration ns), skipping this iteration's result.")
        }
      }
      // A small delay between iterations might be useful if the file system or watcher needs time to "settle",
      // or to prevent overwhelming the system on very fast machines.
      // For this benchmark, we are interested in raw speed, so minimal delay is preferred unless issues arise.
      // delay(10) // e.g., 10ms, uncomment if needed
    }
  }
}

// Minimal fallback OutFactory if CommonTestFactory is not available.
// Keep this outside the object or in a separate utility file if preferred.
private class PrintStreamOut(
  private val printStream: java.io.PrintStream,
  private val className: String,
) : com.asgard.core.out.Out {
  override suspend fun log(outInput: OutInput) {
    this.log(
      outInput.logLevel,
      outInput.message,
      *outInput.values.toTypedArray(),
    )
  }

  override suspend fun log(
    logLevel: com.asgard.core.out.LogLevel,
    message: String,
    vararg values: com.asgard.core.data.value.Val,
  ) {
    printStream.println("${logLevel.name} [$className]: $message ${values.joinToString { it.value.toString() }}")
  }

  override suspend fun log(
    logLevel: com.asgard.core.out.LogLevel,
    message: String,
    values: () -> List<com.asgard.core.data.value.Val>,
  ) {
    printStream.println("${logLevel.name} [$className]: $message ${values().joinToString { it.value.toString() }}")
  }

  override suspend fun log(
    logLevel: com.asgard.core.out.LogLevel,
    message: String,
    valueProviders: Map<com.asgard.core.out.LogLevel, () -> List<com.asgard.core.data.value.Val>>,
  ) {
    val allValues = valueProviders.values.flatMap { it() }
    printStream.println("${logLevel.name} [$className]: $message ${allValues.joinToString { it.value.toString() }}")
  }
}

private class PrintStreamOutFactory(
  private val printStream: java.io.PrintStream,
) : com.asgard.core.out.OutFactory {
  override fun getOutForClass(clazz: kotlin.reflect.KClass<*>): com.asgard.core.out.Out =
    PrintStreamOut(printStream, clazz.simpleName ?: "UnknownClass")

  override fun setLogLevelProvider(logLevelProvider: com.asgard.core.out.LogLevelProvider) {
    // No-op for this simple implementation
  }

  override fun getLogLevelProvider(): LogLevelProvider = LogLevelProvider.LOG_ALWAYS

  override suspend fun close() {
    // nothing to do for print stream out factory on close.
  }
}
