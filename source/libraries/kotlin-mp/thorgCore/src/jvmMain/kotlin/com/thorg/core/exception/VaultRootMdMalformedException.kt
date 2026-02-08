package com.thorg.core.exception

import com.asgard.core.data.value.Val
import com.asgard.core.exception.base.NonRetryableException

/**
 * Thrown when a vault's root.md file exists but is malformed (e.g., missing required 'id' field).
 *
 * This is a user-caused exception - the user must fix the root.md file before registration can proceed.
 *
 * @property missingField The name of the missing or invalid field in root.md
 */
class VaultRootMdMalformedException(
  message: String,
  val missingField: String,
  vararg values: Val,
) : NonRetryableException(message, *values) {
  /**
   * This is an expected scenario due to bad data, and adding stack
   * trace in the logging is just noisy.
   */
  override val shouldOmitStackTraceFromLogging: Boolean get() = true
}
