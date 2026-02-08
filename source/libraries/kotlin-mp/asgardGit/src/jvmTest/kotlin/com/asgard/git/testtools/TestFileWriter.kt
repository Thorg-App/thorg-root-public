package com.asgard.git.testtools

import java.io.File

class TestFileWriter {
  companion object {
    fun writeToFile(
      filePath: String,
      content: String,
    ) {
      val file = File(filePath)

      file.writeText(content)
    }

    fun readFile(filePath: String): String {
      val file = File(filePath)

      return file.readText()
    }
  }
}
