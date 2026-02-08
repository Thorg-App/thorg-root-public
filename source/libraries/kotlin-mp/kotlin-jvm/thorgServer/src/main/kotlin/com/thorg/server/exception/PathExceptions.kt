package com.thorg.server.exception

import com.asgard.core.data.value.Val
import com.asgard.core.exception.base.NonRetryableException

/**
 * Base class for exceptions related to path operations.
 */
open class PathException : NonRetryableException {
  constructor(message: String, vararg values: Val) : super(message, *values)
  constructor(message: String, cause: Throwable, vararg values: Val) : super(message, cause, *values)
}

/**
 * Thrown when a requested path does not exist.
 */
class PathNotFoundException : PathException {
  constructor(message: String, vararg values: Val) : super(message, *values)
  constructor(message: String, cause: Throwable, vararg values: Val) : super(message, cause, *values)
}

/**
 * Thrown when a path exists but is not within the workspace directory.
 */
class PathNotInWorkspaceException : PathException {
  constructor(message: String, vararg values: Val) : super(message, *values)
  constructor(message: String, cause: Throwable, vararg values: Val) : super(message, cause, *values)
}
