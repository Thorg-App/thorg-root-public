package com.thorg.core.health.impl

import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.exception.base.NonRetryableException

/**
 * Thrown when the directory monitoring health check cannot be set up.
 *
 * This indicates an infrastructure problem (e.g., can't create test directory,
 * can't start file watcher) rather than a problem with directory monitoring itself.
 *
 * Examples:
 * - Disk is full
 * - Permission denied to create test directory
 * - File watcher initialization failed
 */
class DirectoryMonitoringSetupFailedException(
  message: String,
  cause: Throwable? = null,
) : NonRetryableException(
    message,
    cause ?: IllegalStateException("Setup failed"),
    Val(message, ValType.STRING_USER_AGNOSTIC),
  )
