package com.asgard.core.exception.surface

import com.asgard.core.data.value.MessageWithValues
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.exception.base.NonRetryableException
import com.asgard.core.file.File

open class AsgardFileException : NonRetryableException {
  constructor(MWV: MessageWithValues) : super(MWV)
  constructor(message: String, vararg values: Val) : super(message, *values)
  constructor(message: String, file: File) : super(
    MessageWithValues(
      message,
      Val(file, ValType.FILE),
    ),
  )

  constructor(message: String, cause: Throwable, vararg values: Val) : super(message, cause, *values)
}
