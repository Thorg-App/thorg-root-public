package com.asgard.core.threading.scope

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.coroutines.DispatcherProvider
import com.asgard.core.out.OutFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlin.coroutines.CoroutineContext

/**
 * [TopCoroutineScope](thorg://notes/f79e7fj2i416pingd56jrdc)
 *
 * Wrapper to make it apparent in signature that a top-level scope is expected
 * instead of just any scope.
 *
 * A top-level scope must:
 * - Have a Job in its context
 * - Not have a parent Job (ensuring it's truly top-level)
 *
 * @throws IllegalArgumentException if the context doesn't contain a Job or if the Job has a parent
 */
@AnchorPoint("ap.f79e7fj2i41")
@OptIn(ExperimentalCoroutinesApi::class)
class TopCoroutineScope private constructor(
  override val coroutineContext: CoroutineContext,
) : CoroutineScope {
  companion object {
    fun default(
      dispatcherProvider: DispatcherProvider,
      outFactory: OutFactory,
    ): TopCoroutineScope {
      val dispatcher = dispatcherProvider.default()

      // [typeOfJob in TopCoroutineScope](thorg://notes/27fh1kjo6f42o8rd9j6xjv7)/ap.27fh1kjo6f
      val topJob = SupervisorJob()

      val exceptionHandler = CoRoutineExceptionHandler(outFactory)

      return TopCoroutineScope(
        // Both
        dispatcher + topJob + exceptionHandler,
      )
    }
  }

  init {
    val job =
      requireNotNull(coroutineContext[Job.Key]) {
        "TopCoroutineScope must have a Job in its context"
      }

    require(job.parent == null) {
      "TopCoroutineScope should not have a parent Job"
    }
  }
}
