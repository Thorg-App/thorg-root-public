package com.asgard.core.lifecycle

import kotlin.contracts.ExperimentalContracts
import kotlin.contracts.InvocationKind
import kotlin.contracts.contract

/**
 * Executes the given [block] function on this resource and then closes it correctly
 * whether an exception is thrown or not.
 *
 * If both [block] and [AsgardCloseable.close] throw exceptions, the exception from [block] is propagated
 * with the close exception added as a suppressed exception.
 *
 * @param block the function to execute with this resource
 * @return the result of [block]
 * @throws Exception if [block] or [AsgardCloseable.close] throws
 */
@OptIn(ExperimentalContracts::class)
suspend inline fun <T : AsgardCloseable, R> T.use(block: suspend (T) -> R): R {
  contract {
    callsInPlace(block, InvocationKind.EXACTLY_ONCE)
  }

  var exception: Throwable? = null
  try {
    return block(this)
  } catch (e: Throwable) {
    exception = e
    throw e
  } finally {
    try {
      close()
    } catch (closeException: Throwable) {
      if (exception == null) {
        throw closeException
      } else {
        // Add suppressed exception if supported
        exception.addSuppressed(closeException)
      }
    }
  }
}
