package com.asgard.core.exception.surface

import com.asgard.core.data.value.MessageWithValues
import com.asgard.core.exception.base.NonRetryableException

class ClassMismatchException(
  messageWithValues: MessageWithValues,
) : NonRetryableException(messageWithValues)
