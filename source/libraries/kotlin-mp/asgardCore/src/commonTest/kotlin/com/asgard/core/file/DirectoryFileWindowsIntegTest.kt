package com.asgard.core.file

import com.asgard.core.platform.SimplifiedOS
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.isIntegTestEnabled
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe

@OptIn(ExperimentalKotest::class)
class DirectoryFileWindowsIntegTest :
  AsgardDescribeSpec({

    describe("DirectoryFileWindowsTest").config(
      isIntegTestEnabled(
        SimplifiedOS.Windows,
      ),
    ) {
      describe("WHEN valid directory file") {
        val directoryFile = DirectoryFile(directory("C:\\temp"), "some-test-file")

        it("THEN relativePath is correct") {
          directoryFile.relativePath shouldBe "some-test-file"
        }

        it("THEN directory is correct") {
          directoryFile.directory.absoluteNormalizedPathStr shouldBe "C:\\temp"
        }

        it("THEN asFile resolves as expected") {
          directoryFile.asFile().absoluteNormalizedPathStr shouldBe "C:\\temp\\some-test-file"
        }
      }

      describe("WHEN directory file with nested relative path") {
        val directoryFile = DirectoryFile(directory("C:\\temp"), "nested\\path\\to\\file.txt")

        it("THEN relativePath preserves nested path") {
          directoryFile.relativePath shouldBe "nested\\path\\to\\file.txt"
        }

        it("THEN asFile resolves nested path correctly") {
          directoryFile.asFile().absoluteNormalizedPathStr shouldBe "C:\\temp\\nested\\path\\to\\file.txt"
        }
      }

      describe("data class behavior") {
        it("WHEN two DirectoryFile instances have same directory and relativePath THEN they are equal") {
          val file1 = DirectoryFile(directory("C:\\temp"), "file.txt")
          val file2 = DirectoryFile(directory("C:\\temp"), "file.txt")

          file1 shouldBe file2
        }

        it("WHEN two DirectoryFile instances have different relativePath THEN they are not equal") {
          val file1 = DirectoryFile(directory("C:\\temp"), "file1.txt")
          val file2 = DirectoryFile(directory("C:\\temp"), "file2.txt")

          file1 shouldNotBe file2
        }

        it("WHEN two DirectoryFile instances have different directories THEN they are not equal") {
          val file1 = DirectoryFile(directory("C:\\temp"), "file.txt")
          val file2 = DirectoryFile(directory("D:\\temp"), "file.txt")

          file1 shouldNotBe file2
        }

        it("WHEN two equal DirectoryFile instances THEN hashCodes are equal") {
          val file1 = DirectoryFile(directory("C:\\temp"), "file.txt")
          val file2 = DirectoryFile(directory("C:\\temp"), "file.txt")

          file1.hashCode() shouldBe file2.hashCode()
        }
      }

      describe("Windows-specific: directory on drive root") {
        val directoryFile = DirectoryFile(directory("C:\\"), "file.txt")

        it("THEN asFile resolves correctly from drive root") {
          directoryFile.asFile().absoluteNormalizedPathStr shouldBe "C:\\file.txt"
        }
      }

      describe("Windows-specific: path with spaces") {
        val directoryFile = DirectoryFile(directory("C:\\Program Files"), "my app\\config.txt")

        it("THEN relativePath preserves spaces") {
          directoryFile.relativePath shouldBe "my app\\config.txt"
        }

        it("THEN asFile resolves path with spaces correctly") {
          directoryFile.asFile().absoluteNormalizedPathStr shouldBe "C:\\Program Files\\my app\\config.txt"
        }
      }
    }
  })
