package com.thorg.core.exception

import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.exception.base.NonRetryableException
import com.asgard.core.file.Directory

/**
 * Thrown when attempting to de-register a vault that is not currently registered.
 *
 * This is a user-caused exception as the user attempted to de-register a non-existent vault.
 */
class VaultNotRegisteredException(
  directory: Directory,
) : NonRetryableException(
    "vault_not_registered",
    Val(directory.path.absoluteNormalizedPathStr, ValType.FILE_PATH_STRING),
  ) {
  /**
   * This is an expected scenario due to user action, and adding stack
   * trace in the logging is just noisy.
   */
  override val shouldOmitStackTraceFromLogging: Boolean get() = true
}
