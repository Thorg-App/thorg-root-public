package com.thorg.testsetup

import com.asgard.core.file.FilePath
import com.asgard.core.file.impl.DirectoryImpl
import com.asgard.core.util.envDirectory

/**
 *  ${THORG_KOTLIN_MP_ROOT:?}/thorgCore directory */
class ThorgCoreDirectory private constructor(
  filePath: FilePath,
) : DirectoryImpl(filePath) {
  companion object {
    // lazy instance
    val INSTANCE: ThorgCoreDirectory by lazy {
      ThorgCoreDirectory(
        envDirectory("THORG_KOTLIN_MP_ROOT")
          .resolve("thorgCore")
          .path,
      )
    }
  }
}

class ThorgCoreCommonTestResourcesDirectory private constructor(
  filePath: FilePath,
) : DirectoryImpl(filePath) {
  companion object {
    // lazy instance
    val INSTANCE: ThorgCoreCommonTestResourcesDirectory by lazy {
      ThorgCoreCommonTestResourcesDirectory(
        ThorgCoreDirectory.INSTANCE.path
          .resolveStrictlyPrefixed("src")
          .resolveStrictlyPrefixed("commonTest")
          .resolveStrictlyPrefixed("resources"),
      )
    }
  }
}
