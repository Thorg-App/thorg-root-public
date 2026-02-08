package com.asgard.core.threading.parallel

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.threading.parallel.ParallelExecutor.InputAwareResult
import kotlinx.coroutines.*
import kotlin.time.Duration


/**
 * [ParallelExecutor](thorg://notes/peg950txxydkmak5j1yrm6l)
 *
 * Provides functionality to run multiple suspend tasks in parallel
 * and gather their results.
 *
 * Hides coroutine complexity and allow users to easily parallelize long-running tasks
 * (e.g., generating images) in a Kotlin Multiplatform-friendly way.
 */
@AnchorPoint("anchor_point.ip42eC3UbhiWBb7X0eGGiJ8C")
interface ParallelExecutor {
  /**
   * Run given tasks in parallel and return their results.
   *
   * Fail fast behavior: If any task throws an exception, the exception will be
   * propagated to the caller, and other tasks will be cancelled.
   *
   * A timeout must be specified. If the work doesn't complete within [timeout],
   * a [TimeoutCancellationException] will be thrown.
   *
   * @param tasks The list of suspend functions representing the work.
   * @param dispatcher The [CoroutineDispatcher] used for parallel execution.
   * @param timeout The maximum duration to allow for the tasks to run prior to timing out.
   *
   * @return The list of results in the same order as tasks.
   *
   * @throws TimeoutCancellationException if the tasks do not finish before [timeout].
   * @throws CancellationException if this coroutine scope is canceled externally.
   * @throws Throwable the first exception thrown by any of the tasks.
   */
  suspend fun <T> runInParallelRethrowsFirstException(
    tasks: List<suspend () -> T>,
    dispatcher: CoroutineDispatcher,
    timeout: Duration,
  ): List<T>

  /**
   * Run given tasks in parallel and return their results, capturing both success and failure outcomes.
   *
   * Non-fail fast behavior: All tasks are allowed to complete (or fail). If a task throws an
   * exception, it will be captured within a [Result.Failure] for that task's position
   * in the returned list. Other tasks will continue executing.
   *
   * A timeout must be specified. If the overall execution doesn't complete within [totalTimeout],
   * a [TimeoutCancellationException] will be thrown, cancelling any still-running tasks.
   * Completed tasks results (success or failure) up to that point might be returned depending
   * on the cancellation details, but this is not guaranteed.
   *
   * @param tasks The list of suspend functions representing the work.
   * @param dispatcher The [CoroutineDispatcher] used for parallel execution.
   * @param totalTimeout The maximum duration to allow for all tasks to attempt completion prior to timing out.
   *
   * @return A list of [Result<T>] objects, where each element corresponds to the outcome of the
   * task at the same index. [Result.Success] holds the successful result, and
   * [Result.Failure] holds the exception thrown by the task. The order matches the input [tasks].
   *
   * @throws TimeoutCancellationException if the tasks do not collectively finish before [totalTimeout].
   * @throws CancellationException if this coroutine scope is canceled externally.
   */
  suspend fun <T> runInParallel(
    tasks: List<suspend () -> T>,
    dispatcher: CoroutineDispatcher,
    totalTimeout: Duration,
  ): List<Result<T>>

  suspend fun <TIn, TOut> runInParallel(
    functionToParallelize: suspend (TIn) -> TOut,
    inputs: List<TIn>,
    dispatcher: CoroutineDispatcher,
    totalTimeout: Duration,
  ): InputAwareResult<TIn, TOut>

  companion object {
    fun standard(): ParallelExecutor = DefaultParallelExecutor.standard()
  }

  /**
   * Holds the results of parallel execution, partitioned into successes, failures,
   * and cancellations, where each outcome is associated with its original input.
   *
   * @param TIn The type of the input elements.
   * @param TOut The type of the output elements.
   * @param successful A list of successful results, each containing the input and its corresponding output.
   * @param failures A list of failures, each containing the input and the exception that occurred (excluding CancellationExceptions).
   * @param cancellations A list of cancellations, each containing the input and the CancellationException that occurred.
   */
  data class InputAwareResult<TIn, TOut>(
    val successful: List<Success<TIn, TOut>>,
    /**
     * Use [InputAwareResult.unsuccessful] instead of this field that is made
     * private on purpose to avoid missing [cancellations].
     *
     * [InputAwareResult.unsuccessful] combines both [failures] and [cancellations].
     *  */
    private val failures: List<Failure<TIn>>,
    private val cancellations: List<Cancelled<TIn>>, // Added cancellations list
  ) {
    val unsuccessful: List<Unsuccessful<TIn>> by lazy {
      failures + cancellations
    }
    val size: Int = successful.size + failures.size + cancellations.size

    /** Represents a successful execution for a given input. */
    data class Success<TIn, TOut>(
      val input: TIn,
      val output: TOut,
    )

    interface Unsuccessful<TIn> {
      val input: TIn
      val exception: Throwable
    }

    /** Represents a failed execution for a given input (non-cancellation). */
    data class Failure<TIn>(
      override val input: TIn,
      override val exception: Throwable, // This now excludes CancellationException
    ) : Unsuccessful<TIn>

    /** Represents a task cancelled for a given input. */
    data class Cancelled<TIn>(
      // New data class for cancellations
      override val input: TIn,
      override val exception: CancellationException,
    ) : Unsuccessful<TIn>
  }
}

