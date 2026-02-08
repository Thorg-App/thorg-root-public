package com.asgard.core.file.impl

import com.asgard.AsgardEnvironment
import com.asgard.core.exception.base.AsgardBaseException
import com.asgard.core.exception.surface.AsgardVerifyException
import com.asgard.core.file.directory
import com.asgard.core.file.impl.FilePathFactory.Companion.createPathRelativeToDir
import com.asgard.core.platform.SimplifiedOS
import com.asgard.core.testTools.getTmpDirRootCanonical
import com.asgard.testTools.TestEnvVarUtil
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.isIntegTestEnabled
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.shouldBe

@OptIn(ExperimentalKotest::class)
class FilePathFactoryUnixyIntegTest :
  AsgardDescribeSpec({

    describe("FilePathFactoryUnixyIntegTest").config(
      isIntegTestEnabled(
        simplifiedOSSpecific = SimplifiedOS.Unixy,
      ),
    ) {
      val tmpDir = getTmpDirRootCanonical()

      val thorgRoot = TestEnvVarUtil.getEnvVariableOrThrow("THORG_ROOT")
      val asgardCorePath = "$thorgRoot/source/libraries/kotlin-mp/asgardCore"

      describe("createPath") {

        val expectedPath = "$asgardCorePath/path/to/file.txt"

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
          val result = FilePathFactory.createPath("/absolute/path/to/file.txt")
          result.absoluteNormalizedPathStr shouldBe "/absolute/path/to/file.txt"
        }

        it("WHEN single relative path starting with ./ THEN resolves relative to working directory") {
          val result = FilePathFactory.createPath("./path/to/file.txt")
          result.absoluteNormalizedPathStr shouldBe "$asgardCorePath/path/to/file.txt"
        }

        it("WHEN path has trailing slash THEN trailing slash is removed") {
          val result = FilePathFactory.createPath("/some/path/")
          result.absoluteNormalizedPathStr shouldBe "/some/path"
        }

        it("WHEN path is root / THEN trailing slash is preserved") {
          val result = FilePathFactory.createPath("/")
          result.absoluteNormalizedPathStr shouldBe "/"
        }

        it("WHEN path contains .. navigation THEN normalizes correctly") {
          val result = FilePathFactory.createPath("/some/path/../other")
          result.absoluteNormalizedPathStr shouldBe "/some/other"
        }

        it("WHEN multiple segments with .. navigation THEN normalizes correctly") {
          val segments = arrayOf("path", "subdir", "..", "to", "file.txt")
          val result = FilePathFactory.createPath(*segments)
          result.absoluteNormalizedPathStr shouldBe "$asgardCorePath/path/to/file.txt"
        }
      }

      describe("createPathRelativeToDir") {
        val directory = directory("/some/directory")

        it("WHEN relativePath is a single directory THEN it creates a normalized FilePath including that directory") {
          val filePath = createPathRelativeToDir(directory, "subdir")
          filePath.absoluteNormalizedPathStr shouldBe "/some/directory/subdir"
        }

        it("WHEN relativePath consists of multiple components THEN it creates a normalized FilePath including all components") {
          val filePath = createPathRelativeToDir(directory, "subdir", "subsubdir", "file.txt")
          filePath.absoluteNormalizedPathStr shouldBe "/some/directory/subdir/subsubdir/file.txt"
        }

        it("WHEN relativePath includes navigation up THEN it creates a normalized FilePath resolving '..' properly") {
          val filePath = createPathRelativeToDir(directory, "../anotherdir")
          filePath.absoluteNormalizedPathStr shouldBe "/some/anotherdir"
        }

        it("WHEN relativePath contains . current directory THEN normalizes correctly") {
          val filePath = createPathRelativeToDir(directory, "subdir", ".", "file.txt")
          filePath.absoluteNormalizedPathStr shouldBe "/some/directory/subdir/file.txt"
        }

        it("WHEN relativePath has multiple .. navigations THEN normalizes correctly") {
          val filePath = createPathRelativeToDir(directory, "a", "b", "..", "..", "c")
          filePath.absoluteNormalizedPathStr shouldBe "/some/directory/c"
        }
      }

      describe("addToPath") {
        it("WHEN simple value THEN add to path") {
          val path = "$tmpDir/foo"
          val filePath = FilePathImpl(path)
          val result = FilePathFactory.addToPath(filePath, "bar")
          result.absoluteNormalizedPathStr shouldBe "$tmpDir/foo/bar"
        }

        it("WHEN ./prefixed THEN add to path") {
          val path = "$tmpDir/foo"
          val filePath = FilePathImpl(path)
          val result = FilePathFactory.addToPath(filePath, "./bar")
          result.absoluteNormalizedPathStr shouldBe "$tmpDir/foo/bar"
        }

        it("WHEN path contains .. navigation THEN normalizes correctly") {
          val filePath = FilePathImpl("$tmpDir/foo/bar")
          val result = FilePathFactory.addToPath(filePath, "../baz")
          result.absoluteNormalizedPathStr shouldBe "$tmpDir/foo/baz"
        }

        it("WHEN adding nested path THEN creates full path") {
          val filePath = FilePathImpl(tmpDir)
          val result = FilePathFactory.addToPath(filePath, "a/b/c")
          result.absoluteNormalizedPathStr shouldBe "$tmpDir/a/b/c"
        }

        it("WHEN absolute subpath THEN throw") {
          val filePath = FilePathImpl("$tmpDir/foo")

          shouldThrow<AsgardBaseException> {
            FilePathFactory.addToPath(filePath, "/etc/passwd")
          }
        }
      }
    }
  })
