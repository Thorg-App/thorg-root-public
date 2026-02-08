package com.asgard.core.exception.base

import com.asgard.core.data.value.MessageWithValues
import com.asgard.core.data.value.Val

/**
 * When we know that there is not much use in retrying an
 * exception then we should throw this type of exception
 * (or a child of this type of exception). */
open class NonRetryableException : AsgardBaseException {
  constructor(message: String, vararg values: Val) : super(message, *values)
  constructor(message: String, cause: Throwable, vararg values: Val) : super(message, cause, *values)
  constructor(messageWithValues: MessageWithValues) : super(messageWithValues)
  constructor(messageWithValues: MessageWithValues, cause: Throwable) :
    super(messageWithValues, cause)
}
