package com.asgard.core.threading.delayedTaskScheduler

import com.asgard.core.context.getCurrentRequestId
import com.asgard.core.out.OutFactory
import com.google.common.util.concurrent.ThreadFactoryBuilder
import kotlinx.coroutines.CoroutineScope
import java.util.*
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledExecutorService
import java.util.concurrent.TimeUnit

/**
 * JVM implementation of [DelayedTaskScheduler] using ScheduledExecutorService
 * for precise timing and Kotlin coroutines for task execution.
 *
 * @param coroutineScope coroutine scope for launching scheduled tasks
 * @param outFactory Factory for obtaining structured logging interface
 * @param threadPoolSize Number of threads in the scheduler thread pool (default: 2)
 */
class DelayedTaskSchedulerJvm(
  private val coroutineScope: CoroutineScope,
  private val outFactory: OutFactory,
  threadPoolSize: Int = 2,
) : DelayedTaskScheduler {
  private val out = outFactory.getOutForClass(DelayedTaskSchedulerJvm::class)
  private val executor: ScheduledExecutorService =
    Executors.newScheduledThreadPool(
      threadPoolSize,
      ThreadFactoryBuilder()
        .setNameFormat("delayed-scheduler-thread-%d")
        .build(),
    )

  // Track active handles for cleanup during close
  val activeHandles = Collections.synchronizedSet(mutableSetOf<AbortableHandle>())

  override suspend fun schedule(
    delayMillis: Long,
    task: suspend () -> Unit,
  ): AbortableHandle {
    // At this point we still have access to getCurrentRequestId()
    val handle =
      AbortableHandleImpl.createAndSchedule(
        task,
        delayMillis,
        getCurrentRequestId(),
        executor,
        coroutineScope,
        outFactory,
      )

    activeHandles.add(handle)

    // Remove handle from active set when task completes or is aborted
    handle.invokeOnCompletion {
      activeHandles.remove(handle)
    }

    return handle
  }

  override suspend fun close() {
    // First, abort all scheduled tasks that haven't started
    val handlesToAbort = activeHandles.toList()

    handlesToAbort.forEach { it.abort() }

    // Shutdown the executor
    executor.shutdown()

    try {
      // Wait for grace period of 100ms for running tasks to complete
      if (!executor.awaitTermination(100, TimeUnit.MILLISECONDS)) {
        // Force shutdown if tasks are still running
        executor.shutdownNow()

        // Wait a bit more for tasks to respond to interruption
        if (!executor.awaitTermination(50, TimeUnit.MILLISECONDS)) {
          out.error(
            "delayed-scheduled-task-failed: Some tasks did not terminate within grace period",
          )
        }
      }
    } catch (e: InterruptedException) {
      Thread.currentThread().interrupt()

      executor.shutdownNow()
    }
  }
}
