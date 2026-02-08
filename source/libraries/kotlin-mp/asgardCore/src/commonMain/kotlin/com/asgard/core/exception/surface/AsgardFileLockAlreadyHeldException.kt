package com.asgard.core.exception.surface

import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.exception.base.NonRetryableException
import com.asgard.core.file.FilePath

/**
 * Thrown when attempting to acquire a file lock that is already held by another process.
 *
 * This is a [NonRetryableException] because the lock holder must explicitly release
 * the lock - retrying immediately will not help.
 */
class AsgardFileLockAlreadyHeldException(
  lockFilePath: FilePath,
) : NonRetryableException(
    "File lock is already held by another process",
    Val(lockFilePath, ValType.FILE_PATH_TYPED, "lockFilePath"),
  ) {
  override val shouldOmitStackTraceFromLogging: Boolean = true
}
