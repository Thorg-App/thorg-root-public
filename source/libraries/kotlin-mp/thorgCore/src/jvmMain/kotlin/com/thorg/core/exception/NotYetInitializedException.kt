package com.thorg.core.exception

import com.asgard.core.data.value.MessageWithValues
import com.asgard.core.exception.base.AsgardBaseException

class NotYetInitializedException(
  messageWithValues: MessageWithValues,
) : AsgardBaseException(messageWithValues)
