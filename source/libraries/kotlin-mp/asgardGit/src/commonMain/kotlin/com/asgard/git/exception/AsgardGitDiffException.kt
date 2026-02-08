package com.asgard.git.exception

import com.asgard.core.data.value.MessageWithValues
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.exception.base.NonRetryableException

/**
 * Exception thrown when there is an error comparing revisions in git.
 */
class AsgardGitDiffException : NonRetryableException {
  constructor(message: String, oldRevision: String, newRevision: String) : super(
    message,
    Val(oldRevision, ValType.GIT_REV_STRING, description = "Old revision"),
    Val(newRevision, ValType.GIT_REV_STRING, description = "New revision"),
  )

  constructor(message: String, oldRevision: String, newRevision: String, cause: Throwable) : super(
    message,
    cause,
    Val(oldRevision, ValType.GIT_REV_STRING, description = "Old revision"),
    Val(newRevision, ValType.GIT_REV_STRING, description = "New revision"),
  )

  constructor(messageWithValues: MessageWithValues) : super(messageWithValues)

  constructor(messageWithValues: MessageWithValues, cause: Throwable) : super(messageWithValues, cause)
}
