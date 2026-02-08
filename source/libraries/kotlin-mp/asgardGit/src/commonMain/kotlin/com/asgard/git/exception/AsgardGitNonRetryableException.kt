package com.asgard.git.exception

import com.asgard.core.data.value.Val
import com.asgard.core.exception.base.NonRetryableException

open class AsgardGitNonRetryableException : NonRetryableException {
  constructor(message: String, vararg values: Val) : super(message, *values)
  constructor(message: String, cause: Throwable, vararg values: Val) : super(message, cause, *values)
}
