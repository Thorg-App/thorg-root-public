package com.asgard.core.file

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.data.value.MessageWithValues
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.exception.surface.AsgardPathException
import com.asgard.core.file.impl.filePath
import com.asgard.core.platform.SimplifiedOS

/**
 * [FilePath](thorg://notes/4ewdbbbsssh3z5fqrwcr3hl)
 *
 * Interface to focus on working with file paths rather than actual files.
 *
 *  For interactions with actual files refer to
 *  - [[File]]
 *  - [[Directory]]
 *  */
@AnchorPoint("anchor_point.Pb4l5r8JwfjrssvU2xLLckKF")
interface FilePath {
  val isHidden: Boolean

  /**
   * Returns true if this path represents a filesystem root.
   * - On Unix/Linux/macOS: "/" is root
   * - On Windows: Drive roots like "C:\" are roots
   */
  val isRoot: Boolean

  /**
   * Returns true if this path is absolute.
   * - On Unix/Linux/macOS: absolute paths start with `/`
   * - On Windows: absolute paths start with a drive letter followed by `:/` or `:\`
   */
  val isAbsolute: Boolean

  val canonical: String

  /**
   * Gets the current file path as string.
   */
  val absoluteNormalizedPathStr: String

  val relativeNormalizedPathStr: String

  /**
   * Returns the file name in all cases, Except when path is '/' then returns '/'
   *
   * E.g. /tmp/dir/foo.txt will return foo.txt
   *  */
  val name: String

  /**
   *  Strips outermost extension, and returns the result as a FilePath.
   *  The current instance is unchanged.
   *
   *  Typical example will cause a strip of the entire extension of the file path
   *  Such as /tmp/foo.txt will become /tmp/foo
   *
   *  However, in cases of multi-layered extension, only the outer extension will be stripped:
   *  /tmp/foo.txt.bar will become /tmp/foo.txt
   *
   *  If there is no extension then path is unmodified /tmp/foo will remain /tmp/foo.
   *
   *  Additionally, hidden files with just a value like `.bashrc` are not considered
   *  to be extensions.
   *  */
  fun stripOutermostExtension(): FilePath

  /** Add extension and returns result as FilePath.
   *  The current instance is unchanged.
   *
   *  Example of adding extension:
   *  - /tmp/foo with extensionToAdd "txt" will become /tmp/foo.txt
   *  - /tmp/foo.txt with extensionToAdd "bar" will become /tmp/foo.txt.bar
   *
   *  */
  fun addExtension(extensionToAdd: String): FilePath

  fun addExtension(fileExtension: FileExtension) = addExtension(fileExtension.value)

  fun toFile(): File

  fun toDirectory(): Directory

  fun contains(str: String): Boolean

  /** Returns the parent path.
   *  Returns null if there is no parent path ('/' does not have a parent path). */
  fun parent(): FilePath?

  /** Get the relative path to parent directory.
   *
   *  For example /d1/d2/d3/f1 path with /d1/d2 will result in d3/f1 */
  fun relativeTo(pathOfParent: FilePath): FilePath {
    val parentAbsolute = pathOfParent.absoluteNormalizedPathStr
    val thisAbsolute = this.absoluteNormalizedPathStr

    if (!thisAbsolute.startsWith(parentAbsolute)) {
      throw AsgardPathException(
        MessageWithValues(
          "Cannot strip parent path from path that does not start with parent path",
          Val(parentAbsolute, ValType.FILE_PATH_STRING, "parent path"),
          Val(thisAbsolute, ValType.FILE_PATH_STRING, "absolute path"),
        ),
      )
    }

    if (thisAbsolute == parentAbsolute) {
      throw AsgardPathException(
        MessageWithValues(
          "Cannot derive relative path when parent path is identical to current path",
          Val(parentAbsolute, ValType.FILE_PATH_STRING, "parent path"),
        ),
      )
    }

    val uncleanResult = thisAbsolute.substring(parentAbsolute.length)
    return filePath(removeLeadingSeparator(uncleanResult))
  }

  /**
   * Strictly prefixed resolution will prefix the base path even if the subpath has
   * fully resolved syntax, example
   *
   * (/tmp, /etc/hosts) -> /tmp/etc/hosts
   * */
  fun resolveStrictlyPrefixed(subPath: FilePath): FilePath

  fun resolveStrictlyPrefixed(subPath: String): FilePath = resolveStrictlyPrefixed(filePath(subPath))

  fun exists(): Boolean

  fun verifyExists(): FilePath

  fun verifyDoesNotExists(): FilePath

  companion object
}

private val PATH_SEPARATOR: Char =
  when (SimplifiedOS.CURRENT) {
    SimplifiedOS.Unixy -> '/'
    SimplifiedOS.Windows -> '\\'
  }

private fun removeLeadingSeparator(uncleanResult: String): String {
  if (uncleanResult.startsWith(PATH_SEPARATOR)) {
    return uncleanResult.substring(1)
  }
  return uncleanResult
}

fun FilePath.toVal(): Val = Val(this, ValType.FILE_PATH_TYPED)
