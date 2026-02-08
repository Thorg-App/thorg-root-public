package com.asgard.core.file.impl

import com.asgard.AsgardEnvironment
import com.asgard.core.exception.base.AsgardBaseException
import com.asgard.core.exception.surface.AsgardFileException
import com.asgard.core.exception.surface.AsgardVerifyException
import com.asgard.core.file.directory
import com.asgard.core.file.file
import com.asgard.core.file.toJavaPath
import com.asgard.core.file.toPathsList
import com.asgard.core.platform.SimplifiedOS
import com.asgard.core.testTools.getTmpDirRootCanonical
import com.asgard.core.util.system
import com.asgard.core.util.uuidFactory
import com.asgard.test.mock.Mocker.Companion.every
import com.asgard.test.mock.Mocker.Companion.mock
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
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

@OptIn(ExperimentalKotest::class)
class DirectoryImplUnixyIntegTest :
  AsgardDescribeSpec({

    describe("DirectoryImplTest").config(
      isIntegTestEnabled(
        simplifiedOSSpecific = SimplifiedOS.Unixy,
      ),
    ) {
      val tmpDir = getTmpDirRootCanonical()

      describe("WHEN valid directory") {
        val directory = DirectoryImpl(tmpDir)

        it("THEN path is correct") {
          directory.absoluteNormalizedPathStr shouldBe tmpDir
        }

        it("THEN name property returns directory name") {
          directory.name shouldBe tmpDir.substringAfterLast("/")
        }

        it("THEN path property returns correct FilePath") {
          directory.path.absoluteNormalizedPathStr shouldBe tmpDir
        }

        it("THEN isHidden is false for non-hidden directory") {
          directory.isHidden shouldBe false
        }

        it("THEN resolveDirectory resolves as expected") {
          directory.resolveDirectory("some-directory").absoluteNormalizedPathStr shouldBe "$tmpDir/some-directory"
        }

        it("THEN resolve(String) resolves file path as expected") {
          directory.resolve("some-file.txt").absoluteNormalizedPathStr shouldBe "$tmpDir/some-file.txt"
        }

        it("THEN resolve(FilePath) resolves file path as expected") {
          val relativePath = filePath("nested/some-file.txt")
          directory.resolve(relativePath).absoluteNormalizedPathStr shouldBe "$tmpDir/nested/some-file.txt"
        }
      }

      describe("WHEN hidden directory") {
        it("THEN isHidden is true") {
          val hiddenDir = DirectoryImpl("$tmpDir/${uuidFactory().randomUUID()}/.hidden-dir")
          hiddenDir.mkdirs()

          hiddenDir.isHidden shouldBe true
        }
      }

      describe("WHEN I copyRecursivelyTo directory") {
        it("AND inputs are good THEN it gets copied recursively") {
          val directory = DirectoryImpl("$tmpDir/${uuidFactory().randomUUID()}")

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

          val newDir = DirectoryImpl("$tmpDir/${uuidFactory().randomUUID()}")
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
          val directory = DirectoryImpl("$tmpDir/${uuidFactory().randomUUID()}")

          val newDir = DirectoryImpl("$tmpDir/${uuidFactory().randomUUID()}")

          shouldThrow<AsgardBaseException> {
            directory.copyRecursivelyTo(newDir)
          }
        }

        it("WHEN source exists BUT dest also exists THEN throw") {
          val directory = DirectoryImpl("$tmpDir/${uuidFactory().randomUUID()}")
          directory.mkdirs()

          val newDir = DirectoryImpl("$tmpDir/${uuidFactory().randomUUID()}")
          newDir.mkdirs()

          shouldThrow<AsgardBaseException> {
            directory.copyRecursivelyTo(newDir)
          }
        }
      }

      describe("toFile") {
        it("Should return correct file") {
          val directory = DirectoryImpl("$tmpDir/${uuidFactory().randomUUID()}")
          directory.toFile().absoluteNormalizedPathStr shouldBe directory.absoluteNormalizedPathStr
        }
      }

      describe("deleteRecursively") {
        it("WHEN directory exists THEN it gets deleted") {
          val directory = DirectoryImpl("$tmpDir/${uuidFactory().randomUUID()}")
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
          val directory = DirectoryImpl("$tmpDir/${uuidFactory().randomUUID()}")

          directory.deleteRecursively()

          directory.exists() shouldBe false
        }
      }

      describe("verifyExists tests") {
        it("THEN throws exception if directory does not exist") {
          val directory = DirectoryImpl("$tmpDir/${uuidFactory().randomUUID()}")

          shouldThrow<AsgardBaseException> {
            directory.verifyExists()
          }
        }

        it("THEN does not throw exception if directory exists") {
          val directory = DirectoryImpl("$tmpDir/${uuidFactory().randomUUID()}")
          directory.mkdirs()

          directory.verifyExists()
        }

        it("THEN returns same instance for chaining") {
          val directory = DirectoryImpl("$tmpDir/${uuidFactory().randomUUID()}")
          directory.mkdirs()

          val result = directory.verifyExists()

          result shouldBe directory
        }
      }

      describe("verifyDoesNotExist() tests") {
        it("THEN throws exception if directory exists") {
          val directory = DirectoryImpl("$tmpDir/${uuidFactory().randomUUID()}")
          directory.mkdirs()

          shouldThrow<AsgardBaseException> {
            directory.verifyDoesNotExist()
          }
        }

        it("THEN does not throw exception if directory does not exist") {
          val directory = DirectoryImpl("$tmpDir/${uuidFactory().randomUUID()}")

          directory.verifyDoesNotExist()
        }

        it("THEN returns same instance for chaining") {
          val directory = DirectoryImpl("$tmpDir/${uuidFactory().randomUUID()}")

          val result = directory.verifyDoesNotExist()

          result shouldBe directory
        }
      }

      describe("verifyEmptyOrDoesNotExist") {
        it("WHEN does not exist THEN no-op") {
          val directory = DirectoryImpl("$tmpDir/${uuidFactory().randomUUID()}")

          directory.verifyEmptyOrDoesNotExist("msg")
        }

        it("WHEN exists and empty THEN no-op") {
          val directory = DirectoryImpl("$tmpDir/${uuidFactory().randomUUID()}")
          directory.mkdirs()

          directory.verifyEmptyOrDoesNotExist("msg")
        }

        it("WHEN exists and not empty THEN throw") {
          val directory = DirectoryImpl("$tmpDir/${uuidFactory().randomUUID()}")
          directory.mkdirs()

          directory.resolve("file-1").writeText("1")

          val exception =
            shouldThrow<AsgardBaseException> {
              directory.verifyEmptyOrDoesNotExist("msg")
            }

          exception.message shouldContain "Directory exists and is not empty"
        }

        it("THEN returns same instance for chaining") {
          val directory = DirectoryImpl("$tmpDir/${uuidFactory().randomUUID()}")

          val result = directory.verifyEmptyOrDoesNotExist("msg")

          result shouldBe directory
        }
      }

      describe("mkdirs tests") {
        it("WHEN dir path does not exist THEN able to create sub dirs ") {
          val directory =
            DirectoryImpl("$tmpDir/${uuidFactory().randomUUID()}/${uuidFactory().randomUUID()}/${uuidFactory().randomUUID()}")

          directory.mkdirs()

          directory.exists() shouldBe true
          // Count slashes: tmpDir has N slashes, plus 3 more for UUID subdirs
          val expectedSlashCount = tmpDir.count { ch -> ch == '/' } + 3
          directory.absoluteNormalizedPathStr.count { ch -> ch == '/' } shouldBe expectedSlashCount
        }

        it("WHEN directory already exists THEN idempotent (no error)") {
          val directory = DirectoryImpl("$tmpDir/${uuidFactory().randomUUID()}")
          directory.mkdirs()
          directory.exists() shouldBe true

          directory.mkdirs()

          directory.exists() shouldBe true
        }

        it("THEN returns same instance for chaining") {
          val directory = DirectoryImpl("$tmpDir/${uuidFactory().randomUUID()}")

          val result = directory.mkdirs()

          result shouldBe directory
        }
      }

      describe("listFiles() tests") {
        it("WHEN empty directory then returnsAs empty list") {
          val directory = DirectoryImpl("$tmpDir/${uuidFactory().randomUUID()}")
          directory.mkdirs()

          directory.listFiles().size shouldBe 0
        }

        it("WHEN non-empty directory THEN returns files and subdirectories") {
          val directory = DirectoryImpl("$tmpDir/${uuidFactory().randomUUID()}")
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
          val directory = DirectoryImpl("$tmpDir/${uuidFactory().randomUUID()}")

          shouldThrow<AsgardFileException> {
            directory.listFiles()
          }
        }

        it("WHEN file and not directory THEN throw") {
          val file = file("$tmpDir/${uuidFactory().randomUUID()}")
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
          val directory = DirectoryImpl("$tmpDir/${uuidFactory().randomUUID()}")
          directory.mkdirs()

          directory.resolve("file-1").writeText("1")
          directory.resolve("file-2").writeText("2")

          directory.listFilesRecursively().size shouldBe 2
        }

        it("empty when directory is empty") {
          val directory = DirectoryImpl("$tmpDir/${uuidFactory().randomUUID()}")
          directory.mkdirs()

          directory.listFilesRecursively().size shouldBe 0
        }

        it("throw when directory is actually a regular file") {
          val file = file("$tmpDir/${uuidFactory().randomUUID()}")
          file.writeText("1")
          val directory = DirectoryImpl(file.absoluteNormalizedPathStr)

          val exception =
            shouldThrow<AsgardFileException> {
              directory.listFilesRecursively()
            }
          exception.message shouldContain "File is not a directory"
        }

        it("throw when directory does not exist") {
          val directory = DirectoryImpl("$tmpDir/${uuidFactory().randomUUID()}")

          val exception =
            shouldThrow<AsgardFileException> {
              directory.listFilesRecursively()
            }
          exception.message shouldContain "Directory does not exist"
        }

        it("list files recursively that are stored within directory tree") {
          val topDir = DirectoryImpl("$tmpDir/${uuidFactory().randomUUID()}")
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
          val topDir = directory("$tmpDir/${uuidFactory().randomUUID()}")

          topDir.mkdirs()
          topDir.resolve(".hidden-file.txt").writeText("hidden content")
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

        it("Handles circular directory reference to top dir") {
          val topDir = directory("$tmpDir/${uuidFactory().randomUUID()}")

          topDir.mkdirs()
          // Path to the existing directory
          val existingDirectory = topDir.toJavaPath()

          // Path to the symbolic link
          val symbolicLinkPath =
            java.nio.file.Paths
              .get(topDir.absoluteNormalizedPathStr, "dir-1")

          // Create the symbolic link
          Files.createSymbolicLink(symbolicLinkPath, existingDirectory)

          val files = topDir.listFilesRecursively()
          files.size shouldBe 1
          // absoluteNormalizedPathStr returns the absolute normalized path (not canonical/real path),
          // so the symlink path is returned as-is without resolving to the target
          files.first().absoluteNormalizedPathStr shouldBe symbolicLinkPath.toString()
        }

        it("Handles circular reference to dir within the dir") {
          val topDir = directory("$tmpDir/${uuidFactory().randomUUID()}")

          val dir1 = topDir.resolveDirectory("dir-1").mkdirs()
          val dir1A = dir1.resolveDirectory("dir-1-A")

          // Path to the existing directory
          val existingDirectory = dir1.toJavaPath()

          // Path to the symbolic link that you want to create
          val symbolicLink = dir1A.toJavaPath()

          // Create the symbolic link
          Files.createSymbolicLink(symbolicLink, existingDirectory)

          val files = topDir.listFilesRecursively()
          files.size shouldBe 2

          dir1.absoluteNormalizedPathStr shouldBeIn files.toPathsList()
        }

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
          val source = directory("$tmpDir/" + uuidFactory().randomUUID())
          val dest = directory("$tmpDir/" + uuidFactory().randomUUID())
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
          val source = directory("$tmpDir/" + uuidFactory().randomUUID())
          val dest = directory("$tmpDir/" + uuidFactory().randomUUID())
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
          val source = directory("$tmpDir/" + uuidFactory().randomUUID())
          val dest = directory("$tmpDir/" + uuidFactory().randomUUID())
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
              .resolveDirectory(
                "sub-dir-1",
              ).resolve("file-4")
              .readText() shouldBe "src-4"
            dest.resolveDirectory("sub-dir-2").resolve("file-5").readText() shouldBe "src-5"
          }
        }

        describe("WHEN hidden file in dest and source keep them as is dont copy") {
          val source = directory("$tmpDir/" + uuidFactory().randomUUID())
          val dest = directory("$tmpDir/" + uuidFactory().randomUUID())
          source.mkdirs()
          dest.mkdirs()

          source.resolve("file-1").writeText("src-1")
          source.resolve(".file-hidden").writeText("src-hidden")
          dest.resolve(".file-hidden").writeText("dest-hidden")

          source.copyNonHiddenContentsTo(dest)

          it("destination is changed") {
            dest.resolve("file-1").readText() shouldBe "src-1"
            dest.resolve(".file-hidden").readText() shouldBe "dest-hidden"
          }
        }

        describe("Create destination dir if it does not exist") {
          val source = directory("$tmpDir/" + uuidFactory().randomUUID())
          val dest = directory("$tmpDir/" + uuidFactory().randomUUID())
          source.mkdirs()

          source.resolve("file-1").writeText("src-1")

          source.copyNonHiddenContentsTo(dest)

          it("destination is changed") {
            dest.resolve("file-1").readText() shouldBe "src-1"
          }
        }

        describe("Throws if source does not exist") {
          val source = directory("$tmpDir/" + uuidFactory().randomUUID())
          val dest = directory("$tmpDir/" + uuidFactory().randomUUID())

          shouldThrow<AsgardFileException> {
            source.copyNonHiddenContentsTo(dest)
          }
        }
      }

      describe("equality tests") {
        it("WHEN two directories have same path THEN they are equal") {
          val dir1 = DirectoryImpl("$tmpDir/${uuidFactory().randomUUID()}")
          val dir2 = DirectoryImpl(dir1.absoluteNormalizedPathStr)

          dir1 shouldBe dir2
        }

        it("WHEN two directories have different path THEN they are not equal") {
          val dir1 = DirectoryImpl("$tmpDir/${uuidFactory().randomUUID()}")
          val dir2 = DirectoryImpl("$tmpDir/${uuidFactory().randomUUID()}")

          dir1 shouldNotBe dir2
        }

        it("WHEN two directories are the same object, THEN they are equal") {
          val dir1 = DirectoryImpl("$tmpDir/${uuidFactory().randomUUID()}")
          val dir2 = dir1

          dir1 shouldBe dir2
        }
      }

      describe("hashCode() tests") {
        it("WHEN two dir objects are equal THEN their hashCodes must be equal") {
          val pathStr = "$tmpDir/foo" + "/bar"
          val dir1 = directory(pathStr)
          val dir2 = directory("$tmpDir/foo/bar")

          (dir1 == dir2) shouldBe true
          dir1.hashCode() shouldBe dir2.hashCode()
        }

        describe("WHEN raw paths are different but normalize to the same absolute path") {
          val currentWorkingDir = system().getPropertyOrThrow("user.dir")
          val dir1 = directory("some/dir/../dir")
          val dir2 = directory("$currentWorkingDir/some/dir")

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
          val filePath1 = directory("$tmpDir/foo")
          val filePath2 = directory("$tmpDir/bar")

          (filePath1 == filePath2) shouldBe false
          filePath1.hashCode() shouldNotBe filePath2.hashCode()
        }
      }
    }
  })
