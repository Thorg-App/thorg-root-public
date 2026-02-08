package com.asgard.core.threading.scope

import com.asgard.core.data.value.Val
import com.asgard.core.out.OutFactory
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.runBlocking
import kotlin.coroutines.CoroutineContext

class CoRoutineExceptionHandler(
  outFactory: OutFactory,
) : CoroutineExceptionHandler {
  val out = outFactory.getOutForClass(CoRoutineExceptionHandler::class)

  override fun handleException(
    context: CoroutineContext,
    exception: Throwable,
  ) {
    runBlocking {
      out.error("Uncaught coroutine exception occurred.", Val(exception))
    }
  }

  override val key: CoroutineContext.Key<*>
    get() = CoroutineExceptionHandler.Key
}
