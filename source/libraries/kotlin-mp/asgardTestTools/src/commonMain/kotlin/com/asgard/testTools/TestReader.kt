package com.asgard.testTools

import com.asgard.core.file.Directory

interface TestReader {
  fun readTestFile(fileName: String): String

  fun getTestDir(dirName: String): Directory
}
