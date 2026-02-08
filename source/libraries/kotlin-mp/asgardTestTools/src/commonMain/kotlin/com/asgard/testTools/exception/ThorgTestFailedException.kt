package com.asgard.testTools.exception

import kotlin.Exception

class ThorgTestFailedException(
  message: String?,
  cause: Throwable?,
) : Exception(message, cause)
