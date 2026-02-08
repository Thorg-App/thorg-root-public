package com.benchmark.file.reading

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.file.File
import com.asgard.core.file.ShouldContinueReading
import com.asgard.core.file.file
import com.asgard.testTools.benchmarker.BenchMarkerJVM
import java.io.RandomAccessFile

data class FileWriterResult(
  val smallFile: File,
  val largeFile: File,
)

class SizedFileWriter {
  private val baseString = generateHundredByteString()

  private fun generateHundredByteString(): String {
    val content = "This is a test content string for benchmarking file operations. "
    return content.padEnd(99, 'X') + "\n"
  }

  fun createFiles(): FileWriterResult {
    val smallFile = createFile("/tmp/small_file_1mb.txt", 1024 * 1024)
    val largeFile = createFile("/tmp/large_file_1gb.txt", 1024 * 1024 * 1024L)

    return FileWriterResult(smallFile, largeFile)
  }

  private fun createFile(
    path: String,
    targetSizeBytes: Long,
  ): File {
    val file = file(path)
    file.delete()

    val stringLength = baseString.length
    val repetitions = (targetSizeBytes / stringLength).toInt()

    val content = StringBuilder()
    repeat(repetitions) {
      content.append(baseString)
    }

    file.writeText(content.toString())
    return file
  }
}

fun readLastLineUsingAsgardFile(file: File): String? {
  var string = ""
  file.readFromEnd {
    string = it
    ShouldContinueReading.STOP
  }

  return string.ifEmpty { null }
}

fun readLastLine(file: File): String? {
  val javaFile = java.io.File(file.absoluteNormalizedPathStr)
  if (!javaFile.exists() || javaFile.length() == 0L) {
    throw IllegalArgumentException("File does not exist or is empty: ${file.absoluteNormalizedPathStr}")
  }

  RandomAccessFile(javaFile, "r").use { raf ->
    var fileLength = raf.length()
    if (fileLength == 0L) return null

    val buffer = ByteArray(1024)
    var position = fileLength
    val lineBuilder = StringBuilder()
    var foundNewline = false

    while (position > 0 && !foundNewline) {
      val bytesToRead = minOf(buffer.size.toLong(), position).toInt()
      position -= bytesToRead
      raf.seek(position)
      raf.readFully(buffer, 0, bytesToRead)

      for (i in bytesToRead - 1 downTo 0) {
        val char = buffer[i].toInt().toChar()
        if (char == '\n') {
          if (lineBuilder.isNotEmpty()) {
            foundNewline = true
            break
          }
        } else if (char != '\r') {
          lineBuilder.append(char)
        }
      }
    }

    return lineBuilder.reverse().toString().takeIf { it.isNotEmpty() }
  }
}

@AnchorPoint("anchor_point.aZ7uksyPOGnllUvxqQKgQTpX")
suspend fun main(args: Array<String>) {
  val writer = SizedFileWriter()
  val result = writer.createFiles()

  println("Created files:")
  println("Small file (1MB): ${result.smallFile.absoluteNormalizedPathStr}")
  println("Large file (1GB): ${result.largeFile.absoluteNormalizedPathStr}")
  println("Small file size: ${result.smallFile.length()} bytes")
  println("Large file size: ${result.largeFile.length()} bytes")

  println("\nReading last lines:")
  val smallLastLine = readLastLine(result.smallFile)
  val largeLastLine = readLastLine(result.largeFile)

  println("Small file last line: '$smallLastLine'")
  println("Large file last line: '$largeLastLine'")
  val numberOfTimes = 10000

  BenchMarkerJVM
    .benchMark(
      iterations = numberOfTimes,
      description = "small file read last line",
    ) {
      val smallLastLine = readLastLine(result.smallFile)
    }.printFormattedTable()

  BenchMarkerJVM
    .benchMark(
      iterations = numberOfTimes,
      description = "large file read last line - raw java",
    ) {
      val largeLastLine = readLastLine(result.largeFile)
    }.printFormattedTable()

  BenchMarkerJVM
    .benchMark(
      iterations = numberOfTimes,
      description = "large file read last line - asgard file",
    ) {
      val largeLastLine = readLastLineUsingAsgardFile(result.largeFile)
    }.printFormattedTable()
}
