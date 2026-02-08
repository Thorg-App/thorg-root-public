package com.thorg.testsetup

import com.asgard.core.file.Directory
import com.asgard.core.file.File
import com.asgard.core.file.FilePath
import com.asgard.core.file.directory
import com.asgard.core.file.impl.filePath
import com.asgard.core.util.env
import com.asgard.testTools.impl.TestReaderImpl

class ThorgCoreTestFileReader {
  companion object {
    fun getTestFile(fileName: String): File = TestReaderImpl.getTestFile(fileName, ThorgCoreTestFileReader::class)

    /** Note if you need to do modifications to test data refer to [[getTestDirInSourceDir]] */
    fun getTestDir(name: String): Directory = TestReaderImpl.getTestDir(name, ThorgCoreTestFileReader::class)

    fun getTestDir(filePath: FilePath): Directory = getTestDir(filePath.absoluteNormalizedPathStr)

    /** [[getTestDir]]] will give the directory outside actual source code hierarchy. */
    fun getTestDirInSourceDir(name: String): Directory =
      directory(
        filePath(
          env("THORG_ROOT"),
          "source/libraries/kotlin-mp/thorgCore/src/jvmTest/resources",
          name,
        ),
      )
  }
}
