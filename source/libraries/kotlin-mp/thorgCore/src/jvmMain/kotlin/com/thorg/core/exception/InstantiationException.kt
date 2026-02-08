package com.thorg.core.exception

import com.asgard.core.data.value.MessageWithValues
import com.asgard.core.exception.base.AsgardBaseException

class InstantiationException(
  messageWithValues: MessageWithValues,
  cause: Throwable,
) : AsgardBaseException(messageWithValues, cause)

class InstantiationExceptionWithoutError(
  messageWithValues: MessageWithValues,
) : AsgardBaseException(messageWithValues)
