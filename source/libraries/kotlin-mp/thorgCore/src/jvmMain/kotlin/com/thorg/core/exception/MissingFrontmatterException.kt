package com.thorg.core.exception

import com.asgard.core.data.value.Val
import com.asgard.core.exception.base.NonRetryableException

class MissingFrontmatterException : NonRetryableException {
  constructor(message: String, vararg values: Val) : super(message, *values)
}
