package com.asgard.testTools.impl

import com.asgard.core.file.Directory
import com.asgard.core.file.File
import com.asgard.testTools.TestReader
import kotlin.reflect.KClass

expect class TestReaderImpl(
  kClass: KClass<*>,
) : TestReader {
  override fun readTestFile(fileName: String): String

  override fun getTestDir(dirName: String): Directory

  companion object {
    fun readTestFile(
      fileName: String,
      kClass: KClass<*>,
    ): String

    fun getTestFile(
      fileName: String,
      kClass: KClass<*>,
    ): File

    fun getTestDir(
      dirName: String,
      kClass: KClass<*>,
    ): Directory
  }
}
