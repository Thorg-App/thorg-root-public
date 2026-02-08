package com.thorg.core.exception

import com.asgard.core.data.value.MessageWithValues
import com.asgard.core.exception.base.NonRetryableException

/**
 * Thrown when another process already holds the PID file lock for this workspace.
 *
 * This indicates a Thorg server is already running for the same workspace,
 * which would cause conflicts with shared resources like the Lucene index.
 */
class PidFileAlreadyHeldByAnotherProcess(
  messageWithValues: MessageWithValues,
) : NonRetryableException(messageWithValues)
