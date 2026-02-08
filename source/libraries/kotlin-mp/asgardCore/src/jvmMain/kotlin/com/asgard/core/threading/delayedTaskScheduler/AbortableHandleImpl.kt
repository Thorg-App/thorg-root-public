package com.asgard.core.threading.delayedTaskScheduler

import com.asgard.core.context.RequestId
import com.asgard.core.data.value.Val
import com.asgard.core.out.OutFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CompletionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.DisposableHandle
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.util.concurrent.ScheduledExecutorService
import java.util.concurrent.ScheduledFuture
import java.util.concurrent.TimeUnit
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

class AbortableHandleImpl private constructor(
  private val task: suspend () -> Unit,
  private val delayMillis: Long,
  private val executor: ScheduledExecutorService,
  private val coroutineScope: CoroutineScope,
  private val outFactory: OutFactory,
  private val requestId: RequestId?,
) : AbortableHandle {
  private val out = outFactory.getOutForClass(AbortableHandleImpl::class)

  override val delayPriorToExecution: Duration get() = delayMillis.milliseconds

  /** Tracks whether the task has been aborted */
  @Volatile
  private var aborted = false

  // The scheduled future from the executor
  private var scheduledFuture: ScheduledFuture<*>? = null

  // The coroutine job that runs the actual task
  private var job: Job? = null

  // Deferred for awaiting completion
  val completionDeferred = CompletableDeferred<Unit>()

  override fun invokeOnCompletion(handler: CompletionHandler): DisposableHandle = completionDeferred.invokeOnCompletion(handler)

  private fun scheduleTask() {
    if (delayMillis > 0) {
      scheduledFuture =
        executor.schedule(
          Runnable(runnableToOnSchedule()),
          delayMillis,
          TimeUnit.MILLISECONDS,
        )
    } else {
      // IF delay is zero or negative, run immediately.
      runnableToOnSchedule().invoke()
    }
  }

  private fun runnableToOnSchedule(): () -> Unit =
    {
      if (!aborted) {
        // Launch coroutine in topScope when scheduler expires
        this.job = launchCoroutine()
      } else {
        // Task was aborted before it could start
        completionDeferred.complete(Unit)
      }
    }

  private fun launchCoroutine(): Job {
    return coroutineScope.launch(requestId ?: EmptyCoroutineContext) {
      if (aborted) {
        // If aborted while waiting to launch, just complete.
        completionDeferred.complete(Unit)
        return@launch
      }

      try {
        task()

        completionDeferred.complete(Unit)
      } catch (e: CancellationException) {
        out.debug("delayed-scheduled-task-was-cancelled") {
          listOf(
            Val(e),
          )
        }

        // Task was cancelled - this is expected behavior
        completionDeferred.completeExceptionally(e)

        throw e
      } catch (e: Exception) {
        // Log error using structured logging
        out.error("delayed-scheduled-task-failed", Val(e))

        completionDeferred.completeExceptionally(e)
      }
    }
  }

  override val isCompleted: Boolean
    get() = completionDeferred.isCompleted

  override fun abort() {
    // If already aborted, return the previous result
    if (aborted) {
      return
    }

    // Mark as aborted
    aborted = true

    // Cancel the scheduled future
    scheduledFuture?.cancel(false)

    // If the job started in the race window, of us aborting it and it starting,
    // we can try to cancel the job as well. This way if the job itself has
    // cancellation cooperation prior to important work, it can appropriately respond.
    job?.cancel()

    // Complete the deferred if not already completed
    //
    // Note: "Subsequent invocations of .complete(Unit) function have no effect and
    // always produce false."
    completionDeferred.complete(Unit)

    return
  }

  override suspend fun _protectedAwait() {
    completionDeferred.await()

    if (aborted) {
      throw CancellationException("Task was aborted")
    }
  }

  companion object {
    suspend fun createAndSchedule(
      task: suspend () -> Unit,
      delayMillis: Long,
      requestId: RequestId?,
      executor: ScheduledExecutorService,
      coroutineScope: CoroutineScope,
      outFactory: OutFactory,
    ): AbortableHandle {
      val handle =
        AbortableHandleImpl(
          task = task,
          delayMillis = delayMillis,
          requestId = requestId,
          executor = executor,
          coroutineScope = coroutineScope,
          outFactory = outFactory,
        )

      handle.scheduleTask()

      return handle
    }
  }
}
