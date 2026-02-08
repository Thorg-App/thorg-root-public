package com.asgard.core.coroutines

import com.asgard.core.platform.AppRuntime
import kotlinx.coroutines.CoroutineDispatcher

/** Introducing this interface as Dispatchers.IO is JVM specific,
 *  while Dispatchers.Default might not be as optimized. Hence, we
 *  can implement this interface per specific platform.*/
interface DispatcherProvider {
  fun io(): CoroutineDispatcher

  fun default(): CoroutineDispatcher
}

/**
 * NOTE: avoid adding default app runtime as it becomes very easy
 * to accidentally misconfigure the runtime, it should be
 * provided explicitly. */
expect fun dispatcherProvider(runtime: AppRuntime): DispatcherProvider
