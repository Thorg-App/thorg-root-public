package com.asgard.testTools.file

import com.asgard.AsgardEnvironment
import com.asgard.core.file.FileExtension
import com.asgard.core.file.FilePath
import com.asgard.core.file.directory
import com.asgard.core.util.uuidFactory

object PathTestUtil {
  /**
   * Converts a path string to a safe string by replacing path separators and other
   * potentially problematic characters with underscores.
   *
   * This method replaces:
   * - Forward slashes (/) with underscores
   * - Backslashes (\) with underscores
   * - Colons (:) with underscores (for Windows drive letters)
   * - Other characters that might be problematic in file names
   *
   * @param path The path string to convert
   * @return A string with path separators replaced by underscores
   */
  fun unpath(path: String): String {
    return path
      .replace('/', '_')
      .replace('\\', '_')
      .replace(':', '_')
      .replace('<', '_')
      .replace('>', '_')
      .replace('"', '_')
      .replace('|', '_')
      .replace('?', '_')
      .replace('*', '_')
      .trim('_') // Remove leading/trailing underscores
      .replace(Regex("_{2,}"), "_") // Replace multiple consecutive underscores with single
  }
}

fun FilePath.unpath(): String = PathTestUtil.unpath(this.absoluteNormalizedPathStr)

fun FilePath.Companion.iDontExist(fileExtension: FileExtension? = null): FilePath {
  val basename = "i-dont-exist-" + uuidFactory().randomUUID()

  val fileName =
    if (fileExtension != null) {
      "$basename.${fileExtension.value}"
    } else {
      basename
    }

  return directory(AsgardEnvironment.filePathRoots.tmpDirRoot).resolve(fileName).path
}
