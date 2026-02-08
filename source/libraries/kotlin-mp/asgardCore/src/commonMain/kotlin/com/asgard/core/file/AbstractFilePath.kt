package com.asgard.core.file

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.data.value.MessageWithValues
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.file.impl.filePath
import com.asgard.core.platform.SimplifiedOS
import com.asgard.core.util.verify

abstract class AbstractFilePath(
  override val rawPathStr: String,
) : AbstractFileRepresentation(),
  FilePath {
  companion object {
    private val PATH_SEPARATOR: Char =
      when (SimplifiedOS.CURRENT) {
        SimplifiedOS.Unixy -> '/'
        SimplifiedOS.Windows -> '\\'
      }
  }

  @AnchorPoint("anchor_point.wO8ihZzgWTrcZDdwmIbLcBJ4")
  override val isHidden: Boolean by lazy {
    // TODO: Windows support [Deeming something as Hidden File](thorg://notes/pqhlfaiflp3yakjdt5ftw8i)
    this.name.startsWith(".")
  }

  override val isRoot: Boolean by lazy {
    isRootPath(this.absoluteNormalizedPathStr)
  }

  override val isAbsolute: Boolean by lazy {
    val path = this.relativeNormalizedPathStr
    when (SimplifiedOS.CURRENT) {
      SimplifiedOS.Unixy -> {
        path.startsWith('/')
      }

      SimplifiedOS.Windows -> {
        // Windows absolute paths start with a drive letter followed by :/ or :\\
        // Examples: C:/, C:\\, D:/, D:\\, c:/temp (lowercase also valid)
        // Note: "C:" without separator is NOT absolute
        val windowsAbsolutePathRegex = Regex("^[A-Za-z]:[/\\\\].*")
        windowsAbsolutePathRegex.matches(path)
      }
    }
  }

  override val name: String
    get() {
      val path = this.absoluteNormalizedPathStr

      if (isRoot) {
        return path
      }

      val lastSepIndex = path.lastIndexOf(PATH_SEPARATOR)
      return if (lastSepIndex >= 0) path.substring(lastSepIndex + 1) else path
    }

  override fun stripOutermostExtension(): FilePath {
    // Handle root path case
    if (isRoot) {
      return this
    }

    val name = this.name
    // If it's a hidden file without extension, return as-is
    if (name.startsWith(".") && !name.substring(1).contains(".")) {
      return this
    }

    // No extension found in filename
    val lastDotIndexInName = name.lastIndexOf(".")
    if (lastDotIndexInName == -1 || lastDotIndexInName == 0) {
      return this
    }

    // For hidden/regular files with extension, strip the last extension from the full path
    // We need to strip the extension from the filename while preserving the directory path
    val stripped = this.rawPathStr.substringBeforeLast(".")

    return filePath(stripped)
  }

  override fun addExtension(extensionToAdd: String): FilePath {
    verify(!isRoot) {
      MessageWithValues(
        "Cannot add extension to root path",
        Val(this.absoluteNormalizedPathStr, ValType.FILE_PATH_STRING),
      )
    }

    verify(extensionToAdd.isNotEmpty()) {
      MessageWithValues(
        "extensionToAdd cannot be empty",
        Val(this.absoluteNormalizedPathStr, ValType.FILE_PATH_STRING),
      )
    }

    verify(extensionToAdd.first() != '.') {
      MessageWithValues(
        "extensionToAdd cannot start with dot",
        Val(this.absoluteNormalizedPathStr, ValType.FILE_PATH_STRING),
        Val(extensionToAdd, ValType.FILE_EXTENSION),
      )
    }

    return filePath("${this.absoluteNormalizedPathStr}.$extensionToAdd")
  }

  override fun toFile(): File = file(this.absoluteNormalizedPathStr)

  override fun toDirectory(): Directory = directory(this.absoluteNormalizedPathStr)

  override fun contains(str: String): Boolean = this.absoluteNormalizedPathStr.contains(str)

  override fun toString(): String = this.absoluteNormalizedPathStr
}
