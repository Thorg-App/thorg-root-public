package com.asgard.core.exception.surface

import com.asgard.core.data.value.MessageWithValues
import com.asgard.core.exception.base.NonRetryableException

class YamlException(
  messageWithValues: MessageWithValues,
) : NonRetryableException(messageWithValues)
