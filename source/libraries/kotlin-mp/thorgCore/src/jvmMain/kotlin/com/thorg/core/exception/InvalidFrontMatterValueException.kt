package com.thorg.core.exception

import com.asgard.core.data.value.Val
import com.asgard.core.exception.base.NonRetryableException

/**
 * Exception thrown when frontmatter contains an invalid value.
 *
 * @property fieldName The name of the frontmatter field that has an invalid value
 * @property details Human-readable description of why the value is invalid
 */
class InvalidFrontMatterValueException(
  message: String,
  val fieldName: String,
  val details: String,
  vararg values: Val,
) : NonRetryableException(message, *values) {
  /**
   * This is expected scenario due to bad data, and adding stack
   * trace in the logging is just noisy */
  override val shouldOmitStackTraceFromLogging: Boolean get() = true
}
