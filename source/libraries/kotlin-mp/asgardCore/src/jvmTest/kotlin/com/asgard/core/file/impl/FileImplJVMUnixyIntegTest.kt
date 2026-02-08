package com.asgard.core.file.impl

import com.asgard.AsgardEnvironment
import com.asgard.core.exception.surface.AsgardFileDoesNotExistException
import com.asgard.core.exception.surface.AsgardFileException
import com.asgard.core.exception.surface.AsgardPathException
import com.asgard.core.file.File
import com.asgard.core.file.ShouldContinueReading
import com.asgard.core.file.directory
import com.asgard.core.file.file
import com.asgard.core.platform.SimplifiedOS
import com.asgard.core.testTools.getTmpDirRootCanonical
import com.asgard.core.util.system
import com.asgard.core.util.uuidFactory
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.isIntegTestEnabled
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.longs.shouldBeGreaterThan
import io.kotest.matchers.longs.shouldBeGreaterThanOrEqual
import io.kotest.matchers.longs.shouldBeLessThan
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldStartWith
import io.kotest.matchers.types.shouldBeInstanceOf
import io.mockk.every
import io.mockk.mockk
import java.nio.file.Paths
import kotlin.io.path.exists
import java.io.File as JavaFile

@OptIn(ExperimentalKotest::class)
class FileImplJVMUnixyIntegTest :
  AsgardDescribeSpec({

    describe("FileImplJVMUnixyIntegTest").config(
      isIntegTestEnabled(SimplifiedOS.Unixy),
    ) {
      val tmpDir = getTmpDirRootCanonical()
      val testFilePath = "$tmpDir/test_file.txt"
      val testFileContent = "Hello, file!"

      describe("file class") {
        val fileJVM = file(testFilePath)

        describe("when writing text to file") {
          fileJVM.writeText(testFileContent)

          it("should write the correct text to the file") {
            val writtenText = JavaFile(testFilePath).readText()
            writtenText shouldBe testFileContent
          }
        }

        describe("readText() tests, when reading text from file") {

          it("WHEN reading a file that starts with new line THEN we are able to see new line") {
            val path = "$tmpDir/${uuidFactory().randomUUID()}.txt"
            val file = JavaFile(path)
            file.writeText("\nHello, file!")

            val ourFile = file(path)
            ourFile.readText() shouldBe "\nHello, file!"
            ourFile.readText() shouldNotBe "Hello, file!"
          }

          it("should read the correct text from the file") {
            val readText = fileJVM.readText()

            readText shouldBe testFileContent
          }

          it("When reading text from file that does not exist") {
            shouldThrow<AsgardFileDoesNotExistException> {
              file("$tmpDir/i_dont_exist_${uuidFactory().randomUUID()}.txt").readText()
            }
          }
        }

        describe("exists() tests") {
          it("WHEN file exists THEN return true") {
            val path = "$tmpDir/${uuidFactory().randomUUID()}.txt"
            val file = JavaFile(path)
            file.writeText("Hello, file!")

            val ourFile = file(path)
            ourFile.exists() shouldBe true
          }
        }

        describe("delete() tests") {

          describe("WHEN deleting a file") {
            it("that exists") {
              val path = "$tmpDir/${uuidFactory().randomUUID()}.txt"
              val file = JavaFile(path)
              file.writeText("Hello, file!")

              val ourFile = file(path)
              ourFile.delete()

              // and it's not expected to add
              ourFile.exists() shouldBe false
            }

            it("if deletion fails THEN throw") {
              val mockFile = mockk<JavaFile>(relaxed = true)

              every { mockFile.exists() } returns true
              every { mockFile.delete() } returns false

              val ourFile = FileImpl(mockFile)

              val exception =
                shouldThrow<AsgardFileException> {
                  ourFile.delete()
                }
            }
          }
        }

        describe("createParentDirectories() tests") {
          it("WHEN parent directory exists THEN do nothing") {
            val path = "$tmpDir/${uuidFactory().randomUUID()}.txt"
            val file = JavaFile(path)
            file.writeText("Hello, file!")

            val ourFile = file(path)
            ourFile.createParentDirectories()
          }

          it("WHEN parent directory does not exist THEN create it") {
            val path = "$tmpDir/${uuidFactory().randomUUID()}/${uuidFactory().randomUUID()}/test.txt"
            val ourFile = file(path)
            ourFile.createParentDirectories()

            Paths.get(ourFile.absoluteNormalizedPathStr).parent.exists() shouldBe true

            // and it's not expected to add the file
            ourFile.exists() shouldBe false
          }
        }

        describe("verifyExists") {
          it("WHEN file exists THEN do nothing") {
            val path = "$tmpDir/${uuidFactory().randomUUID()}.txt"
            val file = JavaFile(path)
            file.writeText("Hello, file!")

            val ourFile = file(path)
            ourFile.verifyExists()
          }
        }

        describe("verifyDoesNotExist() tests") {
          it("WHEN file exists THEN throw exception") {
            val path = "$tmpDir/${uuidFactory().randomUUID()}.txt"
            val file = JavaFile(path)
            file.writeText("Hello, file!")

            val ourFile = file(path)
            val exception =
              shouldThrow<AsgardFileException> {
                ourFile.verifyDoesNotExist()
              }
          }
        }

        describe("WHEN appending to file") {

          describe("WHEN appending without new line") {
            fileJVM.writeText("1")
            fileJVM.appendText("2", false)
            fileJVM.appendText("3", false)

            it("should append the correct text to the file") {
              val writtenText = JavaFile(testFilePath).readText()
              writtenText shouldBe "123"
            }
          }

          describe("WHEN appending with new line") {
            fileJVM.writeText("1")
            fileJVM.appendText("2", true)
            fileJVM.appendText("3", true)

            it("should append the correct text to the file") {
              val writtenText = JavaFile(testFilePath).readText()
              writtenText shouldBe "1\n2\n3"
            }
          }

          describe("WHEN appending with default THEN new line is used") {
            fileJVM.writeText("1")
            fileJVM.appendText("2")
            fileJVM.appendText("3")

            it("should append the correct text to the file") {
              val writtenText = JavaFile(testFilePath).readText()
              writtenText shouldBe "1\n2\n3"
            }
          }

          describe("WHEN file does not exist") {
            describe("WHEN directory path does not exist") {
              it("WHEN default THEN throw") {
                val file = file("$tmpDir/i_dont_exist_path_${uuidFactory().randomUUID()}/test.txt")
                val exception =
                  shouldThrow<AsgardFileException> {
                    file.appendText("Hello, file!")
                  }

                exception.message shouldContain "parent directory does not exist"
              }

              it("WHEN told to create path THEN create path") {
                val file = file("$tmpDir/i_dont_exist_path_${uuidFactory().randomUUID()}/test.txt")

                file.appendText("Hello, file!", createParentDirectories = true)
              }
            }
          }

          describe("WHEN appending to non-existent file THEN create file but dont prefix new line") {
            val newFilePath = "$tmpDir/${uuidFactory().randomUUID()}.txt"
            val newFile = file(newFilePath)
            newFile.appendText("1", true)
            newFile.appendText("2", true)

            it("should append the correct text to the file") {
              val writtenText = newFile.readText()
              writtenText shouldBe "1\n2"
              writtenText shouldNotBe "\n1\n2"
            }
          }

          describe("WHEN appending to empty file THEN dont prefix new line") {
            val newFilePath = "$tmpDir/${uuidFactory().randomUUID()}.txt"
            val newFile = file(newFilePath)
            newFile.writeText("")
            newFile.appendText("1", true)
            newFile.appendText("2", true)

            it("should append the correct text to the file") {
              val writtenText = newFile.readText()
              writtenText shouldBe "1\n2"
            }
          }
        }
      }

      describe("WHEN file set to readonly") {
        it("should not allow write text after setting readonly; should throw and old value remain") {
          val path = "$tmpDir/${uuidFactory().randomUUID()}.txt"
          val file = file(path)
          file.writeText("pre-readonly-val-1")

          file.setAsReadOnly()

          shouldThrow<AsgardFileException> {
            file.writeText("post-readonly-val-2")
          }

          file.readText() shouldBe "pre-readonly-val-1"
        }
      }

      describe("name property tests") {
        it("WHEN file has simple name THEN return the file name") {
          val ourFile = file("$tmpDir/myfile.txt")
          ourFile.name shouldBe "myfile.txt"
        }

        it("WHEN file has nested path THEN return only the file name") {
          val ourFile = file("$tmpDir/dir1/dir2/nested_file.md")
          ourFile.name shouldBe "nested_file.md"
        }

        it("WHEN file has no extension THEN return the file name without extension") {
          val ourFile = file("$tmpDir/noextension")
          ourFile.name shouldBe "noextension"
        }
      }

      describe("extension property tests") {
        it("WHEN file has extension THEN return the extension") {
          val ourFile = file("$tmpDir/myfile.txt")
          ourFile.extension shouldBe "txt"
        }

        it("WHEN file has no extension THEN return empty string") {
          val ourFile = file("$tmpDir/noextension")
          ourFile.extension shouldBe ""
        }

        it("WHEN file has trailing dot THEN have no extension") {
          file("$tmpDir/test_file.").extension shouldBe ""
        }

        it("WHEN file has multiple dots THEN return only the last extension") {
          val ourFile = file("$tmpDir/file.backup.tar.gz")
          ourFile.extension shouldBe "gz"
        }

        it("WHEN file starts with dot only (hidden file without actual extension) THEN return rest as extension") {
          // Note: For a file named ".hidden", everything after the dot IS the extension
          // The dot is the delimiter, so "hidden" is considered the extension
          val ourFile = file("$tmpDir/.hidden")
          ourFile.extension shouldBe "hidden"
        }

        it("WHEN hidden file has extension THEN return the extension") {
          val ourFile = file("$tmpDir/.gitignore.bak")
          ourFile.extension shouldBe "bak"
        }
      }

      describe("path property tests") {
        it("WHEN getting path THEN return FilePath instance") {
          val ourFile = file("$tmpDir/test.txt")
          val filePath = ourFile.path
          filePath.toString() shouldBe "$tmpDir/test.txt"
        }
      }

      describe("parentDirectory property tests") {
        it("WHEN file has parent THEN return parent directory") {
          val ourFile = file("$tmpDir/subdir/file.txt")
          ourFile.parentDirectory.absoluteNormalizedPathStr shouldBe "$tmpDir/subdir"
        }

        it("WHEN file is in root THEN return root directory") {
          val ourFile = file("/rootfile.txt")
          ourFile.parentDirectory.absoluteNormalizedPathStr shouldBe "/"
        }

        it("WHEN in root THEN should throw") {
          val rootFile = file("/")
          shouldThrow<AsgardFileException> {
            rootFile.parentDirectory
          }
        }
      }

      describe("readLines() tests") {
        it("WHEN file has multiple lines THEN return list of lines") {
          val path = "$tmpDir/${uuidFactory().randomUUID()}.txt"
          val javaFile = JavaFile(path)
          javaFile.writeText("line1\nline2\nline3")

          val ourFile = file(path)
          val lines = ourFile.readLines()

          lines.size shouldBe 3
          lines[0] shouldBe "line1"
          lines[1] shouldBe "line2"
          lines[2] shouldBe "line3"
        }

        it("WHEN file is empty THEN return empty list") {
          val path = "$tmpDir/${uuidFactory().randomUUID()}.txt"
          val javaFile = JavaFile(path)
          javaFile.writeText("")

          val ourFile = file(path)
          ourFile.readLines() shouldBe emptyList()
        }

        it("WHEN file has single line without newline THEN return list with one element") {
          val path = "$tmpDir/${uuidFactory().randomUUID()}.txt"
          val javaFile = JavaFile(path)
          javaFile.writeText("single line")

          val ourFile = file(path)
          val lines = ourFile.readLines()
          lines.size shouldBe 1
          lines[0] shouldBe "single line"
        }

        it("WHEN file does not exist THEN throw exception") {
          shouldThrow<AsgardFileDoesNotExistException> {
            file("$tmpDir/i_dont_exist_${uuidFactory().randomUUID()}.txt").readLines()
          }
        }
      }

      describe("isDirectory() tests") {
        it("WHEN path is a directory THEN return true") {
          val dirPath = "$tmpDir/${uuidFactory().randomUUID()}"
          JavaFile(dirPath).mkdirs()

          val ourFile = file(dirPath)
          ourFile.isDirectory() shouldBe true
        }

        it("WHEN path is a file THEN return false") {
          val path = "$tmpDir/${uuidFactory().randomUUID()}.txt"
          val javaFile = JavaFile(path)
          javaFile.writeText("content")

          val ourFile = file(path)
          ourFile.isDirectory() shouldBe false
        }

        it("WHEN path does not exist THEN return false") {
          val ourFile = file("$tmpDir/nonexistent_${uuidFactory().randomUUID()}")
          ourFile.isDirectory() shouldBe false
        }
      }

      describe("isFile property tests") {
        it("WHEN path is a file THEN return true") {
          val path = "$tmpDir/${uuidFactory().randomUUID()}.txt"
          val javaFile = JavaFile(path)
          javaFile.writeText("content")

          val ourFile = file(path)
          ourFile.isFile shouldBe true
        }

        it("WHEN path is a directory THEN return false") {
          val dirPath = "$tmpDir/${uuidFactory().randomUUID()}"
          JavaFile(dirPath).mkdirs()

          val ourFile = file(dirPath)
          ourFile.isFile shouldBe false
        }

        it("WHEN path does not exist THEN return false") {
          val ourFile = file("$tmpDir/nonexistent_${uuidFactory().randomUUID()}.txt")
          ourFile.isFile shouldBe false
        }
      }

      describe("exists() tests - additional cases") {
        it("WHEN file does not exist THEN return false") {
          val ourFile = file("$tmpDir/nonexistent_${uuidFactory().randomUUID()}.txt")
          ourFile.exists() shouldBe false
        }

        it("WHEN directory exists THEN return true") {
          val dirPath = "$tmpDir/${uuidFactory().randomUUID()}"
          JavaFile(dirPath).mkdirs()

          val ourFile = file(dirPath)
          ourFile.exists() shouldBe true
        }
      }

      describe("touch() tests") {
        it("WHEN file does not exist THEN create it") {
          val path = "$tmpDir/${uuidFactory().randomUUID()}.txt"
          val ourFile = file(path)

          ourFile.exists() shouldBe false
          ourFile.touch()
          ourFile.exists() shouldBe true
        }

        it("WHEN file exists THEN update last modified time") {
          val path = "$tmpDir/${uuidFactory().randomUUID()}.txt"
          val javaFile = JavaFile(path)
          javaFile.writeText("content")

          val ourFile = file(path)
          val originalLastModified = ourFile.lastModifiedEpochMillis()

          // Wait a tiny bit to ensure time difference
          Thread.sleep(10)

          ourFile.touch()

          val newLastModified = ourFile.lastModifiedEpochMillis()
          newLastModified shouldBeGreaterThanOrEqual originalLastModified
        }

        it("WHEN touching an existing file THEN does not modify its contents") {
          val path = "$tmpDir/${uuidFactory().randomUUID()}.txt"
          val ourFile = file(path)
          ourFile.touch()
          ourFile.writeText("Hello, file!")
          ourFile.touch()
          ourFile.readText() shouldBe "Hello, file!"
        }
      }

      describe("lastModifiedEpochMillis() tests") {
        it("WHEN file exists THEN return last modified time") {
          val path = "$tmpDir/${uuidFactory().randomUUID()}.txt"
          val javaFile = JavaFile(path)
          javaFile.writeText("content")

          val ourFile = file(path)
          val lastModified = ourFile.lastModifiedEpochMillis()

          lastModified shouldBeGreaterThan 0L
        }

        it("WHEN file does not exist THEN throw exception") {
          shouldThrow<AsgardFileDoesNotExistException> {
            file("$tmpDir/nonexistent_${uuidFactory().randomUUID()}.txt").lastModifiedEpochMillis()
          }
        }

        it("WHEN file was just created THEN last modified SHOULD be within bounds") {
          val preStampMillis = system().currentTimeMillis()
          Thread.sleep(2)

          val ourFile = file("$tmpDir/${uuidFactory().randomUUID()}.txt")
          ourFile.touch()
          Thread.sleep(2)

          val postStamp = system().currentTimeMillis()

          ourFile.lastModifiedEpochMillis() shouldBeGreaterThan preStampMillis
          ourFile.lastModifiedEpochMillis() shouldBeLessThan postStamp
        }
      }

      describe("isHidden property tests") {
        it("WHEN file starts with dot THEN return true") {
          val path = "$tmpDir/.hidden_${uuidFactory().randomUUID()}"
          val javaFile = JavaFile(path)
          javaFile.writeText("content")

          val ourFile = file(path)
          ourFile.isHidden shouldBe true
        }

        it("WHEN file does not start with dot THEN return false") {
          val path = "$tmpDir/visible_${uuidFactory().randomUUID()}.txt"
          val javaFile = JavaFile(path)
          javaFile.writeText("content")

          val ourFile = file(path)
          ourFile.isHidden shouldBe false
        }
      }

      describe("length() tests") {
        it("WHEN file has content THEN return content length in bytes") {
          val path = "$tmpDir/${uuidFactory().randomUUID()}.txt"
          val content = "Hello, World!"
          val javaFile = JavaFile(path)
          javaFile.writeText(content)

          val ourFile = file(path)
          ourFile.length() shouldBe content.length.toLong()
        }

        it("WHEN file is empty THEN return 0") {
          val path = "$tmpDir/${uuidFactory().randomUUID()}.txt"
          val javaFile = JavaFile(path)
          javaFile.writeText("")

          val ourFile = file(path)
          ourFile.length() shouldBe 0L
        }

        it("WHEN 2 chars THEN return 2") {
          val path = "$tmpDir/${uuidFactory().randomUUID()}.txt"
          val ourFile = file(path)
          ourFile.writeText("12")
          ourFile.length() shouldBe 2
        }

        it("WHEN newline THEN counts as one char") {
          val path = "$tmpDir/${uuidFactory().randomUUID()}.txt"
          val ourFile = file(path)
          ourFile.writeText("1\n2")
          ourFile.length() shouldBe 3
        }
      }

      describe("clear() tests") {
        it("WHEN file has content THEN clear it to empty") {
          val path = "$tmpDir/${uuidFactory().randomUUID()}.txt"
          val javaFile = JavaFile(path)
          javaFile.writeText("some content to clear")

          val ourFile = file(path)
          ourFile.clear()

          ourFile.readText() shouldBe ""
          ourFile.length() shouldBe 0L
        }

        it("WHEN file does not exist THEN do nothing (no-op)") {
          val path = "$tmpDir/nonexistent_${uuidFactory().randomUUID()}.txt"
          val ourFile = file(path)

          // Should not throw
          ourFile.clear()
          ourFile.exists() shouldBe false
        }
      }

      describe("copyTo() tests") {
        it("WHEN copying file to new location THEN create copy at destination") {
          val sourcePath = "$tmpDir/${uuidFactory().randomUUID()}.txt"
          val destPath = "$tmpDir/${uuidFactory().randomUUID()}_copy.txt"
          val content = "content to copy"

          val sourceFile = file(sourcePath)
          sourceFile.writeText(content)

          val destFile = sourceFile.copyTo(file(destPath).path)

          destFile.exists() shouldBe true
          destFile.readText() shouldBe content
          sourceFile.exists() shouldBe true // Source should still exist
        }

        it("WHEN copying to existing file with overwrite false THEN throw") {
          val sourcePath = "$tmpDir/${uuidFactory().randomUUID()}.txt"
          val destPath = "$tmpDir/${uuidFactory().randomUUID()}.txt"

          val sourceFile = file(sourcePath)
          sourceFile.writeText("source content")

          val destFile = file(destPath)
          destFile.writeText("existing content")

          shouldThrow<Exception> {
            sourceFile.copyTo(destFile.path, shouldOverwrite = false)
          }
        }

        it("WHEN copying to existing file with overwrite true THEN overwrite") {
          val sourcePath = "$tmpDir/${uuidFactory().randomUUID()}.txt"
          val destPath = "$tmpDir/${uuidFactory().randomUUID()}.txt"

          val sourceFile = file(sourcePath)
          sourceFile.writeText("source content")

          val destFile = file(destPath)
          destFile.writeText("existing content")

          sourceFile.copyTo(destFile.path, shouldOverwrite = true)

          destFile.readText() shouldBe "source content"
        }
      }

      describe("moveTo(directory) tests") {
        it("WHEN moving file to directory THEN file is moved") {
          val sourcePath = "$tmpDir/${uuidFactory().randomUUID()}.txt"
          val destDir = "$tmpDir/${uuidFactory().randomUUID()}"
          JavaFile(destDir).mkdirs()

          val sourceFile = file(sourcePath)
          sourceFile.writeText("content to move")

          val destDirectory = directory(destDir)
          val movedFile = sourceFile.moveTo(destDirectory)

          movedFile.exists() shouldBe true
          movedFile.readText() shouldBe "content to move"
          sourceFile.exists() shouldBe false // Source should be gone
          movedFile.absoluteNormalizedPathStr shouldStartWith destDir
        }

        it("WHEN moving to non-existent directory THEN throw") {
          val sourcePath = "$tmpDir/${uuidFactory().randomUUID()}.txt"
          val destDir = "$tmpDir/nonexistent_${uuidFactory().randomUUID()}"

          val sourceFile = file(sourcePath)
          sourceFile.writeText("content")

          // Directory.verifyExists() throws AsgardFileDoesNotExistException
          // which is a subclass of AsgardFileException
          shouldThrow<AsgardFileException> {
            sourceFile.moveTo(directory(destDir))
          }
        }

        it("WHEN source file does not exist THEN throw") {
          val sourcePath = "$tmpDir/nonexistent_${uuidFactory().randomUUID()}.txt"
          val destDir = "$tmpDir/${uuidFactory().randomUUID()}"
          JavaFile(destDir).mkdirs()

          shouldThrow<AsgardFileDoesNotExistException> {
            file(sourcePath).moveTo(directory(destDir))
          }
        }
      }

      describe("moveTo(file) tests") {
        it("WHEN moving file to specific destination THEN file is moved") {
          val sourcePath = "$tmpDir/${uuidFactory().randomUUID()}.txt"
          val destPath = "$tmpDir/${uuidFactory().randomUUID()}_moved.txt"

          val sourceFile = file(sourcePath)
          sourceFile.writeText("content to move")

          val destFile = file(destPath)
          val movedFile = sourceFile.moveTo(destFile)

          movedFile.exists() shouldBe true
          movedFile.readText() shouldBe "content to move"
          sourceFile.exists() shouldBe false
          movedFile.absoluteNormalizedPathStr shouldBe destPath
        }

        it("WHEN destination exists and overwrite false THEN throw") {
          val sourcePath = "$tmpDir/${uuidFactory().randomUUID()}.txt"
          val destPath = "$tmpDir/${uuidFactory().randomUUID()}.txt"

          val sourceFile = file(sourcePath)
          sourceFile.writeText("source content")

          val destFile = file(destPath)
          destFile.writeText("existing content")

          shouldThrow<AsgardFileException> {
            sourceFile.moveTo(destFile, shouldOverwrite = false)
          }
        }

        it("WHEN destination exists and overwrite true THEN overwrite") {
          val sourcePath = "$tmpDir/${uuidFactory().randomUUID()}.txt"
          val destPath = "$tmpDir/${uuidFactory().randomUUID()}.txt"

          val sourceFile = file(sourcePath)
          sourceFile.writeText("source content")

          val destFile = file(destPath)
          destFile.writeText("existing content")

          val movedFile = sourceFile.moveTo(destFile, shouldOverwrite = true)

          movedFile.readText() shouldBe "source content"
          sourceFile.exists() shouldBe false
        }
      }

      describe("toDirectory() tests") {
        it("WHEN path is directory and mustExist true THEN return Directory") {
          val dirPath = "$tmpDir/${uuidFactory().randomUUID()}"
          JavaFile(dirPath).mkdirs()

          val ourFile = file(dirPath)
          val dir = ourFile.toDirectory(mustExist = true)

          dir.absoluteNormalizedPathStr shouldBe dirPath
        }

        it("WHEN path is file and mustExist true THEN throw") {
          val path = "$tmpDir/${uuidFactory().randomUUID()}.txt"
          val javaFile = JavaFile(path)
          javaFile.writeText("content")

          val ourFile = file(path)
          shouldThrow<AsgardFileException> {
            ourFile.toDirectory(mustExist = true)
          }
        }

        it("WHEN path does not exist and mustExist true THEN throw") {
          val path = "$tmpDir/nonexistent_${uuidFactory().randomUUID()}"
          val ourFile = file(path)

          shouldThrow<AsgardFileDoesNotExistException> {
            ourFile.toDirectory(mustExist = true)
          }
        }

        it("WHEN path does not exist and mustExist false THEN return Directory") {
          val path = "$tmpDir/nonexistent_${uuidFactory().randomUUID()}"
          val ourFile = file(path)

          val dir = ourFile.toDirectory(mustExist = false)
          dir.absoluteNormalizedPathStr shouldBe path
        }

        it("WHEN toDirectory() called without args THEN defaults to not have to exist") {
          val path = "$tmpDir/${uuidFactory().randomUUID()}"
          val ourFile = file(path)
          val dir = ourFile.toDirectory()

          dir.shouldBeInstanceOf<DirectoryImpl>()
          dir.path.absoluteNormalizedPathStr shouldBe path
          dir.exists() shouldBe false
        }
      }

      describe("toDirectoryThatExists() tests") {
        it("WHEN directory exists THEN return Directory") {
          val dirPath = "$tmpDir/${uuidFactory().randomUUID()}"
          JavaFile(dirPath).mkdirs()

          val ourFile = file(dirPath)
          val dir = ourFile.toDirectoryThatExists()

          dir.absoluteNormalizedPathStr shouldBe dirPath
        }

        it("WHEN directory does not exist THEN throw") {
          val path = "$tmpDir/nonexistent_${uuidFactory().randomUUID()}"
          shouldThrow<AsgardFileDoesNotExistException> {
            file(path).toDirectoryThatExists()
          }
        }

        it("WHEN file (not directory) that exists THEN throw") {
          val path = "$tmpDir/${uuidFactory().randomUUID()}.txt"
          val ourFile = file(path)
          ourFile.writeText("Hello, file!")
          shouldThrow<AsgardFileException> {
            ourFile.toDirectoryThatExists()
          }
        }
      }

      describe("verifyExists() additional tests") {
        it("WHEN file does not exist THEN throw exception") {
          shouldThrow<AsgardFileDoesNotExistException> {
            file("$tmpDir/nonexistent_${uuidFactory().randomUUID()}.txt").verifyExists()
          }
        }

        it("WHEN file does not exist with failMsgDetails THEN exception contains details") {
          val exception =
            shouldThrow<AsgardFileDoesNotExistException> {
              file("$tmpDir/nonexistent_${uuidFactory().randomUUID()}.txt").verifyExists("custom detail message")
            }
          exception.message shouldContain "custom detail message"
        }
      }

      describe("verifyDoesNotExist() additional tests") {
        it("WHEN file does not exist THEN do nothing") {
          val ourFile = file("$tmpDir/nonexistent_${uuidFactory().randomUUID()}.txt")
          ourFile.verifyDoesNotExist() // Should not throw
        }

        it("WHEN file exists with failMsgDetails THEN exception contains details") {
          val path = "$tmpDir/${uuidFactory().randomUUID()}.txt"
          val javaFile = JavaFile(path)
          javaFile.writeText("content")

          val exception =
            shouldThrow<AsgardFileException> {
              file(path).verifyDoesNotExist("custom detail message")
            }
          exception.message shouldContain "custom detail message"
        }
      }

      describe("delete() additional tests") {
        it("WHEN deleting non-existent file THEN do nothing (no-op)") {
          val path = "$tmpDir/nonexistent_${uuidFactory().randomUUID()}.txt"
          val ourFile = file(path)

          // Should not throw
          ourFile.delete()
          ourFile.exists() shouldBe false
        }

        it("WHEN deleting directory THEN delete recursively") {
          val dirPath = "$tmpDir/${uuidFactory().randomUUID()}"
          val subDir = "$dirPath/subdir"
          val filePath = "$subDir/file.txt"

          JavaFile(subDir).mkdirs()
          JavaFile(filePath).writeText("content")

          val ourFile = file(dirPath)
          ourFile.delete()

          ourFile.exists() shouldBe false
          file(filePath).exists() shouldBe false
        }
      }

      describe("readFromEnd() tests") {
        it("WHEN reading from end THEN lines come in reverse order") {
          val path = "$tmpDir/${uuidFactory().randomUUID()}.txt"
          val javaFile = JavaFile(path)
          javaFile.writeText("line1\nline2\nline3")

          val ourFile = file(path)
          val lines = mutableListOf<String>()

          ourFile.readFromEnd { line ->
            lines.add(line)
            ShouldContinueReading.CONTINUE
          }

          lines shouldBe listOf("line3", "line2", "line1")
        }

        it("WHEN consumer returns STOP THEN stop reading") {
          val path = "$tmpDir/${uuidFactory().randomUUID()}.txt"
          val javaFile = JavaFile(path)
          javaFile.writeText("line1\nline2\nline3\nline4\nline5")

          val ourFile = file(path)
          val lines = mutableListOf<String>()

          ourFile.readFromEnd { line ->
            lines.add(line)
            if (lines.size >= 2) ShouldContinueReading.STOP else ShouldContinueReading.CONTINUE
          }

          lines shouldBe listOf("line5", "line4")
        }

        it("WHEN file is empty THEN no lines are read") {
          val path = "$tmpDir/${uuidFactory().randomUUID()}.txt"
          val javaFile = JavaFile(path)
          javaFile.writeText("")

          val ourFile = file(path)
          val lines = mutableListOf<String>()

          ourFile.readFromEnd { line ->
            lines.add(line)
            ShouldContinueReading.CONTINUE
          }

          lines shouldBe emptyList()
        }

        it("WHEN file does not exist THEN throw exception") {
          shouldThrow<AsgardFileDoesNotExistException> {
            file("$tmpDir/nonexistent_${uuidFactory().randomUUID()}.txt").readFromEnd {
              ShouldContinueReading.CONTINUE
            }
          }
        }
      }

      describe("relativeTo() tests") {
        it("WHEN file is under parent directory THEN return relative path") {
          // Use actual absolute paths with unique UUIDs to ensure proper resolution
          val parentDirPathStr = "$tmpDir/${uuidFactory().randomUUID()}"
          val subDirPathStr = "$parentDirPathStr/subdir"
          val testFilePathStr = "$subDirPathStr/file.txt"

          // Create the directory structure
          JavaFile(subDirPathStr).mkdirs()
          JavaFile(testFilePathStr).writeText("content")

          // Verify the file was created at the expected location
          JavaFile(testFilePathStr).exists() shouldBe true

          val parentDir = directory(parentDirPathStr)
          val ourFile = file(testFilePathStr)

          // Verify absolute paths are correct
          ourFile.absoluteNormalizedPathStr shouldBe testFilePathStr

          val relativePath = ourFile.relativeTo(parentDir)
          // Use relativeNormalizedPathStr since relativeTo returns a relative path
          // but FilePath.toString() returns absoluteNormalizedPathStr by design
          relativePath.relativeNormalizedPathStr shouldBe "subdir/file.txt"
        }

        it("WHEN parent dir is not a parent dir THEN throw") {
          val ourFile = file("/d1/d2/d3/f1")
          val parentSourceDir = directory("/d1/diff-dir")
          shouldThrow<AsgardPathException> {
            ourFile.relativeTo(parentSourceDir)
          }
        }
      }

      describe("reformatRelativeTo() tests") {
        it("WHEN file is in parent directory THEN return correct relative path") {
          val ourFile = file("/d1/d2/d3/f1")
          val parentSourceDir = directory("/d1")
          val dest = directory("/new-dir")
          ourFile.reformatRelativeTo(parentSourceDir, dest).absoluteNormalizedPathStr shouldBe "/new-dir/d2/d3/f1"
        }

        it("WHEN parent dir is not a parent dir THEN throw") {
          val ourFile = file("/d1/d2/d3/f1")
          val parentSourceDir = directory("/d1/diff-dir")
          val dest = directory("/new-dir")
          shouldThrow<AsgardPathException> {
            ourFile.reformatRelativeTo(parentSourceDir, dest)
          }
        }
      }

      describe("toString() tests") {
        it("WHEN calling toString THEN return absolute normalized path") {
          val ourFile = file("$tmpDir/./foo/../bar.txt")
          ourFile.toString() shouldBe "$tmpDir/bar.txt"
        }
      }

      describe("hashCode() tests") {
        it("WHEN two File objects are equal THEN their hashCodes must be equal") {
          val pathStr = "$tmpDir/foo" + "/bar.txt"
          val file1 = file(pathStr)
          val file2 = file("$tmpDir/foo/bar.txt")

          (file1 == file2) shouldBe true
          file1.hashCode() shouldBe file2.hashCode()
        }

        describe("WHEN raw paths are different but normalize to the same absolute path") {
          val currentWorkingDir = system().getPropertyOrThrow("user.dir")
          val file1 = file("some/dir/../file.txt")
          val file2 = file("$currentWorkingDir/some/file.txt")

          it("Absolute paths should be equal") {
            file1.absoluteNormalizedPathStr shouldBe file2.absoluteNormalizedPathStr
          }

          it("Hash codes should be equal") {
            file1.hashCode() shouldBe file2.hashCode()
          }

          it("Equality should be true") {
            (file1 == file2) shouldBe true
          }
        }

        it("WHEN two File objects are not equal THEN their hashCodes might be different (though not guaranteed)") {
          val filePath1 = file("$tmpDir/foo.txt")
          val filePath2 = file("$tmpDir/bar.txt")

          (filePath1 == filePath2) shouldBe false
          filePath1.hashCode() shouldNotBe filePath2.hashCode()
        }
      }

      describe("equality tests") {
        it("WHEN two files have same path THEN they are equal") {
          val file1 = file("$tmpDir/foo.txt")
          val file2 = file("$tmpDir/foo.txt")
          file1 shouldBe file2
        }

        it("WHEN two files have different paths THEN they are not equal") {
          val file1 = file("$tmpDir/foo.txt")
          val file2 = file("$tmpDir/bar.txt")
          file1 shouldNotBe file2
        }

        it("WHEN two files are the same object THEN they are equal") {
          val file1 = file("$tmpDir/foo.txt")
          val file2 = file1
          file2 shouldBe file1
        }
      }

      describe("file() factory tests") {
        it("should create file while in JVM") {
          file("test.txt").shouldBeInstanceOf<File>()
        }
      }

      describe("moveTo(Directory, shouldOverwrite) tests") {
        describe("GIVEN shouldOverwrite is false") {
          it("WHEN source file exists and no matching name in destination dir THEN move") {
            val sourceFileName = "${uuidFactory().randomUUID()}.txt"
            val sourcePath = "$tmpDir/$sourceFileName"
            val destDirPath = "$tmpDir/${uuidFactory().randomUUID()}"
            val destPath = "$destDirPath/$sourceFileName"

            val sourceFile = file(sourcePath)
            sourceFile.writeText("val-1")

            val destDir = directory(destDirPath)
            destDir.mkdirs()

            sourceFile.moveTo(destDir, shouldOverwrite = false)

            sourceFile.exists() shouldBe false
            file(destPath).exists() shouldBe true
            file(destPath).readText() shouldBe "val-1"
          }

          it("WHEN source file exists and matching name in destination dir THEN throw") {
            val sourceFileName = "${uuidFactory().randomUUID()}.txt"
            val sourcePath = "$tmpDir/$sourceFileName"
            val destDirPath = "$tmpDir/${uuidFactory().randomUUID()}"
            val destPath = "$destDirPath/$sourceFileName"

            val sourceFile = file(sourcePath)
            sourceFile.writeText("val-1")

            val destDir = directory(destDirPath)
            destDir.mkdirs()
            file(destPath).writeText("val-2")

            shouldThrow<AsgardFileException> {
              sourceFile.moveTo(destDir, shouldOverwrite = false)
            }
          }
        }

        describe("GIVEN shouldOverwrite is true") {
          it("WHEN source file exists and no matching name in destination dir THEN move") {
            val sourceFileName = "${uuidFactory().randomUUID()}.txt"
            val sourcePath = "$tmpDir/$sourceFileName"
            val destDirPath = "$tmpDir/${uuidFactory().randomUUID()}"
            val destPath = "$destDirPath/$sourceFileName"

            val sourceFile = file(sourcePath)
            sourceFile.writeText("val-1")

            val destDir = directory(destDirPath)
            destDir.mkdirs()

            sourceFile.moveTo(destDir, shouldOverwrite = true)

            sourceFile.exists() shouldBe false
            file(destPath).exists() shouldBe true
            file(destPath).readText() shouldBe "val-1"
          }

          it("WHEN source file exists and matching name in destination dir THEN overwrite") {
            val sourceFileName = "${uuidFactory().randomUUID()}.txt"
            val sourcePath = "$tmpDir/$sourceFileName"
            val destDirPath = "$tmpDir/${uuidFactory().randomUUID()}"
            val destPath = "$destDirPath/$sourceFileName"

            val sourceFile = file(sourcePath)
            sourceFile.writeText("val-1")

            val destDir = directory(destDirPath)
            destDir.mkdirs()
            file(destPath).writeText("val-2")

            sourceFile.moveTo(destDir, shouldOverwrite = true)

            sourceFile.exists() shouldBe false
            file(destPath).exists() shouldBe true
            file(destPath).readText() shouldBe "val-1"
          }
        }
      }
    }
  })
