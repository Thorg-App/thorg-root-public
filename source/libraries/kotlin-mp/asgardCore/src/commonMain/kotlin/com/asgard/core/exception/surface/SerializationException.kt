package com.asgard.core.exception.surface

import com.asgard.core.data.value.Val
import com.asgard.core.exception.base.NonRetryableException

class SerializationException : NonRetryableException {
  constructor(message: String, vararg values: Val) : super(message, *values)
  constructor(message: String, cause: Throwable, vararg values: Val) : super(message, cause, *values)
}
