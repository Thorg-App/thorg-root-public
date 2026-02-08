package com.asgard.core.exception.surface

import com.asgard.core.data.value.MessageWithValues

class AsgardFileAlreadyExistsException : AsgardFileException {
  constructor(MWV: MessageWithValues) : super(MWV)
  constructor(message: String) : super(message)
  constructor(message: String, cause: Throwable) : super(message, cause)
}
