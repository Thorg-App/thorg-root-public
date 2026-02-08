package com.asgard.core.exception.surface

import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.exception.base.NonRetryableException

/**
 * Exception thrown when retrieving process information fails due to insufficient permissions.
 * Inherits from NonRetryableException as permission issues are typically not transient.
 *
 * @param pid The Process ID that resulted in the permission error.
 * @param cause Will typically be expected the original SecurityException, but to avoid
 *              dependency on java specifics, we use RuntimeException.
 */
class ProcessRetrievePermissionDeniedException(
  val pid: Long,
  cause: RuntimeException,
) : NonRetryableException(
    message = "Permission denied when querying process information for PID.",
    cause = cause,
    Val(
      pid,
      ValType.PID_PROCESS_ID,
    ),
  )
