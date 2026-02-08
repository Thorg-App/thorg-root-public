package com.asgard.core.file.impl

import com.asgard.core.exception.surface.AsgardFileException
import com.asgard.core.file.ShouldContinueReading
import com.asgard.core.testTools.tmpFileInOutDirectory
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.isIntegTestEnabled
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.doubles.shouldBeGreaterThan
import io.kotest.matchers.shouldBe
import kotlin.system.measureTimeMillis

@OptIn(ExperimentalKotest::class)
class FileImplReadFromEndIntegTest :
  AsgardDescribeSpec({

    describe("readFromEnd").config(isIntegTestEnabled()) {

      it("GIVEN file with lines WHEN consumer returns false THEN stops reading") {
        val file = tmpFileInOutDirectory()
        file.writeText("line1\nline2\nline3\nline4")

        val readLines = mutableListOf<String>()
        file.readFromEnd { line ->
          readLines.add(line)
          if (line != "line3") ShouldContinueReading.CONTINUE else ShouldContinueReading.STOP
        }

        readLines shouldBe listOf("line4", "line3")
      }

      it("GIVEN file with lines WHEN consumer always returns true THEN reads all lines") {
        val file = tmpFileInOutDirectory()
        file.writeText("line1\nline2\nline3\nline4")

        val readLines = mutableListOf<String>()
        file.readFromEnd { line ->
          readLines.add(line)
          ShouldContinueReading.CONTINUE
        }

        readLines shouldBe listOf("line4", "line3", "line2", "line1")
      }

      it("GIVEN empty file WHEN reading from end THEN no lines are read") {
        val file = tmpFileInOutDirectory()
        file.writeText("")

        val readLines = mutableListOf<String>()
        file.readFromEnd { line ->
          readLines.add(line)
          ShouldContinueReading.CONTINUE
        }

        readLines shouldBe emptyList()
      }

      it("GIVEN single line file WHEN reading from end THEN reads single line") {
        val file = tmpFileInOutDirectory()
        file.writeText("single line")

        val readLines = mutableListOf<String>()
        file.readFromEnd { line ->
          readLines.add(line)
          ShouldContinueReading.CONTINUE
        }

        readLines shouldBe listOf("single line")
      }

      it("GIVEN file that does not exist WHEN reading from end THEN throws exception") {
        val file = tmpFileInOutDirectory()
        // Don't create the file

        shouldThrow<AsgardFileException> {
          file.readFromEnd { ShouldContinueReading.CONTINUE }
        }
      }

      it("GIVEN file with platform-specific line separators WHEN reading from end THEN handles System.lineSeparator correctly") {
        val file = tmpFileInOutDirectory()
        val lineSeparator = System.lineSeparator()

        // Create file content using System.lineSeparator()
        val content = "first line${lineSeparator}second line${lineSeparator}third line${lineSeparator}fourth line"
        file.writeText(content)

        val readLines = mutableListOf<String>()
        file.readFromEnd { line ->
          readLines.add(line)
          ShouldContinueReading.CONTINUE
        }

        readLines shouldBe listOf("fourth line", "third line", "second line", "first line")
      }

      it("GIVEN large file WHEN reading last 10 lines THEN is much faster than reading entire file") {
        val file = tmpFileInOutDirectory()

        // Create a large file with 1,000,000 lines (about 100 chars per line = ~100MB)
        //
        // Loop over a range from 1 to 1000 (inclusive)
        for (i in 1..1000) {

          val lines =
            (1..1000).map {
              val lineNumber = it + (i - 1) * 1000
              "This is line number [$lineNumber] with some additional text to make it longer with about 100 chars"
            }

          file.appendText(lines.joinToString("\n"))
        }

        // Measure time to read entire file
        val fullReadTime =
          measureTimeMillis {
            file.readText()
          }

        // Measure time to read last 10 lines
        val readLines = mutableListOf<String>()
        val partialReadTime =
          measureTimeMillis {
            file.readFromEnd { line ->
              readLines.add(line)
              if (readLines.size < 10) ShouldContinueReading.CONTINUE else ShouldContinueReading.STOP
            }
          }

        // Verify we got the last 10 lines
        readLines.size shouldBe 10
        readLines[0] shouldBe "This is line number [1000000] with some additional text to make it longer with about 100 chars"

        // Performance assertion: reading 10 lines from end should be much faster
        // Allow some tolerance for performance variations, but expect at least 10x improvement
        val speedupRatio = fullReadTime.toDouble() / partialReadTime.toDouble()
        println("Full read time: ${fullReadTime}ms, Partial read time: ${partialReadTime}ms, Speedup: ${speedupRatio}x")

        // Conservative performance check - should be at least 10x faster
        speedupRatio shouldBeGreaterThan 10.0
      }
    }
  })
