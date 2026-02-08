@file:OptIn(kotlin.time.ExperimentalTime::class)

package com.asgard.core.out

import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import kotlin.time.Clock

suspend fun <T> Out.time(
  operation: suspend () -> T,
  operationName: String,
): T {
  val startStampMillis = Clock.System.now().toEpochMilliseconds()

  val result = operation.invoke()

  val elapsedMillis = Clock.System.now().toEpochMilliseconds() - startStampMillis

  this.info(
    "finished__$operationName",
    Val(elapsedMillis, ValType.METRIC_MILLIS, "elapsed_millis_for__$operationName"),
  )

  return result
}