/** Here for navigation purposes. See [ParallelExecutor] */
private interface Threader

/**
 * Default implementation of [ParallelExecutor] that runs tasks in parallel on the given dispatcher
 * and supports timeouts.
 */
class DefaultParallelExecutor : ParallelExecutor {
  override suspend fun <T> runInParallelRethrowsFirstException(
    tasks: List<suspend () -> T>,
    dispatcher: CoroutineDispatcher,
    timeout: Duration,
  ): List<T> =
    withTimeout(timeout) {
      coroutineScope {
        val deferred =
          tasks.map { task ->
            async(dispatcher) {
              task()
            }
          }
        // awaitAll() here propagates the first exception encountered in any task
        deferred.awaitAll()
      }
    }

  override suspend fun <T> runInParallel(
    tasks: List<suspend () -> T>,
    dispatcher: CoroutineDispatcher,
    totalTimeout: Duration,
  ): List<Result<T>> =
    withTimeout(totalTimeout) {
      coroutineScope {
        val deferredResults =
          tasks.map { task ->
            async(dispatcher) {
              // Wrap the execution of the task in runCatching
              // to capture success or failure in a Result.
              runCatching {
                task()
              }
            }
          }
        // awaitAll() on Deferred<Result<T>> will wait for all coroutines to complete
        // and return the list of Results. Exceptions thrown *inside* the runCatching
        // are captured in Result.Failure and won't propagate here.
        deferredResults.awaitAll()
      }
    }

  override suspend fun <TIn, TOut> runInParallel(
    functionToParallelize: suspend (TIn) -> TOut,
    inputs: List<TIn>,
    dispatcher: CoroutineDispatcher,
    totalTimeout: Duration,
  ): ParallelExecutor.InputAwareResult<TIn, TOut> =
    withTimeout(totalTimeout) {
      // coroutineScope ensures structured concurrency: waits for all launched async tasks
      // and propagates cancellation (e.g., from withTimeout) correctly downwards.
      coroutineScope {
        val deferredInputAwareResults =
          inputs.map { input ->
            async(dispatcher) {
              val result = runCatching { functionToParallelize(input) }

              input to result
            }
          }

        val completedResults: List<Pair<TIn, Result<TOut>>> = deferredInputAwareResults.awaitAll()

        val successes = mutableListOf<ParallelExecutor.InputAwareResult.Success<TIn, TOut>>()
        val failures = mutableListOf<ParallelExecutor.InputAwareResult.Failure<TIn>>()
        val cancellations = mutableListOf<ParallelExecutor.InputAwareResult.Cancelled<TIn>>()

        completedResults.forEach { (input, result) ->
          result.fold(
            onSuccess = { output ->
              successes.add(ParallelExecutor.InputAwareResult.Success(input, output))
            },
            onFailure = { exception ->
              // Check the type of exception
              if (exception is CancellationException) {
                // Add to the cancellations list
                cancellations.add(ParallelExecutor.InputAwareResult.Cancelled(input, exception))
              } else {
                // Add other Throwables to the failures list
                failures.add(ParallelExecutor.InputAwareResult.Failure(input, exception))
              }
            },
          )
        }

        // Return the result with all three lists
        ParallelExecutor.InputAwareResult(
          successful = successes,
          failures = failures,
          cancellations = cancellations, // Include cancellations in the result
        )
      }
    }

  companion object {
    private val instance = DefaultParallelExecutor()

    fun standard(): DefaultParallelExecutor = instance
  }
}

/**
 * A data structure that partitions the results of parallel execution into successful results and failures.
 *
 * @param successes List of successful task results.
 * @param failures List of exceptions thrown by failed tasks.
 */
data class ParallelResults<T>(
  val successes: List<T>,
  val failures: List<Throwable>,
)

/**
 * Extension function for convenience using the fail-fast strategy.
 *
 * Allows calling `listOfTasks.runInParallelRethrowsFirstException(...)` directly.
 *
 * @param timeout The maximum duration to allow for the tasks to run prior to timing out.
 * @param runner The [ParallelExecutor] instance to use. Defaults to [ParallelExecutor.standard].
 * @param dispatcher The [CoroutineDispatcher] used for parallel execution. By default, it will
 * be default dispatcher, which is expected to be aligned with number of processors on
 * the machine, and a good default value for computational tasks.
 * @throws TimeoutCancellationException if the tasks do not finish before [timeout].
 * @throws CancellationException if this coroutine scope is canceled externally.
 * @throws Throwable the first exception thrown by any of the tasks.
 */
