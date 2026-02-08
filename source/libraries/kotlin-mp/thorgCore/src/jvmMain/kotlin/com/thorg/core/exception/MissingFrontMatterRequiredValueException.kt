package com.thorg.core.exception

import com.asgard.core.data.value.Val
import com.asgard.core.exception.base.NonRetryableException

/**
 * Exception thrown when frontmatter is missing a required field.
 *
 * @property fieldName The name of the missing required frontmatter field
 */
class MissingFrontMatterRequiredValueException(
  message: String,
  val fieldName: String,
  vararg values: Val,
) : NonRetryableException(message, *values) {
  /**
   * This is expected scenario due to bad data, and adding stack
   * trace in the logging is just noisy */
  override val shouldOmitStackTraceFromLogging: Boolean get() = true
}
