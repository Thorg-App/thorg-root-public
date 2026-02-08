package com.thorg.core.exception

import com.asgard.core.data.value.Val
import com.asgard.core.exception.base.NonRetryableException
import com.asgard.core.out.LogLevel

class CouldNotParseFrontMatterException : NonRetryableException {
  constructor(message: String, vararg values: Val) : super(message, *values)
  constructor(message: String, cause: Throwable, vararg values: Val) : super(message, cause, *values)

  override val shouldOmitStackTraceFromLogging: Boolean = true
  override val logLevel: LogLevel = LogLevel.DATA_ERROR
}
