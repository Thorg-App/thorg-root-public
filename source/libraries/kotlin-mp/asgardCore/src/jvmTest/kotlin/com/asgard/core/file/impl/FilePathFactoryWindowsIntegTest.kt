package com.asgard.core.file.impl

import com.asgard.core.exception.base.AsgardBaseException
import com.asgard.core.exception.surface.AsgardVerifyException
import com.asgard.core.file.directory
import com.asgard.core.file.impl.FilePathFactory.Companion.createPathRelativeToDir
import com.asgard.core.platform.SimplifiedOS
import com.asgard.testTools.TestEnvVarUtil
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.isIntegTestEnabled
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.shouldBe

@OptIn(ExperimentalKotest::class)
class FilePathFactoryWindowsIntegTest :
  AsgardDescribeSpec({

    describe("FilePathFactoryWindowsIntegTest").config(
      isIntegTestEnabled(
        simplifiedOSSpecific = SimplifiedOS.Windows,
      ),
    ) {

      val thorgRoot = TestEnvVarUtil.getEnvVariableOrThrow("THORG_ROOT")
      val asgardCorePath = "$thorgRoot\\source\\libraries\\kotlin-mp\\asgardCore"

      describe("createPath") {

        val expectedPath = "$asgardCorePath\\path\\to\\file.txt"

        it("should create a correct path from given segments") {
          // Arrange
          val segments = arrayOf("path", "to", "file.txt")
          println("expectedPath: $expectedPath")

          // Act
          val result = FilePathFactory.createPath(*segments)

          // Assert
          result.absoluteNormalizedPathStr shouldBe expectedPath
        }

        it("should throw on empty path segments") {
          // Arrange
          val segments = arrayOf("", "path", "", "to", "file.txt")

          shouldThrow<AsgardVerifyException> {
            FilePathFactory.createPath(*segments)
          }
        }

        it("should normalize the path correctly") {
          // Arrange
          val segments = arrayOf("path", ".", "to", "file.txt")

          // Act
          val result = FilePathFactory.createPath(*segments)

          // Assert
          result.absoluteNormalizedPathStr shouldBe expectedPath
        }

        it("WHEN single absolute path THEN returns that path") {
          val result = FilePathFactory.createPath("C:\\absolute\\path\\to\\file.txt")
          result.absoluteNormalizedPathStr shouldBe "C:\\absolute\\path\\to\\file.txt"
        }

        it("WHEN single relative path starting with .\\ THEN resolves relative to working directory") {
          val result = FilePathFactory.createPath(".\\path\\to\\file.txt")
          result.absoluteNormalizedPathStr shouldBe "$asgardCorePath\\path\\to\\file.txt"
        }

        it("WHEN path has trailing slash THEN trailing slash is removed") {
          val result = FilePathFactory.createPath("C:\\some\\path\\")
          result.absoluteNormalizedPathStr shouldBe "C:\\some\\path"
        }

        it("WHEN path is root drive THEN trailing slash is preserved") {
          val result = FilePathFactory.createPath("C:\\")
          result.absoluteNormalizedPathStr shouldBe "C:\\"
        }

        it("WHEN path contains .. navigation THEN normalizes correctly") {
          val result = FilePathFactory.createPath("C:\\some\\path\\..\\other")
          result.absoluteNormalizedPathStr shouldBe "C:\\some\\other"
        }

        it("WHEN multiple segments with .. navigation THEN normalizes correctly") {
          val segments = arrayOf("path", "subdir", "..", "to", "file.txt")
          val result = FilePathFactory.createPath(*segments)
          result.absoluteNormalizedPathStr shouldBe "$asgardCorePath\\path\\to\\file.txt"
        }

        // Windows-specific tests
        it("WHEN path uses forward slashes THEN normalizes to backslashes") {
          val result = FilePathFactory.createPath("C:/some/path/to/file.txt")
          result.absoluteNormalizedPathStr shouldBe "C:\\some\\path\\to\\file.txt"
        }

        it("WHEN path mixes forward and backward slashes THEN normalizes to backslashes") {
          val result = FilePathFactory.createPath("C:\\some/path\\to/file.txt")
          result.absoluteNormalizedPathStr shouldBe "C:\\some\\path\\to\\file.txt"
        }

        it("WHEN different drive letters THEN preserves drive letter") {
          val result = FilePathFactory.createPath("D:\\data\\files")
          result.absoluteNormalizedPathStr shouldBe "D:\\data\\files"
        }

        it("WHEN lowercase drive letter THEN normalizes to uppercase") {
          val result = FilePathFactory.createPath("c:\\path\\to\\file")
          // Note: Windows may normalize drive letter to uppercase
          result.absoluteNormalizedPathStr shouldBe "C:\\path\\to\\file"
        }
      }

      describe("createPathRelativeToDir") {
        val directory = directory("C:\\some\\directory")

        it("WHEN relativePath is a single directory THEN it creates a normalized FilePath including that directory") {
          val filePath = createPathRelativeToDir(directory, "subdir")
          filePath.absoluteNormalizedPathStr shouldBe "C:\\some\\directory\\subdir"
        }

        it("WHEN relativePath consists of multiple components THEN it creates a normalized FilePath including all components") {
          val filePath = createPathRelativeToDir(directory, "subdir", "subsubdir", "file.txt")
          filePath.absoluteNormalizedPathStr shouldBe "C:\\some\\directory\\subdir\\subsubdir\\file.txt"
        }

        it("WHEN relativePath includes navigation up THEN it creates a normalized FilePath resolving '..' properly") {
          val filePath = createPathRelativeToDir(directory, "..\\anotherdir")
          filePath.absoluteNormalizedPathStr shouldBe "C:\\some\\anotherdir"
        }

        it("WHEN relativePath contains . current directory THEN normalizes correctly") {
          val filePath = createPathRelativeToDir(directory, "subdir", ".", "file.txt")
          filePath.absoluteNormalizedPathStr shouldBe "C:\\some\\directory\\subdir\\file.txt"
        }

        it("WHEN relativePath has multiple .. navigations THEN normalizes correctly") {
          val filePath = createPathRelativeToDir(directory, "a", "b", "..", "..", "c")
          filePath.absoluteNormalizedPathStr shouldBe "C:\\some\\directory\\c"
        }

        // Windows-specific tests
        it("WHEN relativePath uses forward slashes THEN normalizes to backslashes") {
          val filePath = createPathRelativeToDir(directory, "subdir/file.txt")
          filePath.absoluteNormalizedPathStr shouldBe "C:\\some\\directory\\subdir\\file.txt"
        }

        it("WHEN relativePath mixes slashes THEN normalizes to backslashes") {
          val filePath = createPathRelativeToDir(directory, "subdir\\nested/file.txt")
          filePath.absoluteNormalizedPathStr shouldBe "C:\\some\\directory\\subdir\\nested\\file.txt"
        }
      }

      describe("addToPath") {
        it("WHEN simple value THEN add to path") {
          val path = "C:\\tmp\\foo"
          val filePath = FilePathImpl(path)
          val result = FilePathFactory.addToPath(filePath, "bar")
          result.absoluteNormalizedPathStr shouldBe "C:\\tmp\\foo\\bar"
        }

        it("WHEN .\\prefixed THEN add to path") {
          val path = "C:\\tmp\\foo"
          val filePath = FilePathImpl(path)
          val result = FilePathFactory.addToPath(filePath, ".\\bar")
          result.absoluteNormalizedPathStr shouldBe "C:\\tmp\\foo\\bar"
        }

        it("WHEN drive letter prefixed THEN throw") {
          val path = "C:\\tmp\\foo"
          val filePath = FilePathImpl(path)
          shouldThrow<AsgardBaseException> {
            FilePathFactory.addToPath(filePath, "D:\\bar")
          }
        }

        it("WHEN path contains .. navigation THEN normalizes correctly") {
          val filePath = FilePathImpl("C:\\tmp\\foo\\bar")
          val result = FilePathFactory.addToPath(filePath, "..\\baz")
          result.absoluteNormalizedPathStr shouldBe "C:\\tmp\\foo\\baz"
        }

        it("WHEN adding nested path THEN creates full path") {
          val filePath = FilePathImpl("C:\\tmp")
          val result = FilePathFactory.addToPath(filePath, "a\\b\\c")
          result.absoluteNormalizedPathStr shouldBe "C:\\tmp\\a\\b\\c"
        }

        // Windows-specific tests
        it("WHEN adding path with forward slashes THEN normalizes to backslashes") {
          val filePath = FilePathImpl("C:\\tmp\\foo")
          val result = FilePathFactory.addToPath(filePath, "bar/baz")
          result.absoluteNormalizedPathStr shouldBe "C:\\tmp\\foo\\bar\\baz"
        }

        it("WHEN adding path with ./prefix (forward slash) THEN normalizes correctly") {
          val filePath = FilePathImpl("C:\\tmp\\foo")
          val result = FilePathFactory.addToPath(filePath, "./bar")
          result.absoluteNormalizedPathStr shouldBe "C:\\tmp\\foo\\bar"
        }

        it("WHEN adding path with mixed slashes THEN normalizes to backslashes") {
          val filePath = FilePathImpl("C:\\tmp")
          val result = FilePathFactory.addToPath(filePath, "a/b\\c")
          result.absoluteNormalizedPathStr shouldBe "C:\\tmp\\a\\b\\c"
        }
      }

      describe("Windows drive root handling") {
        // These tests verify the fix for the bug where "C:\" was incorrectly handled.
        // On Windows:
        // - "C:\" (with backslash) = absolute path to root of drive C
        // - "C:" (without backslash) = relative path to current directory on drive C

        it("WHEN FilePath is drive root THEN name returns drive root") {
          val filePath = FilePathFactory.createPath("C:\\")
          filePath.name shouldBe "C:\\"
        }

        it("WHEN FilePath is drive root with lowercase letter THEN name returns normalized drive root") {
          val filePath = FilePathFactory.createPath("c:\\")
          filePath.name shouldBe "C:\\"
        }

        it("WHEN FilePath is different drive root THEN name returns that drive root") {
          val filePath = FilePathFactory.createPath("D:\\")
          filePath.name shouldBe "D:\\"
        }

        it("WHEN FilePath is drive root THEN absoluteNormalizedPathStr preserves trailing backslash") {
          val filePath = FilePathFactory.createPath("C:\\")
          filePath.absoluteNormalizedPathStr shouldBe "C:\\"
        }

        it("WHEN creating path from drive root multiple times THEN result is consistent") {
          // This tests the full chain: createPath -> absoluteNormalizedPathStr -> createPath
          val filePath1 = FilePathFactory.createPath("C:\\")
          val filePath2 = FilePathFactory.createPath(filePath1.absoluteNormalizedPathStr)
          filePath2.absoluteNormalizedPathStr shouldBe "C:\\"
          filePath2.name shouldBe "C:\\"
        }
      }
    }
  })
