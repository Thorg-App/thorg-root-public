package com.asgard.core.exception.surface

import com.asgard.core.data.value.MessageWithValues
import com.asgard.core.data.value.Val
import com.asgard.core.exception.base.AsgardBaseException

open class AsgardIllegalStateException(
  messageWithValues: MessageWithValues,
) : AsgardBaseException(messageWithValues) {
  constructor(message: String, vararg values: Val) : this(MessageWithValues(message, values.toList()))
}
