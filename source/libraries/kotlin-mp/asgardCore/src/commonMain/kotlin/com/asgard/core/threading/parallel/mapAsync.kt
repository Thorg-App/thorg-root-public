package com.asgard.core.threading.parallel

import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

/** Taken from https://github.com/MarcinMoskala/kotlin-coroutines-recipes/blob/master/src/commonMain/kotlin/mapAsync.kt */
suspend fun <T, R> Iterable<T>.mapAsync(transformation: suspend (T) -> R): List<R> =
  coroutineScope {
    this@mapAsync
      .map { async { transformation(it) } }
      .awaitAll()
  }

suspend fun <T, R> Iterable<T>.mapAsync(
  concurrency: Int,
  transformation: suspend (T) -> R,
): List<R> =
  coroutineScope {
    require(concurrency > 0) { "Concurrency must be greater than 0" }

    val semaphore = Semaphore(concurrency)

    this@mapAsync
      .map { async { semaphore.withPermit { transformation(it) } } }
      .awaitAll()
  }
