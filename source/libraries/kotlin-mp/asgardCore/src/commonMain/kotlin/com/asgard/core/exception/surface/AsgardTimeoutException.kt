package com.asgard.core.exception.surface

import com.asgard.core.data.value.MessageWithValues
import kotlinx.coroutines.CancellationException

class AsgardTimeoutException : CancellationException {
  constructor(messageWithValues: MessageWithValues) : super(messageWithValues.toString())
}
