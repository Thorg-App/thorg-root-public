package com.asgard.gitDrivenTest.exception

import com.asgard.core.data.value.MessageWithValues
import com.asgard.core.exception.base.AsgardBaseException

class GitDrivenTesterException(
  messageWithValues: MessageWithValues,
  cause: Throwable,
) : AsgardBaseException(messageWithValues, cause)
