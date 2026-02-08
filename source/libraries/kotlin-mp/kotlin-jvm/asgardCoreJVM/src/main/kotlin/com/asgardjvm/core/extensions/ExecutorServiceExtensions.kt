package com.asgardjvm.core.extensions

import java.util.concurrent.ExecutorService
import java.util.concurrent.TimeUnit
import kotlin.time.Duration

/**
 *
 * Blocks until all tasks have completed execution after a shutdown
 * request, or the timeout occurs, or the current thread is
 * interrupted, whichever happens first.
 *
 * @return {@code true} if this executor terminated and
 *         {@code false} if the timeout elapsed before termination
 * @throws InterruptedException if interrupted while waiting */
fun ExecutorService.awaitTermination(duration: Duration): Boolean =
  this.awaitTermination(
    duration.inWholeMilliseconds,
    TimeUnit.MILLISECONDS,
  )
