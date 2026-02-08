package com.asgard.testTools.impl

import com.asgard.core.file.Directory
import com.asgard.core.file.File
import com.asgard.core.file.directory
import com.asgard.core.file.file
import com.asgard.testTools.TestReader
import java.nio.file.Paths
import kotlin.reflect.KClass

actual class TestReaderImpl actual constructor(
  private val kClass: KClass<*>,
) : TestReader {
  actual override fun readTestFile(fileName: String): String = readTestFile(fileName, kClass)

  actual override fun getTestDir(dirName: String): Directory = getTestDir(dirName, kClass)

  actual companion object {
    actual fun readTestFile(
      fileName: String,
      kClass: KClass<*>,
    ): String =
      (kClass.java.getResource("/$fileName")?.readText() ?: throw RuntimeException("File $fileName not found"))
        .replace("\r\n", "\n") // Normalize line endings for cross-platform test consistency

    actual fun getTestFile(
      fileName: String,
      kClass: KClass<*>,
    ): File = file(getTestFilePath(fileName, kClass.java))

    actual fun getTestDir(
      dirName: String,
      kClass: KClass<*>,
    ): Directory = directory(getTestFilePath(dirName, kClass.java))

    private fun getTestFilePath(
      fileName: String,
      clazz: Class<*>,
    ): String {
      val resourceUrl =
        clazz.getResource("/$fileName")
          ?: throw java.lang.RuntimeException("File $fileName not found")

      return Paths.get(resourceUrl.toURI()).toString()
    }
  }
}
