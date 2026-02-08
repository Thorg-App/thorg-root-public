package com.asgard.core.exception.surface

import com.asgard.core.data.value.MessageWithValues
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.exception.base.AsgardBaseException
import com.asgard.core.file.FilePath

class DidNotFindNoteForPathException(
  filePath: FilePath,
) : AsgardBaseException(
    MessageWithValues(
      "No note found for file path",
      listOf(Val(filePath, ValType.FILE_PATH_TYPED)),
    ),
  )
