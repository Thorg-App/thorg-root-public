package com.asgard.core.exception.surface

import com.asgard.core.data.value.MessageWithValues
import com.asgard.core.exception.base.NonRetryableException

open class AsgardVerifyException(
  messageWithValues: MessageWithValues,
) : NonRetryableException(messageWithValues) {
  constructor(message: String) : this((MessageWithValues(message)))
}
