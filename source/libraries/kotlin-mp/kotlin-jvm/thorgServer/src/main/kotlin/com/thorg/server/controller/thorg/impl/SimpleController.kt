package com.thorg.server.controller.thorg.impl

import com.asgard.core.out.OutFactory
import com.thorg.core.kernel.ThorgKernel
import com.thorg.server.context.withRequestContext
import io.micronaut.http.MediaType
import io.micronaut.http.annotation.Controller
import io.micronaut.http.annotation.Get
import io.micronaut.serde.annotation.Serdeable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Serdeable
data class SimpleObjForTest(
  val value: String,
)

@Controller("/simple")
class SimpleController(
  private val thorgKernel: ThorgKernel,
  private val outFactory: OutFactory,
) {
  val out = outFactory.getOutForClass(SimpleController::class)

  @Get(produces = [MediaType.APPLICATION_JSON], uri = "/obj")
  suspend fun getObject(): SimpleObjForTest =
    withRequestContext(out) {
      out.info("Called SimpleController.getObject.")

      foo()

      SimpleObjForTest("value-1")
    }

  suspend fun foo() {
    out.info("Called foo in simple controller.")
  }

  fun funcThatThrowsOnSameThreadL1() {
    funcThatThrowsOnSameThreadL2()
  }

  private fun funcThatThrowsOnSameThreadL2(): Unit =
    throw RuntimeException("This is a test exception thrown without use of co-routines within controller.")

  @Get(produces = [MediaType.APPLICATION_JSON], uri = "/throw_exception_on_same_thread")
  fun throwException(): SimpleObjForTest {
    funcThatThrowsOnSameThreadL1()
    return SimpleObjForTest("value-1")
  }

  // TODO: rename to 'IN' coroutine instead of 'ON' coroutine (make sure shell callers are updated too)
  @Get(produces = [MediaType.APPLICATION_JSON], uri = "/throw_exception_on_coroutine")
  suspend fun throwExceptionCoroutine(): SimpleObjForTest =
    withRequestContext(out) {
      funcThatThrowsInCoroutineL1()
      SimpleObjForTest("value-1")
    }

  private suspend fun funcThatThrowsInCoroutineL1() {
    withContext(Dispatchers.Default) {
      funcThatThrowsInCoroutineL2()
    }
  }

  private suspend fun funcThatThrowsInCoroutineL2() {
    funcThatThrowsInCoroutineL3()
  }

  private fun funcThatThrowsInCoroutineL3(): Unit = throw RuntimeException("This is a test exception thrown within a coroutine.")
}
