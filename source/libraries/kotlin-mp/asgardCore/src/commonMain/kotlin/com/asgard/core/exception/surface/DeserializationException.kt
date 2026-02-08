package com.asgard.core.exception.surface

import com.asgard.core.data.value.Val
import com.asgard.core.exception.base.NonRetryableException

class DeserializationException : NonRetryableException {
  constructor(message: String, cause: Throwable, vararg values: Val) : super(message, cause, *values)
}
