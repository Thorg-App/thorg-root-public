package com.asgard.core.lifecycle.impl

import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.lifecycle.AsgardCloseable
import com.asgard.core.out.OutFactory
import kotlinx.coroutines.CancellationException
import kotlin.reflect.KClass

class CloseUtil(
  val outFactory: OutFactory,
  val classHandlingClose: KClass<*>,
) {
  val out = outFactory.getOutForClass(CloseUtil::class)

  suspend fun executeLogIfErrorDontThrow(block: suspend () -> Unit) {
    try {
      block()
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      outFactory
        .getOutForClass(CloseUtil::class)
        .error(
          "Error executing block",
          Val(e, ValType.THROWABLE_KT),
          Val(classHandlingClose, ValType.CLASS, "classHandlingClose"),
        )
    }
  }

  suspend fun closeIfErrorLogDontThrow(asgardCloseable: AsgardCloseable) {
    try {
      asgardCloseable.close()

      out.info("successfully_closed", Val(asgardCloseable::class, ValType.CLASS, "classClosed"))
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      out
        .error(
          "Error closing [${asgardCloseable::class}] classHandlingClose=[${classHandlingClose::class}]",
          Val(e, ValType.THROWABLE_KT),
          Val(asgardCloseable::class, ValType.CLASS, "classFailedToClose"),
          Val(classHandlingClose, ValType.CLASS, "classHandlingClose"),
        )
    }
  }
}
