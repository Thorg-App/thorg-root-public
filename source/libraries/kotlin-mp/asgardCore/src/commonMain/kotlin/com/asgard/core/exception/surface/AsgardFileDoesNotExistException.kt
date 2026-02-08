package com.asgard.core.exception.surface

import com.asgard.core.data.value.MessageWithValues
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.extensions.toVal
import com.asgard.core.file.File
import com.asgard.core.file.toVal

class AsgardFileDoesNotExistException : AsgardFileException {
  constructor(msg: String?, file: File) : super(
    MessageWithValues(
      msg ?: "file_does_not_exist",
      file.toVal(),
    ),
  )

  constructor(file: File, cause: Throwable) : super(
    MessageWithValues(
      "file_does_not_exist",
      file.toVal(),
      cause.toVal(),
    ),
  )

  constructor(file: File) : super(
    MessageWithValues(
      "file_does_not_exist",
      file.toVal(),
    ),
  )
}