suspend fun <T> List<suspend () -> T>.runInParallelRethrowsFirstException(
  timeout: Duration,
  runner: ParallelExecutor = ParallelExecutor.standard(),
  dispatcher: CoroutineDispatcher = Dispatchers.Default,
): List<T> =
  runner.runInParallelRethrowsFirstException(
    this,
    dispatcher,
    timeout,
  )

/**
 * Extension function for convenience using the result-capturing strategy.
 *
 * Allows calling `listOfTasks.runInParallel(...)` directly. This version captures all
 * results, including exceptions, without failing fast.
 *
 * @param timeout The maximum duration to allow for all tasks to attempt completion prior to timing out.
 * @param runner The [ParallelExecutor] instance to use. Defaults to [ParallelExecutor.standard].
 * @param dispatcher The [CoroutineDispatcher] used for parallel execution. By default, it will
 * be default dispatcher, which is expected to be aligned with number of processors on
 * the machine, and a good default value for computational tasks.
 * @return A list of [Result<T>] objects, where each element corresponds to the outcome of the
 * task at the same index. [Result.Success] holds the successful result, and
 * [Result.Failure] holds the exception thrown by the task. The order matches the input list.
 * @throws TimeoutCancellationException if the tasks do not collectively finish before [timeout].
 * @throws CancellationException if this coroutine scope is canceled externally.
 */
suspend fun <T> List<suspend () -> T>.runInParallel(
  timeout: Duration,
  runner: ParallelExecutor = ParallelExecutor.standard(),
  dispatcher: CoroutineDispatcher = Dispatchers.Default,
): List<Result<T>> =
  runner.runInParallel(
    this,
    dispatcher,
    timeout,
  )

/**
 * Extension function for convenience using the result-capturing strategy that returns a [ParallelResults] structure.
 *
 * Allows calling `listOfTasks.runInParallelPartitioned(...)` directly. This version captures all
 * results and partitions them into successful results and failures for easier handling.
 *
 * @param timeout The maximum duration to allow for all tasks to attempt completion prior to timing out.
 * @param runner The [ParallelExecutor] instance to use. Defaults to [ParallelExecutor.standard].
 * @param dispatcher The [CoroutineDispatcher] used for parallel execution. By default, it will
 * be default dispatcher, which is expected to be aligned with number of processors on
 * the machine, and a good default value for computational tasks.
 * @return A [ParallelResults] containing two lists:
 *   - successes: List of all successful task results.
 *   - failures: List of all exceptions from failed tasks.
 * @throws TimeoutCancellationException if the tasks do not collectively finish before [timeout].
 * @throws CancellationException if this coroutine scope is canceled externally.
 */
suspend fun <T> List<suspend () -> T>.runInParallelPartitioned(
  timeout: Duration,
  runner: ParallelExecutor = ParallelExecutor.standard(),
  dispatcher: CoroutineDispatcher = Dispatchers.Default,
): ParallelResults<T> {
  val results = runInParallel(timeout, runner, dispatcher)

  val successes = mutableListOf<T>()
  val failures = mutableListOf<Throwable>()

  results.forEach { result ->
    result.fold(
      onSuccess = { successes.add(it) },
      onFailure = { failures.add(it) },
    )
  }

  return ParallelResults(successes, failures)
}

/**
 * Extension function for convenience, applying a function to a list of inputs in parallel
 * using the input-aware result-capturing strategy.
 *
 * Allows calling `listOfInputs.runInParallel(::someFunction, timeout = ...)` directly.
 * This version captures all results, separating successes, failures, and cancellations,
 * each associated with its original input.
 */
suspend fun <TIn, TOut> List<TIn>.runInParallel(
  functionToParallelize: suspend (TIn) -> TOut,
  timeout: Duration,
  runner: ParallelExecutor = ParallelExecutor.standard(),
  dispatcher: CoroutineDispatcher = Dispatchers.Default,
): ParallelExecutor.InputAwareResult<TIn, TOut> =
  runner.runInParallel(
    functionToParallelize = functionToParallelize,
    inputs = this, // 'this' refers to the List<TIn> the extension is called on
    dispatcher = dispatcher,
    totalTimeout = timeout,
  )


suspend fun <TIn> List<TIn>.forEachInParallelUnorderedCatching(
  timeout: Duration,
  parallelExecutor: ParallelExecutor = ParallelExecutor.standard(),
  dispatcher: CoroutineDispatcher = Dispatchers.Default,
  transform: suspend (TIn) -> Unit,
): InputAwareResult<TIn, Unit> {
  val results = parallelExecutor.runInParallel(
    transform,
    this,
    dispatcher,
    timeout
  )

  return results
}

suspend fun <TIn, TOut> List<TIn>.mapInParallelUnorderedCatching(
  timeout: Duration,
  parallelExecutor: ParallelExecutor = ParallelExecutor.standard(),
  dispatcher: CoroutineDispatcher = Dispatchers.Default,
  transform: suspend (TIn) -> TOut,
): InputAwareResult<TIn, TOut> {
  val results = parallelExecutor.runInParallel(
    transform,
    this,
    dispatcher,
    timeout
  )

  return results
}