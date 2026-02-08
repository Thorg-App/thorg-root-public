package com.asgard.core.file

import com.asgard.AsgardEnvironment
import com.asgard.core.platform.SimplifiedOS
import com.asgard.core.testTools.getTmpDirRootCanonical
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.isIntegTestEnabled
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe

@OptIn(ExperimentalKotest::class)
class DirectoryFileUnixyIntegTest :
  AsgardDescribeSpec({

    describe("DirectoryFileTest").config(
      isIntegTestEnabled(
        SimplifiedOS.Unixy,
      ),
    ) {
      val tmpDir = getTmpDirRootCanonical()

      describe("WHEN valid directory file") {
        val directoryFile = DirectoryFile(directory(tmpDir), "some-test-file")

        it("THEN relativePath is correct") {
          directoryFile.relativePath shouldBe "some-test-file"
        }

        it("THEN directory is correct") {
          directoryFile.directory.absoluteNormalizedPathStr shouldBe tmpDir
        }

        it("THEN asFile resolves as expected") {
          directoryFile.asFile().absoluteNormalizedPathStr shouldBe "$tmpDir/some-test-file"
        }
      }

      describe("WHEN directory file with nested relative path") {
        val directoryFile = DirectoryFile(directory(tmpDir), "nested/path/to/file.txt")

        it("THEN relativePath preserves nested path") {
          directoryFile.relativePath shouldBe "nested/path/to/file.txt"
        }

        it("THEN asFile resolves nested path correctly") {
          directoryFile.asFile().absoluteNormalizedPathStr shouldBe "$tmpDir/nested/path/to/file.txt"
        }
      }

      describe("data class behavior") {
        it("WHEN two DirectoryFile instances have same directory and relativePath THEN they are equal") {
          val file1 = DirectoryFile(directory(tmpDir), "file.txt")
          val file2 = DirectoryFile(directory(tmpDir), "file.txt")

          file1 shouldBe file2
        }

        it("WHEN two DirectoryFile instances have different relativePath THEN they are not equal") {
          val file1 = DirectoryFile(directory(tmpDir), "file1.txt")
          val file2 = DirectoryFile(directory(tmpDir), "file2.txt")

          file1 shouldNotBe file2
        }

        it("WHEN two DirectoryFile instances have different directories THEN they are not equal") {
          val file1 = DirectoryFile(directory(tmpDir), "file.txt")
          val file2 = DirectoryFile(directory("/var"), "file.txt")

          file1 shouldNotBe file2
        }

        it("WHEN two equal DirectoryFile instances THEN hashCodes are equal") {
          val file1 = DirectoryFile(directory(tmpDir), "file.txt")
          val file2 = DirectoryFile(directory(tmpDir), "file.txt")

          file1.hashCode() shouldBe file2.hashCode()
        }
      }
    }
  })
