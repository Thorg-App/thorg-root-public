package com.thorg.test.integsetup

import com.asgard.core.file.Directory
import com.asgard.core.file.File
import com.asgard.core.file.impl.DirectoryImpl
import com.asgard.core.file.impl.FileImpl
import com.asgard.testTools.TestEnvVarUtil
import com.google.common.base.Verify
import com.thorg.test.ThorgCoreTestFileProviderV1
import java.nio.file.Path
import java.nio.file.Paths
import kotlin.io.path.absolutePathString

private var testFileProviderV1: ThorgCoreTestFileProviderV1? = null

/**
 * This implementation will look for test files within 'thorgCore/testFiles' directory.
 * */
class ThorgCoreTestFileProviderV1JVM : ThorgCoreTestFileProviderV1 {
  companion object {
    fun instance(): ThorgCoreTestFileProviderV1 {
      if (testFileProviderV1 == null) {
        testFileProviderV1 = ThorgCoreTestFileProviderV1JVM()
      }
      return testFileProviderV1!!
    }
  }

  override fun getTestFile(
    folderName: String,
    fileName: String,
  ): File {
    val testFileDir = getTestFileDir()

    val testFile = getTestFile(testFileDir, folderName, fileName)

    return FileImpl(testFile.toString())
  }

  override fun getTestFolder(folderName: String): Directory = DirectoryImpl(getTestFileDir().resolve(folderName).absolutePathString())

  private fun getTestFileDir(): Path {
    val thorgRoot = TestEnvVarUtil.getEnvVariableOrThrow("THORG_ROOT")

    val testFileDir = Paths.get(thorgRoot, "source/libraries/kotlin-mp/thorgCore/testFiles")

    Verify.verify(
      testFileDir.toFile().exists(),
      "Could not find test file directory at path: $testFileDir",
    )
    return testFileDir
  }

  private fun getTestFile(
    testFileDir: Path,
    folderName: String,
    fileName: String,
  ): Path {
    val testFile = Paths.get(testFileDir.toString(), folderName, fileName)

    Verify.verify(
      testFile.toFile().exists(),
      "Could not find test file at path: $testFile",
    )

    return testFile
  }
}
