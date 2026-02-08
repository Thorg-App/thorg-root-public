package com.asgard.core.threading.delayedTaskScheduler

import com.asgard.core.lifecycle.AsgardCloseable
import com.asgard.core.threading.awaitable.Awaitable
import kotlinx.coroutines.CompletionHandler
import kotlinx.coroutines.DisposableHandle
import kotlin.time.Duration

/**
 * A scheduler for delayed task execution with precise timing requirements.
 *
 * This interface provides the ability to schedule one-time delayed tasks
 * with cancellation support before execution begins.
 */
interface DelayedTaskScheduler : AsgardCloseable {
  /**
   * Schedules a task to be executed after the specified delay.
   *
   * @param delay The duration to wait before executing the task
   * @param task The suspending function to execute when the delay expires
   * @return An AbortableHandle that can be used to abort the task before it starts
   */
  suspend fun schedule(
    delay: Duration,
    task: suspend () -> Unit,
  ): AbortableHandle = schedule(delay.inWholeMilliseconds, task)

  suspend fun schedule(
    delayMillis: Long,
    task: suspend () -> Unit,
  ): AbortableHandle
}

/**
 * Handle for controlling a scheduled task before and during execution.
 *
 */
interface AbortableHandle : Awaitable {
  /** Returns true if the task has completed (successfully, or exceptionally/failed)
   *
   *  Returns false if the task has NOT completed yet. */
  val isCompleted: Boolean

  val delayPriorToExecution: Duration

  /**
   * Attempts to abort the scheduled task before it starts execution.
   *
   * ## Notes
   * - if the task has already started, abort could have no effect.
   * - if you aborted the task and call [await], cancellation exception will
   *   be thrown to you.
   */
  fun abort(): Unit

  companion object {
    fun couldStillRunOrIsRunning(abortableHandle: AbortableHandle?): Boolean {
      if (abortableHandle == null) {
        return false
      }

      return !abortableHandle.isCompleted
    }
  }

  fun invokeOnCompletion(handler: CompletionHandler): DisposableHandle
}
