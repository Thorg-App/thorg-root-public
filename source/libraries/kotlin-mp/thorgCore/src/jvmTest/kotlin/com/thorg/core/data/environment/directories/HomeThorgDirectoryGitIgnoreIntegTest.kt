package com.thorg.core.data.environment.directories

import com.asgard.core.file.directory
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.isIntegTestEnabled
import io.kotest.assertions.withClue
import io.kotest.common.ExperimentalKotest
import io.kotest.engine.spec.tempdir
import io.kotest.matchers.file.shouldExist
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import java.io.File as JavaFile

@OptIn(ExperimentalKotest::class)
class HomeThorgDirectoryGitIgnoreIntegTest :
  AsgardDescribeSpec({

    describe("GIVEN a HomeThorgDirectory instance").config(enabledIf = { isIntegTestEnabled() }) {
      lateinit var tempDir: JavaFile
      lateinit var homeThorgDirectory: HomeThorgDirectory
      lateinit var gitIgnoreFile: JavaFile

      beforeEach {
        tempDir = tempdir()
        homeThorgDirectory = HomeThorgDirectory(directory(tempDir.path))
        gitIgnoreFile = JavaFile(tempDir.path, ".gitignore")
      }

      describe("WHEN ensureGitIgnoreConfigured is called") {
        it("THEN it should create the directory structure if it doesn't exist") {
          // Verify directories don't exist initially
          val notUnderScmDir = JavaFile(tempDir.path, NotUnderScmHomeDir.DIR_NAME)
          withClue("PRECONDITION: not-under-scm directory should not exist initially") {
            notUnderScmDir.exists() shouldBe false
          }

          // Execute
          homeThorgDirectory.ensureGitIgnoreConfigured(outFactory)

          // Verify
          withClue("THEN the not-under-scm directory should be created") {
            notUnderScmDir.shouldExist()
            notUnderScmDir.isDirectory shouldBe true
          }
        }

        it("THEN it should create .gitignore file with the not-under-scm entry") {
          // Verify .gitignore doesn't exist initially
          withClue("PRECONDITION: .gitignore should not exist initially") {
            gitIgnoreFile.exists() shouldBe false
          }

          // Execute
          homeThorgDirectory.ensureGitIgnoreConfigured(outFactory)

          // Verify
          withClue("THEN the .gitignore file should be created") {
            gitIgnoreFile.shouldExist()
          }

          val content = gitIgnoreFile.readText()
          withClue("THEN the .gitignore should contain the not-under-scm entry with trailing slash") {
            content shouldContain "${NotUnderScmHomeDir.DIR_NAME}/"
          }

          withClue("THEN the .gitignore should contain an explanatory comment") {
            content shouldContain "# Thorg-created gitignore entry"
          }
        }

        it("THEN it should use trailing slash pattern (directory pattern, not file pattern)") {
          homeThorgDirectory.ensureGitIgnoreConfigured(outFactory)

          val content = gitIgnoreFile.readText()
          withClue("THEN the entry should have trailing slash (matches directory)") {
            content shouldContain "${NotUnderScmHomeDir.DIR_NAME}/"
          }

          withClue("THEN the entry should NOT be a wildcard pattern") {
            content.contains("${NotUnderScmHomeDir.DIR_NAME}/*") shouldBe false
          }
        }

        it("THEN it should be idempotent (multiple calls don't duplicate entries)") {
          // Call once
          homeThorgDirectory.ensureGitIgnoreConfigured(outFactory)
          val contentAfterFirstCall = gitIgnoreFile.readText()

          // Call again
          homeThorgDirectory.ensureGitIgnoreConfigured(outFactory)
          val contentAfterSecondCall = gitIgnoreFile.readText()

          // Verify
          withClue("THEN the content should be identical after multiple calls") {
            contentAfterSecondCall shouldBe contentAfterFirstCall
          }

          withClue("THEN the gitignore entry line should appear exactly once") {
            val entryPattern = "${NotUnderScmHomeDir.DIR_NAME}/"
            val entryCount = contentAfterSecondCall.lines().count { it == entryPattern }
            entryCount shouldBe 1
          }
        }

        it("THEN it should work when directories already exist") {
          // Pre-create the directory
          val notUnderScmDir = JavaFile(tempDir.path, NotUnderScmHomeDir.DIR_NAME)
          notUnderScmDir.mkdirs()

          withClue("PRECONDITION: not-under-scm directory should exist") {
            notUnderScmDir.shouldExist()
          }

          // Execute
          homeThorgDirectory.ensureGitIgnoreConfigured(outFactory)

          // Verify
          withClue("THEN the .gitignore file should still be created") {
            gitIgnoreFile.shouldExist()
          }

          val content = gitIgnoreFile.readText()
          withClue("THEN the .gitignore should contain the correct entry") {
            content shouldContain "${NotUnderScmHomeDir.DIR_NAME}/"
          }
        }

        it("THEN it should work when .gitignore already exists with other entries") {
          // Pre-create .gitignore with some content
          val initialContent = "# Existing entries\n*.tmp\nbuild/\n"
          gitIgnoreFile.writeText(initialContent)

          // Execute
          homeThorgDirectory.ensureGitIgnoreConfigured(outFactory)

          // Verify
          val finalContent = gitIgnoreFile.readText()
          withClue("THEN the original content should be preserved") {
            finalContent shouldContain "*.tmp"
            finalContent shouldContain "build/"
          }

          withClue("THEN the new entry should be added") {
            finalContent shouldContain "${NotUnderScmHomeDir.DIR_NAME}/"
          }
        }
      }

      describe("WHEN ensureDirectoriesExist is called through ensureGitIgnoreConfigured") {
        it("THEN it should create parent and child directories") {
          homeThorgDirectory.ensureGitIgnoreConfigured(outFactory)

          val notUnderScmDir = JavaFile(tempDir.path, NotUnderScmHomeDir.DIR_NAME)
          withClue("THEN the not-under-scm directory should exist") {
            notUnderScmDir.shouldExist()
            notUnderScmDir.isDirectory shouldBe true
          }

          withClue("THEN the parent directory (homeThorgDirectory) should exist") {
            tempDir.shouldExist()
            tempDir.isDirectory shouldBe true
          }
        }
      }

      describe("WHEN DIR_NAME constant is used") {
        it("THEN it should match the actual directory name") {
          homeThorgDirectory.ensureGitIgnoreConfigured(outFactory)

          val actualDirName = NotUnderScmHomeDir.DIR_NAME
          val notUnderScmDir = JavaFile(tempDir.path, actualDirName)

          withClue("THEN the directory with DIR_NAME should exist") {
            notUnderScmDir.shouldExist()
          }

          withClue("THEN DIR_NAME should be 'not-under-scm'") {
            actualDirName shouldBe "not-under-scm"
          }
        }
      }
    }
  })
