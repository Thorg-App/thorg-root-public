package com.asgard.git.exception

import com.asgard.core.data.value.Val

class AsgardGitCouldNotResolveConflictsException : AsgardGitNonRetryableException {
  constructor(message: String, vararg values: Val) : super(message, *values)
  constructor(message: String, cause: Throwable, vararg values: Val) : super(message, cause, *values)
}
