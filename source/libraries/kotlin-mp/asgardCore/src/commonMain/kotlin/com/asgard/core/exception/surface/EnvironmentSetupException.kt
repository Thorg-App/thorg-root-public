package com.asgard.core.exception.surface

import com.asgard.core.data.value.Val
import com.asgard.core.exception.base.NonRetryableException

class EnvironmentSetupException : NonRetryableException {
  constructor(message: String, vararg values: Val) : super(message, *values)
}
