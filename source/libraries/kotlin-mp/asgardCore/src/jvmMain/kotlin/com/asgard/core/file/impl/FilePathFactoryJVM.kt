package com.asgard.core.file.impl

import com.asgard.core.data.value.MessageWithValues
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.file.Directory
import com.asgard.core.file.FilePath
import com.asgard.core.file.getNormalizedPath
import com.asgard.core.file.isRootPath
import com.asgard.core.platform.SimplifiedOS
import com.asgard.core.util.verify
import java.nio.file.Paths

class FilePathFactory {
  companion object {
    val fileSeparator = SimplifiedOS.CURRENT.fileSeparator
    val fileSeparatorAsString = fileSeparator.toString()

    fun createPath(vararg path: String): FilePath {
      verifyPathSegments(path)

      val completePath =
        when {
          // Single path segment scenarios
          path.size == 1 -> {
            getNormalizedPath(path.first())
          }

          // Multiple path segments
          else -> {
            constructPathString(path)
          }
        }

      return FilePathImpl(cleanUpTrailingSlash(completePath))
    }

    fun createPathRelativeToDir(
      directory: Directory,
      vararg relativePath: String,
    ): FilePath {
      // Construct the relative path.
      val relativePathString = constructPathString(relativePath)

      // Resolve the relative path against the directory.
      val fullPath = Paths.get(directory.absoluteNormalizedPathStr, relativePathString)

      // Convert the result back to FilePath.
      return createPath(fullPath.toString())
    }

    private fun constructPathString(path: Array<out String>): String =
      Paths
        .get("", *path)
        .toString()

    private fun cleanUpTrailingSlash(completePath: String): String {
      // Preserve trailing slash/backslash for filesystem roots
      // On Windows, "C:" without trailing backslash is a RELATIVE path (current dir on drive C)
      // while "C:\" is an ABSOLUTE path to the root of drive C
      if (isRootPath(completePath)) {
        return completePath
      }

      return completePath.trimEnd(fileSeparator)
    }

    private fun verifyPathSegments(path: Array<out String>) {
      path.forEach {
        verify(it.isNotEmpty()) {
          MessageWithValues(
            "Path cannot be empty",
            Val(it, ValType.FILE_PATH_STRING),
          )
        }
      }
    }

    fun addToPath(
      currentPath: FilePath,
      pathToAdd: String,
    ): FilePath = currentPath.resolveStrictlyPrefixed(filePath(pathToAdd))
  }
}
