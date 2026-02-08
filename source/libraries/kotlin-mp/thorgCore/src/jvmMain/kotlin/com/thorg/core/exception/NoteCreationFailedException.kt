package com.thorg.core.exception

import com.asgard.core.data.value.MessageWithValues
import com.asgard.core.exception.base.AsgardBaseException

class NoteCreationFailedException : AsgardBaseException {
  constructor(messageWithValues: MessageWithValues) :
    super(messageWithValues.message, *messageWithValues.values.toTypedArray())

  constructor(messageWithValues: MessageWithValues, cause: Throwable) :
    super(messageWithValues.message, cause, *messageWithValues.values.toTypedArray())
}
