package com.thorg.server.exception

import com.asgard.core.exception.base.AsgardBaseException

class ServerErrorException : AsgardBaseException {
  constructor(message: String) : super(message)
  constructor(message: String, cause: Throwable) : super(message, cause)
}
