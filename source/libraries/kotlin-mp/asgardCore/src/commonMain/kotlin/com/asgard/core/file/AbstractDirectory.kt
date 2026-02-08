package com.asgard.core.file

import com.asgard.core.data.value.MessageWithValues
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.exception.surface.AsgardFileException
import com.asgard.core.file.impl.filePath
import com.asgard.core.util.verify

abstract class AbstractDirectory(
  override val rawPathStr: String,
) : AbstractFileRepresentation(),
  Directory {
  override val name: String by lazy {
    path.name
  }

  override val path: FilePath by lazy {
    filePath(absoluteNormalizedPathStr)
  }

  override val isHidden: Boolean by lazy {
    path.isHidden
  }

  override fun toFile(): File = file(absoluteNormalizedPathStr)

  override fun verifyExists(): Directory {
    if (!exists()) {
      throw exceptionWithPath("Directory does not exist")
    }
    return this
  }

  override fun verifyDoesNotExist(): Directory {
    if (exists()) {
      throw exceptionWithPath("Directory already exists")
    }
    return this
  }

  override fun verifyEmptyOrDoesNotExist(msg: String): Directory {
    if (exists()) {
      verify(listFiles().isEmpty()) {
        MessageWithValues(
          "Directory exists and is not empty, msg: $msg",
          Val(absoluteNormalizedPathStr, ValType.FILE_PATH_STRING, "directory_path"),
        )
      }
    }
    return this
  }

  private fun exceptionWithPath(failMsg: String): AsgardFileException =
    AsgardFileException(
      failMsg,
      Val(absoluteNormalizedPathStr, ValType.FILE_PATH_STRING, "directory_path"),
    )

  override fun toString(): String = path.toString()
}
