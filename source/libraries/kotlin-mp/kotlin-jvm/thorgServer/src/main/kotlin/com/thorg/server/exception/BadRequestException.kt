package com.thorg.server.exception

import com.asgard.core.exception.base.NonRetryableException

class BadRequestException : NonRetryableException {
  constructor(message: String) : super(message)
  constructor(message: String, cause: Throwable) : super(message, cause)
}
