package com.asgard.core.file

import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.exception.surface.AsgardFileDoesNotExistException
import com.asgard.core.exception.surface.AsgardFileException
import com.asgard.core.file.impl.DirectoryImpl
import com.asgard.core.file.impl.filePath

abstract class AbstractFile(
  override val rawPathStr: String,
) : AbstractFileRepresentation(),
  File {
  override val path: FilePath by lazy { filePath(absoluteNormalizedPathStr) }

  override val extension: String
    get() {
      val lastDotIndex = name.lastIndexOf(".")

      if (lastDotIndex == -1) {
        return ""
      }

      return name.substring(lastDotIndex + 1)
    }

  override fun reformatRelativeTo(
    parentSourceDir: Directory,
    dest: Directory,
  ): FilePath =
    dest.path
      .resolveStrictlyPrefixed(
        this.path
          .relativeTo(parentSourceDir.path),
      )

  override fun relativeTo(parentSourceDir: Directory): FilePath = this.path.relativeTo(parentSourceDir.path)

  override fun toDirectoryThatExists(): Directory = toDirectory(true)

  override fun toDirectory(mustExist: Boolean): Directory {
    if (mustExist) {
      verifyExists()
      verifyTrue(isDirectory(), "File is not a directory.")
    }

    return DirectoryImpl(absoluteNormalizedPathStr)
  }

  override fun verifyExists(failMsgDetails: String?): File {
    if (!exists()) {
      throw AsgardFileDoesNotExistException(failMsgDetails, this)
    }

    return this
  }

  override fun verifyDoesNotExist(failMsgDetails: String?): File {
    var failMsg = "File exists."
    if (failMsgDetails != null) {
      failMsg = "$failMsg, Details:$failMsgDetails"
    }
    verifyTrue(!exists(), failMsg)

    return this
  }

  override fun toString(): String = absoluteNormalizedPathStr

  internal fun verifyTrue(
    expression: Boolean,
    failMsg: String,
  ) {
    if (!expression) {
      throw asgardFileExceptionWithThisFile(failMsg)
    }
  }

  private fun asgardFileExceptionWithThisFile(msg: String) =
    AsgardFileException(
      msg,
      Val(this, ValType.FILE),
    )
}
