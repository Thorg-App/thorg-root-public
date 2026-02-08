package com.thorg.core.exception

import com.asgard.core.data.value.Val
import com.asgard.core.exception.base.AsgardBaseException
import com.asgard.core.out.LogLevel

class SearchNotInitializedException(
  message: String,
  vararg values: Val,
) : AsgardBaseException(message, *values)
