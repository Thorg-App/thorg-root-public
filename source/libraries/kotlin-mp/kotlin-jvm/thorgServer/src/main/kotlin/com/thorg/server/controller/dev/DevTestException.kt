package com.thorg.server.controller.dev

import com.asgard.core.data.value.Val
import com.asgard.core.exception.base.AsgardBaseException

/**
 * Exception specifically designed for testing the global exception handler.
 * This exception is thrown by DevControllerException to verify that
 * unhandled exceptions are properly caught and processed.
 */
class DevTestException : AsgardBaseException {
  constructor(message: String, vararg values: Val) : super(message, *values)
  constructor(message: String, cause: Throwable?, vararg values: Val) : super(message, cause, *values)
}
