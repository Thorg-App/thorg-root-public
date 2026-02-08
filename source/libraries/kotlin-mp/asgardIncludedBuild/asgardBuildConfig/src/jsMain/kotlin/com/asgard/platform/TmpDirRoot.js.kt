package com.asgard.platform

actual fun getTmpDirRoot(): String {
  // JS stub: asgardBuildConfig's filePathRoots is only used in JVM context.
  // If this is called, it indicates an architectural issue that should be addressed.
  error(
    "getTmpDirRoot() is not implemented for JS. " +
      "asgardBuildConfig.filePathRoots should only be accessed from JVM context.",
  )
}
