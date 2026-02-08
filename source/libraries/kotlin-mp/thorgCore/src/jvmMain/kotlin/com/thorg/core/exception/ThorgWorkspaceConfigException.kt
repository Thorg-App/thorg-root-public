package com.thorg.core.exception

import com.asgard.core.data.value.MessageWithValues
import com.asgard.core.exception.base.NonRetryableException

class ThorgWorkspaceConfigException : NonRetryableException {
  constructor(messageWithValues: MessageWithValues) : super(messageWithValues)
  constructor(message: MessageWithValues, cause: Throwable) : super(message, cause)
}
