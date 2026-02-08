package com.asgard.core.exception.base.usercaused

import com.asgard.core.data.value.MessageWithValues
import com.asgard.core.data.value.Val

/**
 * [[AsgardUserCausedException]] that is NOT retryable.
 * */
open class AsgardUserCausedNonRetryableException : AsgardUserCausedException {
  constructor(message: String, vararg values: Val) : super(message, *values)
  constructor(message: String, cause: Throwable, vararg values: Val) : super(message, cause, *values)
  constructor(messageWithValues: MessageWithValues) : super(messageWithValues)
  constructor(messageWithValues: MessageWithValues, cause: Throwable) : super(messageWithValues, cause)
}
