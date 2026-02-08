package com.thorg.core.exception

import com.asgard.core.data.value.Val
import com.asgard.core.exception.base.AsgardBaseException
import com.asgard.core.out.LogLevel

/**
 * Thrown when attempting to use SearchIndex after it has been closed.
 * This is an expected exception during shutdown scenarios.
 */
class SearchIndexClosedException(
  override val logLevel: LogLevel = LogLevel.INFO,
  message: String,
  vararg values: Val,
) : AsgardBaseException(message, *values) {
  // Don't show stack traces - this is expected during shutdown
  override val shouldOmitStackTraceFromLogging: Boolean = true
}
