package com.asgard.testTools

import com.asgard.AsgardConstants
import com.asgard.AsgardEnvironment
import com.asgard.core.file.File
import com.asgard.core.file.directory
import com.asgard.core.file.impl.filePath
import java.util.*

/**
 * TODO: move to a more common Thorg Kotlin Library.
 */
class TestPathMaker private constructor() {
  companion object {
    fun getBrandNewFolderInTmpDir(): File {
      val directory =
        directory(
          filePath(
            AsgardEnvironment.filePathRoots.tmpDirRoot,
            AsgardConstants.TEST_FOLDER_NAME,
            // Using UUID to avoid collisions even if this method
            "test_folder_${System.currentTimeMillis()}_${UUID.randomUUID()}",
          ),
        )

      // mkdirs to avoid test failing on the path note being created.
      directory.mkdirs()

      return directory.toFile()
    }
  }
}
