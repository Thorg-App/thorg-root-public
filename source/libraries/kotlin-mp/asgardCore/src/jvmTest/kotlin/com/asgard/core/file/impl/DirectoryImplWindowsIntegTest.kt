package com.asgard.core.file.impl

import com.asgard.core.exception.base.AsgardBaseException
import com.asgard.core.exception.surface.AsgardFileException
import com.asgard.core.exception.surface.AsgardVerifyException
import com.asgard.core.file.directory
import com.asgard.core.file.file
import com.asgard.core.file.toPathsList
import com.asgard.core.platform.SimplifiedOS
import com.asgard.core.util.system
import com.asgard.core.util.uuidFactory
import com.asgard.test.mock.Mocker.Companion.every
import com.asgard.test.mock.Mocker.Companion.mock
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.extensionMethods.setHiddenForCurrentOS
import com.asgard.testTools.isIntegTestEnabled
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.collections.shouldBeIn
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldNotBeIn
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.string.shouldContain
import java.nio.file.Files
import java.nio.file.Paths

@OptIn(ExperimentalKotest::class)
class DirectoryImplWindowsIntegTest :
  AsgardDescribeSpec({

    describe("DirectoryImplWindowsIntegTest").config(
      isIntegTestEnabled(simplifiedOSSpecific = SimplifiedOS.Windows),
    ) {
      // Use system temp directory for Windows compatibility
      val tempBaseDir = Files.createTempDirectory("dirImplWinTest").toString()

      afterSpec {
        try {
          Paths.get(tempBaseDir).toFile().deleteRecursively()
        } catch (e: Exception) {
          System.err.println("Failed to delete temp directory $tempBaseDir: ${e.message}")
        }
      }

      describe("WHEN valid directory") {
        val directory = DirectoryImpl(tempBaseDir)

        it("THEN path is correct") {
          directory.absoluteNormalizedPathStr shouldBe tempBaseDir
        }

        it("THEN name property returns directory name") {
          directory.name shouldBe Paths.get(tempBaseDir).fileName.toString()
        }

        it("THEN path property returns correct FilePath") {
          directory.path.absoluteNormalizedPathStr shouldBe tempBaseDir
        }

        it("THEN isHidden is false for non-hidden directory") {
          directory.isHidden shouldBe false
        }

        it("THEN resolveDirectory resolves as expected") {
          directory.resolveDirectory("some-directory").absoluteNormalizedPathStr shouldBe "$tempBaseDir\\some-directory"
        }

        it("THEN resolve(String) resolves file path as expected") {
          directory.resolve("some-file.txt").absoluteNormalizedPathStr shouldBe "$tempBaseDir\\some-file.txt"
        }

        it("THEN resolve(FilePath) resolves file path as expected") {
          val relativePath = filePath("nested\\some-file.txt")
          directory.resolve(relativePath).absoluteNormalizedPathStr shouldBe "$tempBaseDir\\nested\\some-file.txt"
        }
      }

      describe("WHEN hidden directory") {
        it("THEN isHidden is true for dot-prefixed directory") {
          // On Windows, our implementation uses Unix-style dot-prefix detection for cross-platform compatibility
          val hiddenDir = DirectoryImpl("$tempBaseDir\\${uuidFactory().randomUUID()}\\.hidden-dir")
          hiddenDir.mkdirs()

          hiddenDir.isHidden shouldBe true
        }
      }

      describe("WHEN I copyRecursivelyTo directory") {
        it("AND inputs are good THEN it gets copied recursively") {
          val directory = DirectoryImpl("$tempBaseDir\\${uuidFactory().randomUUID()}")

          directory.mkdirs()

          directory.resolve("file-1").writeText("1")
          directory.resolve("file-2").writeText("2")

          val subDir1 = directory.resolveDirectory("directory-1")
          subDir1
            .mkdirs()
            .resolve("file-3")
            .writeText("3")

          subDir1
            .resolveDirectory("directory-2")
            .mkdirs()
            .resolve("file-4")
            .writeText("4")

          val newDir = DirectoryImpl("$tempBaseDir\\${uuidFactory().randomUUID()}")
          directory.copyRecursivelyTo(newDir)

          newDir.resolve("file-1").readText() shouldBe "1"
          newDir.resolve("file-2").readText() shouldBe "2"
          newDir
            .resolveDirectory("directory-1")
            .resolve("file-3")
            .readText() shouldBe "3"
          newDir
            .resolveDirectory("directory-1")
            .resolveDirectory("directory-2")
            .resolve("file-4")
            .readText() shouldBe "4"
        }

        it("WHEN source does not exist THEN throw") {
          val directory = DirectoryImpl("$tempBaseDir\\${uuidFactory().randomUUID()}")

          val newDir = DirectoryImpl("$tempBaseDir\\${uuidFactory().randomUUID()}")

          shouldThrow<AsgardBaseException> {
            directory.copyRecursivelyTo(newDir)
          }
        }

        it("WHEN source exists BUT dest also exists THEN throw") {
          val directory = DirectoryImpl("$tempBaseDir\\${uuidFactory().randomUUID()}")
          directory.mkdirs()

          val newDir = DirectoryImpl("$tempBaseDir\\${uuidFactory().randomUUID()}")
          newDir.mkdirs()

          shouldThrow<AsgardBaseException> {
            directory.copyRecursivelyTo(newDir)
          }
        }
      }

      describe("toFile") {
        it("Should return correct file") {
          val directory = DirectoryImpl("$tempBaseDir\\${uuidFactory().randomUUID()}")
          directory.toFile().absoluteNormalizedPathStr shouldBe directory.absoluteNormalizedPathStr
        }
      }

      describe("deleteRecursively") {
        it("WHEN directory exists THEN it gets deleted") {
          val directory = DirectoryImpl("$tempBaseDir\\${uuidFactory().randomUUID()}")
          directory.mkdirs()

          directory.resolve("file-1").writeText("1")
          directory.resolve("file-2").writeText("2")

          val subDir1 = directory.resolveDirectory("directory-1")
          subDir1
            .mkdirs()
            .resolve("file-3")
            .writeText("3")

          subDir1
            .resolveDirectory("directory-2")
            .mkdirs()
            .resolve("file-4")
            .writeText("4")

          directory.deleteRecursively()

          directory.exists() shouldBe false
        }

        it("WHEN directory does not exist THEN it does not throw") {
          val directory = DirectoryImpl("$tempBaseDir\\${uuidFactory().randomUUID()}")

          directory.deleteRecursively()

          directory.exists() shouldBe false
        }
      }

      describe("verifyExists tests") {
        it("THEN throws exception if directory does not exist") {
          val directory = DirectoryImpl("$tempBaseDir\\${uuidFactory().randomUUID()}")

          shouldThrow<AsgardBaseException> {
            directory.verifyExists()
          }
        }

        it("THEN does not throw exception if directory exists") {
          val directory = DirectoryImpl("$tempBaseDir\\${uuidFactory().randomUUID()}")
          directory.mkdirs()

          directory.verifyExists()
        }

        it("THEN returns same instance for chaining") {
          val directory = DirectoryImpl("$tempBaseDir\\${uuidFactory().randomUUID()}")
          directory.mkdirs()

          val result = directory.verifyExists()

          result shouldBe directory
        }
      }

      describe("verifyDoesNotExist() tests") {
        it("THEN throws exception if directory exists") {
          val directory = DirectoryImpl("$tempBaseDir\\${uuidFactory().randomUUID()}")
          directory.mkdirs()

          shouldThrow<AsgardBaseException> {
            directory.verifyDoesNotExist()
          }
        }

        it("THEN does not throw exception if directory does not exist") {
          val directory = DirectoryImpl("$tempBaseDir\\${uuidFactory().randomUUID()}")

          directory.verifyDoesNotExist()
        }

        it("THEN returns same instance for chaining") {
          val directory = DirectoryImpl("$tempBaseDir\\${uuidFactory().randomUUID()}")

          val result = directory.verifyDoesNotExist()

          result shouldBe directory
        }
      }

      describe("verifyEmptyOrDoesNotExist") {
        it("WHEN does not exist THEN no-op") {
          val directory = DirectoryImpl("$tempBaseDir\\${uuidFactory().randomUUID()}")

          directory.verifyEmptyOrDoesNotExist("msg")
        }

        it("WHEN exists and empty THEN no-op") {
          val directory = DirectoryImpl("$tempBaseDir\\${uuidFactory().randomUUID()}")
          directory.mkdirs()

          directory.verifyEmptyOrDoesNotExist("msg")
        }

        it("WHEN exists and not empty THEN throw") {
          val directory = DirectoryImpl("$tempBaseDir\\${uuidFactory().randomUUID()}")
          directory.mkdirs()

          directory.resolve("file-1").writeText("1")

          val exception =
            shouldThrow<AsgardBaseException> {
              directory.verifyEmptyOrDoesNotExist("msg")
            }

          exception.message shouldContain "Directory exists and is not empty"
        }

        it("THEN returns same instance for chaining") {
          val directory = DirectoryImpl("$tempBaseDir\\${uuidFactory().randomUUID()}")

          val result = directory.verifyEmptyOrDoesNotExist("msg")

          result shouldBe directory
        }
      }

      describe("mkdirs tests") {
        it("WHEN dir path does not exist THEN able to create sub dirs") {
          val directory =
            DirectoryImpl("$tempBaseDir\\${uuidFactory().randomUUID()}\\${uuidFactory().randomUUID()}\\${uuidFactory().randomUUID()}")

          directory.mkdirs()

          directory.exists() shouldBe true
          directory.absoluteNormalizedPathStr.count { ch -> ch == '\\' } shouldBe tempBaseDir.count { it == '\\' } + 3
        }

        it("WHEN directory already exists THEN idempotent (no error)") {
          val directory = DirectoryImpl("$tempBaseDir\\${uuidFactory().randomUUID()}")
          directory.mkdirs()
          directory.exists() shouldBe true

          directory.mkdirs()

          directory.exists() shouldBe true
        }

        it("THEN returns same instance for chaining") {
          val directory = DirectoryImpl("$tempBaseDir\\${uuidFactory().randomUUID()}")

          val result = directory.mkdirs()

          result shouldBe directory
        }
      }

      describe("listFiles() tests") {
        it("WHEN empty directory then returnsAs empty list") {
          val directory = DirectoryImpl("$tempBaseDir\\${uuidFactory().randomUUID()}")
          directory.mkdirs()

          directory.listFiles().size shouldBe 0
        }

        it("WHEN non-empty directory THEN returns files and subdirectories") {
          val directory = DirectoryImpl("$tempBaseDir\\${uuidFactory().randomUUID()}")
          directory.mkdirs()

          val file1 = directory.resolve("file-1.txt")
          file1.writeText("content 1")
          val file2 = directory.resolve("file-2.txt")
          file2.writeText("content 2")
          val subDir = directory.resolveDirectory("sub-dir")
          subDir.mkdirs()

          val files = directory.listFiles()

          files.size shouldBe 3
          files.toPathsList() shouldContain file1.absoluteNormalizedPathStr
          files.toPathsList() shouldContain file2.absoluteNormalizedPathStr
          files.toPathsList() shouldContain subDir.absoluteNormalizedPathStr
        }

        it("WHEN does not exist THEN throw") {
          val directory = DirectoryImpl("$tempBaseDir\\${uuidFactory().randomUUID()}")

          shouldThrow<AsgardFileException> {
            directory.listFiles()
          }
        }

        it("WHEN file and not directory THEN throw") {
          val file = file("$tempBaseDir\\${uuidFactory().randomUUID()}")
          file.writeText("1")
          val directory = DirectoryImpl(file.absoluteNormalizedPathStr)

          val exception =
            shouldThrow<AsgardFileException> {
              directory.listFiles()
            }
          exception.message shouldContain "File is not a directory"
        }
      }

      describe("listFilesRecursively() - 1st set") {
        it("list all files in flat directory") {
          val directory = DirectoryImpl("$tempBaseDir\\${uuidFactory().randomUUID()}")
          directory.mkdirs()

          directory.resolve("file-1").writeText("1")
          directory.resolve("file-2").writeText("2")

          directory.listFilesRecursively().size shouldBe 2
        }

        it("empty when directory is empty") {
          val directory = DirectoryImpl("$tempBaseDir\\${uuidFactory().randomUUID()}")
          directory.mkdirs()

          directory.listFilesRecursively().size shouldBe 0
        }

        it("throw when directory is actually a regular file") {
          val file = file("$tempBaseDir\\${uuidFactory().randomUUID()}")
          file.writeText("1")
          val directory = DirectoryImpl(file.absoluteNormalizedPathStr)

          val exception =
            shouldThrow<AsgardFileException> {
              directory.listFilesRecursively()
            }
          exception.message shouldContain "File is not a directory"
        }

        it("throw when directory does not exist") {
          val directory = DirectoryImpl("$tempBaseDir\\${uuidFactory().randomUUID()}")

          val exception =
            shouldThrow<AsgardFileException> {
              directory.listFilesRecursively()
            }
          exception.message shouldContain "Directory does not exist"
        }

        it("list files recursively that are stored within directory tree") {
          val topDir = DirectoryImpl("$tempBaseDir\\${uuidFactory().randomUUID()}")
          topDir.mkdirs()

          val dir1 = topDir.resolveDirectory("dir-1").mkdirs()

          val dir1A = dir1.resolveDirectory("dir-1-A").mkdirs()
          val dir1AFile1 = dir1A.resolve("dir-1-A-file-1").writeText("A-1")
          val dir1AFile2 = dir1A.resolve("dir-1-A-file-2").writeText("A-2")

          val dir1B = dir1.resolveDirectory("dir-1-B").mkdirs()
          val dir1BFile1 = dir1B.resolve("dir-1-B-file-1").writeText("B-1")
          val dir1BFile2 = dir1B.resolve("dir-1-B-file-2").writeText("B-2")

          val dir2 = topDir.resolveDirectory("dir-2").mkdirs()
          val dir2File = dir2.resolve("file-1").writeText("2")

          val files = topDir.listFilesRecursively()
          val pathsList = files.toPathsList()
          files.size shouldBe 9

          topDir shouldNotBeIn files
          dir1.absoluteNormalizedPathStr shouldBeIn pathsList
          dir1A.absoluteNormalizedPathStr shouldBeIn pathsList
          dir1B.absoluteNormalizedPathStr shouldBeIn pathsList
          dir2.absoluteNormalizedPathStr shouldBeIn pathsList

          dir1AFile1.absoluteNormalizedPathStr shouldBeIn pathsList
          dir1AFile2.absoluteNormalizedPathStr shouldBeIn pathsList
          dir1BFile1.absoluteNormalizedPathStr shouldBeIn pathsList
          dir1BFile2.absoluteNormalizedPathStr shouldBeIn pathsList
          dir2File.absoluteNormalizedPathStr shouldBeIn pathsList
        }
      }

      describe("listFilesRecursively() - 2nd set") {

        describe("WHEN there are hidden files in directory") {
          val topDir = directory("$tempBaseDir\\${uuidFactory().randomUUID()}")

          topDir.mkdirs()
          val hiddenFile = topDir.resolve(".hidden-file.txt")
          hiddenFile.writeText("hidden content")
          hiddenFile.setHiddenForCurrentOS()
          topDir.resolve("visible-file.txt").writeText("visible content")

          it("should include hidden files by default") {
            val files = topDir.listFilesRecursively()
            files.size shouldBe 2
          }

          it("should include hidden files when shouldIncludeHidden=true") {
            val files = topDir.listFilesRecursively(shouldIncludeHidden = true)
            files.size shouldBe 2
          }

          it("should not include hidden files when shouldIncludeHidden=false") {
            val files = topDir.listFilesRecursively(shouldIncludeHidden = false)
            files.size shouldBe 1
          }
        }

        // NOTE: Symbolic link tests are skipped on Windows because creating symlinks
        // requires administrator privileges or Developer Mode to be enabled.
        // The Unix tests cover this functionality.

        it("companion deleteRecursively() WHEN fails to delete THEN throw") {
          // Give a mock JavaFile object
          val javaFile = mock<java.io.File>(relaxed = true)

          // mock javaFile to always returnsAs exists
          every { javaFile.exists() } returns true

          val exception =
            shouldThrow<AsgardFileException> {
              DirectoryImpl.deleteRecursively(javaFile)
            }

          exception.message shouldContain "Could not delete directory"
        }
      }

      describe("copyNonHiddenContentsTo() tests") {
        describe("WHEN overwrite detected (not on first file in dir)") {
          val source = directory("$tempBaseDir\\" + uuidFactory().randomUUID())
          val dest = directory("$tempBaseDir\\" + uuidFactory().randomUUID())
          source.mkdirs()
          dest.mkdirs()

          source.resolve("file-1").writeText("src-1")
          source.resolve("file-2").writeText("src-2")
          dest.resolve("file-2").writeText("dest-2")

          shouldThrow<AsgardVerifyException> {
            source.copyNonHiddenContentsTo(dest)
          }

          it("original is unchanged") {
            source.resolve("file-1").readText() shouldBe "src-1"
            source.resolve("file-2").readText() shouldBe "src-2"
          }

          it("destination is unchanged") {
            dest.resolve("file-2").readText() shouldBe "dest-2"
            dest.resolve("file-1").exists() shouldBe false
          }
        }

        describe("WHEN no overwrite detected THEN copy") {
          val source = directory("$tempBaseDir\\" + uuidFactory().randomUUID())
          val dest = directory("$tempBaseDir\\" + uuidFactory().randomUUID())
          source.mkdirs()
          dest.mkdirs()

          source.resolve("file-1").writeText("src-1")
          source.resolve("file-2").writeText("src-2")
          dest.resolve("file-3").writeText("dest-3")

          source.copyNonHiddenContentsTo(dest)

          it("original is unchanged") {
            source.resolve("file-1").readText() shouldBe "src-1"
            source.resolve("file-2").readText() shouldBe "src-2"
          }

          it("destination is changed") {
            dest.resolve("file-3").readText() shouldBe "dest-3"
            dest.resolve("file-1").readText() shouldBe "src-1"
            dest.resolve("file-2").readText() shouldBe "src-2"
          }
        }

        describe("WHEN there are directories with files then COPY") {
          val source = directory("$tempBaseDir\\" + uuidFactory().randomUUID())
          val dest = directory("$tempBaseDir\\" + uuidFactory().randomUUID())
          source.mkdirs()
          dest.mkdirs()

          source.resolve("file-1").writeText("src-1")
          source.resolve("file-2").writeText("src-2")
          dest.resolve("file-3").writeText("dest-3")

          val subDir1 = source.resolveDirectory("sub-dir-1")
          subDir1.mkdirs()
          subDir1.resolve("file-4").writeText("src-4")

          val subDir2 = source.resolveDirectory("sub-dir-2")
          subDir2.mkdirs()
          subDir2.resolve("file-5").writeText("src-5")

          source.copyNonHiddenContentsTo(dest)

          it("destination is changed") {
            dest.resolve("file-3").readText() shouldBe "dest-3"
            dest.resolve("file-1").readText() shouldBe "src-1"
            dest.resolve("file-2").readText() shouldBe "src-2"
            dest
              .resolveDirectory("sub-dir-1")
              .resolve("file-4")
              .readText() shouldBe "src-4"
            dest.resolveDirectory("sub-dir-2").resolve("file-5").readText() shouldBe "src-5"
          }
        }

        describe("WHEN hidden file in dest and source keep them as is dont copy") {
          val source = directory("$tempBaseDir\\" + uuidFactory().randomUUID())
          val dest = directory("$tempBaseDir\\" + uuidFactory().randomUUID())
          source.mkdirs()
          dest.mkdirs()

          source.resolve("file-1").writeText("src-1")
          source.resolve(".file-hidden").writeText("src-hidden").setHiddenForCurrentOS()
          dest.resolve(".file-hidden").writeText("dest-hidden").setHiddenForCurrentOS()

          source.copyNonHiddenContentsTo(dest)

          it("destination is changed") {
            dest.resolve("file-1").readText() shouldBe "src-1"
            dest.resolve(".file-hidden").readText() shouldBe "dest-hidden"
          }
        }

        describe("Create destination dir if it does not exist") {
          val source = directory("$tempBaseDir\\" + uuidFactory().randomUUID())
          val dest = directory("$tempBaseDir\\" + uuidFactory().randomUUID())
          source.mkdirs()

          source.resolve("file-1").writeText("src-1")

          source.copyNonHiddenContentsTo(dest)

          it("destination is changed") {
            dest.resolve("file-1").readText() shouldBe "src-1"
          }
        }

        describe("Throws if source does not exist") {
          val source = directory("$tempBaseDir\\" + uuidFactory().randomUUID())
          val dest = directory("$tempBaseDir\\" + uuidFactory().randomUUID())

          shouldThrow<AsgardFileException> {
            source.copyNonHiddenContentsTo(dest)
          }
        }
      }

      describe("equality tests") {
        it("WHEN two directories have same path THEN they are equal") {
          val dir1 = DirectoryImpl("$tempBaseDir\\${uuidFactory().randomUUID()}")
          val dir2 = DirectoryImpl(dir1.absoluteNormalizedPathStr)

          dir1 shouldBe dir2
        }

        it("WHEN two directories have different path THEN they are not equal") {
          val dir1 = DirectoryImpl("$tempBaseDir\\${uuidFactory().randomUUID()}")
          val dir2 = DirectoryImpl("$tempBaseDir\\${uuidFactory().randomUUID()}")

          dir1 shouldNotBe dir2
        }

        it("WHEN two directories are the same object, THEN they are equal") {
          val dir1 = DirectoryImpl("$tempBaseDir\\${uuidFactory().randomUUID()}")
          val dir2 = dir1

          dir1 shouldBe dir2
        }
      }

      describe("hashCode() tests") {
        it("WHEN two dir objects are equal THEN their hashCodes must be equal") {
          val pathStr = "$tempBaseDir\\foo" + "\\bar"
          val dir1 = directory(pathStr)
          val dir2 = directory("$tempBaseDir\\foo\\bar")

          (dir1 == dir2) shouldBe true
          dir1.hashCode() shouldBe dir2.hashCode()
        }

        describe("WHEN raw paths are different but normalize to the same absolute path") {
          val currentWorkingDir = system().getPropertyOrThrow("user.dir")
          val dir1 = directory("some\\dir\\..\\dir")
          val dir2 = directory("$currentWorkingDir\\some\\dir")

          it("Absolute paths should be equal") {
            dir1.absoluteNormalizedPathStr shouldBe dir2.absoluteNormalizedPathStr
          }

          it("Hash codes should be equal") {
            dir1.hashCode() shouldBe dir2.hashCode()
          }

          it("Equality should be true") {
            (dir1 == dir2) shouldBe true
          }
        }

        it("WHEN two directory objects are not equal THEN their hashCodes might be different (though not guaranteed)") {
          val filePath1 = directory("$tempBaseDir\\foo")
          val filePath2 = directory("$tempBaseDir\\bar")

          (filePath1 == filePath2) shouldBe false
          filePath1.hashCode() shouldNotBe filePath2.hashCode()
        }
      }

      // Windows-specific tests
      describe("Windows-specific: different drive letters") {
        it("WHEN paths are on different drives THEN they are not equal") {
          val dir1 = directory("C:\\temp\\foo")
          val dir2 = directory("D:\\temp\\foo")
          dir1 shouldNotBe dir2
        }

        it("WHEN directory is on drive root THEN name returns drive root") {
          val dir = directory("C:\\")
          dir.name shouldBe "C:\\"
        }

        it("WHEN directory is directly under drive root THEN resolves correctly") {
          val dir = directory("C:\\")
          val subDir = dir.resolveDirectory("mydir")
          subDir.absoluteNormalizedPathStr shouldBe "C:\\mydir"
        }
      }

      // Regression tests for drive root handling bug
      // Bug: "C:\" was stripped to "C:" which Java interprets as "current dir on drive C"
      // causing directory.name to return the current working directory name instead of "C:\"
      describe("Windows-specific: drive root regression tests") {
        it("WHEN directory is drive root C:\\ THEN absoluteNormalizedPathStr preserves trailing backslash") {
          val dir = directory("C:\\")
          dir.absoluteNormalizedPathStr shouldBe "C:\\"
        }

        it("WHEN directory is drive root D:\\ THEN name returns D:\\") {
          val dir = directory("D:\\")
          dir.name shouldBe "D:\\"
        }

        it("WHEN directory is drive root with lowercase THEN name returns normalized drive root") {
          val dir = directory("c:\\")
          dir.name shouldBe "C:\\"
        }

        it("WHEN directory.path is accessed for drive root THEN path.name returns drive root") {
          val dir = directory("C:\\")
          dir.path.name shouldBe "C:\\"
        }

        it("WHEN directory.path.absoluteNormalizedPathStr is accessed THEN trailing backslash is preserved") {
          val dir = directory("C:\\")
          dir.path.absoluteNormalizedPathStr shouldBe "C:\\"
        }

        it("WHEN creating directory from another directory's path THEN drive root is preserved") {
          val dir1 = directory("C:\\")
          val dir2 = directory(dir1.path)
          dir2.name shouldBe "C:\\"
          dir2.absoluteNormalizedPathStr shouldBe "C:\\"
        }

        it("WHEN resolving from drive root THEN result does NOT include double backslash") {
          val driveRoot = directory("C:\\")
          val subDir = driveRoot.resolveDirectory("mydir")
          subDir.absoluteNormalizedPathStr shouldBe "C:\\mydir"
          // Ensure we don't get "C:\\\\mydir" (double backslash)
          subDir.absoluteNormalizedPathStr.contains("\\\\") shouldBe false
        }
      }

      describe("Windows-specific: path separator normalization") {
        it("WHEN path uses forward slashes THEN normalized path uses backslashes") {
          val dir = directory("$tempBaseDir/subdir")
          dir.absoluteNormalizedPathStr shouldContain "\\"
          dir.absoluteNormalizedPathStr shouldBe "$tempBaseDir\\subdir"
        }

        it("WHEN path uses mixed slashes THEN normalized path uses backslashes") {
          val dir = directory("$tempBaseDir/subdir\\nested")
          dir.absoluteNormalizedPathStr shouldBe "$tempBaseDir\\subdir\\nested"
        }
      }

      describe("Windows-specific: UNC paths") {
        // UNC paths are like \\server\share\path
        it("WHEN creating directory with UNC-like path structure THEN path is preserved") {
          // Note: Actual UNC path testing requires network access, so we test the path handling
          val uncPath = "\\\\server\\share\\folder"
          val dir = directory(uncPath)
          dir.absoluteNormalizedPathStr shouldBe uncPath
        }
      }

      describe("Windows-specific: case insensitivity awareness") {
        // Note: Windows filesystem is case-insensitive, but our FilePath implementation
        // may be case-sensitive. These tests document the current behavior.
        it("WHEN comparing paths with different cases THEN they are treated as different by our implementation") {
          // Our implementation currently uses case-sensitive comparison
          val dir1 = directory("$tempBaseDir\\MyDir")
          val dir2 = directory("$tempBaseDir\\mydir")
          // Document that our implementation is case-sensitive even on Windows
          dir1 shouldNotBe dir2
        }
      }

      describe("Windows-specific: directory names with spaces") {
        it("WHEN directory name has spaces THEN operations work correctly") {
          val dirWithSpaces = directory("$tempBaseDir\\dir with spaces")
          dirWithSpaces.mkdirs()

          dirWithSpaces.exists() shouldBe true
          dirWithSpaces.name shouldBe "dir with spaces"

          val file = dirWithSpaces.resolve("file.txt")
          file.writeText("content")
          file.readText() shouldBe "content"
        }

        it("WHEN nested directories have spaces THEN operations work correctly") {
          val nestedDir = directory("$tempBaseDir\\parent dir\\child dir")
          nestedDir.mkdirs()

          nestedDir.exists() shouldBe true
          nestedDir.absoluteNormalizedPathStr shouldBe "$tempBaseDir\\parent dir\\child dir"
        }
      }

      describe("Windows-specific: long paths") {
        it("WHEN directory has long name THEN operations work") {
          // Windows has a 260 character path limit (can be extended with long path prefix)
          // Test a reasonably long directory name
          val longName = "a".repeat(100)
          val longDir = directory("$tempBaseDir\\$longName")
          longDir.mkdirs()

          longDir.exists() shouldBe true
          longDir.name shouldBe longName
        }
      }
    }
  })
