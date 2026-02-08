package com.asgard.core.threading.extensions

import kotlin.coroutines.cancellation.CancellationException

/**
 * Executes a suspend function, catching all exceptions except [CancellationException].
 *
 * Does not catch [Error] or other [Throwable] types that don't extend [Exception].
 * Cancellation exceptions are always rethrown to preserve structured concurrency.
 *
 * Example:
 * ```
 * suspend {
 *   syncData()
 * }.catching { e ->
 *   logger.error("Sync failed", e)
 * }
 * ```
 *
 * See "SuspendExtensionsCatchingDemoTest" test for more examples of this.
 */
suspend fun (suspend () -> Unit).catching(onError: suspend (Exception) -> Unit) {
  try {
    this()
  } catch (e: CancellationException) {
    throw e
  } catch (e: Exception) {
    onError(e)
  }
}

/**
 * Executes a suspend function that returns a value, catching all exceptions except
 * [CancellationException].
 *
 * Does not catch [Error] or other [Throwable] types that don't extend [Exception].
 * Cancellation exceptions are always rethrown to preserve structured concurrency.
 *
 * @param onError Handler invoked when an exception occurs. Must return a fallback value of type [T].
 * @return The result of the block, or the fallback value from [onError] if an exception occurs.
 *
 * Example:
 * ```
 * val data = suspend {
 *   fetchUserData()
 * }.catchingReturns { e ->
 *   logger.error("Fetch failed", e)
 *   emptyList() // fallback value
 * }
 * ```
 *
 * See "SuspendExtensionsCatchingReturnsDemoTest" for more examples of this.
 */
suspend fun <T> (suspend () -> T).catchingReturns(onError: suspend (Exception) -> T): T =
  try {
    this()
  } catch (e: CancellationException) {
    throw e
  } catch (e: Exception) {
    onError(e)
  }
