package com.asgard.testTools

import com.asgard.AsgardConstants
import com.asgard.AsgardEnvironment
import com.asgard.core.file.Directory
import com.asgard.core.file.directory
import com.asgard.core.file.impl.filePath
import com.asgard.core.util.system
import com.asgard.core.util.uuidFactory

private var instance: TestPathMakerV2? = null

class TestPathMakerV2(
  private val rootTmpDir: String = AsgardEnvironment.filePathRoots.tmpDirRoot,
) {
  companion object {
    fun instance(): TestPathMakerV2 {
      if (instance == null) {
        instance = TestPathMakerV2()
      }
      return instance!!
    }
  }

  fun getBrandNewFolderInTmpDir(
    prefix: String = "",
    mkdirs: Boolean = false,
  ): Directory {
    val testFolderName = getUniqueTestFolderName(prefix)

    val directory = getFolderInTmpDir(testFolderName.toString())

    if (mkdirs) {
      directory.mkdirs()
    }

    return directory
  }

  fun getFolderInTmpDir(folderName: String): Directory {
    // Presuming that /tmp directory is always accessible,
    // as well as will be automatically cleaned up by OS.
    return directory(
      filePath(
        rootTmpDir,
        AsgardConstants.TEST_FOLDER_NAME,
        folderName,
      ),
    )
  }

  private fun getUniqueTestFolderName(prefix: String): StringBuilder {
    val testFolderName = StringBuilder()
    testFolderName.append(prefix)
    appendUniqueSuffix(testFolderName)
    return testFolderName
  }

  private fun appendUniqueSuffix(testFolderName: StringBuilder) {
    testFolderName.append("_")

    // Using milliseconds for nicer sorting.
    testFolderName.append(system().currentTimeMillis().toString())

    testFolderName.append("_")

    // Add part of UUID to make the collision very unlikely.
    // While keeping the file name relatively short.
    testFolderName.append(uuidFactory().randomUUID().substring(0, 8))
  }
}

fun testPathMaker(): TestPathMakerV2 = TestPathMakerV2()
