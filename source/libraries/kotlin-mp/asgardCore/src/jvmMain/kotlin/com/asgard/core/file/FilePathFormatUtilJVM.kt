package com.asgard.core.file

import com.asgard.core.platform.SimplifiedOS
import java.nio.file.Paths

actual fun getNormalizedPath(path: String): String {
  // Paths.get(".").normalize() returns empty string, but we want to preserve "."
  if (path == ".") {
    return "."
  }

  return Paths.get(path).normalize().toString()
}

actual fun getAbsoluteNormalizedPath(path: String): String {
  val normalized =
    Paths
      .get(path)
      .toAbsolutePath()
      .normalize()
      .toString()

  // This logic exists to ensure that Windows drive letters are uppercased.
  return if (normalized.length >= 2 && normalized[1] == ':') {
    normalized[0].uppercaseChar() + normalized.substring(1)
  } else {
    normalized
  }
}

private val WINDOWS_ROOT_REGEX = Regex("^[A-Za-z]:\\\\$")

actual fun isRootPath(path: String): Boolean =
  when (SimplifiedOS.CURRENT) {
    SimplifiedOS.Unixy -> path == "/"
    SimplifiedOS.Windows -> path.matches(WINDOWS_ROOT_REGEX)
  }
