package com.thorg.core.data.environment.directories.file.exception

import com.asgard.core.data.value.Val
import com.asgard.core.exception.base.NonRetryableException

open class PortMarkException : NonRetryableException {
  // Constructor matching NonRetryableException/AsgardBaseException
  constructor(message: String, vararg values: Val) : super(message, *values)

  // Add constructor that accepts a cause to properly chain it
  constructor(message: String, cause: Throwable, vararg values: Val) : super(message, cause, *values)
}
