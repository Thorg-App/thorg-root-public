package com.asgard.core.threading.extensions

import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job

fun CoroutineScope.namedChildScope(name: String): CoroutineScope {
  val parentJob = coroutineContext[Job]

  return CoroutineScope(
    coroutineContext + Job(parent = parentJob) + CoroutineName(name),
  )
}
