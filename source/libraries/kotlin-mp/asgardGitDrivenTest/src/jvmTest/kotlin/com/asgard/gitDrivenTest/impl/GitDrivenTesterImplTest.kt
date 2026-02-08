package com.asgard.gitDrivenTest.impl

import com.asgard.gitDrivenTest.UnitTestFactory
import com.asgard.gitDrivenTest.gitDrivenTester
import com.asgard.testTools.exception.TestVerifyException
import com.asgard.testTools.isIntegTestEnabled
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.string.shouldNotContain
import kotlin.test.assertFailsWith

const val commitFileWithNumberHas1 = "4af71ec10cf40eb4e4c7667056c687c90cb54ca2"
const val commitFileWithNumberHas2 = "2921769ef02d511d968ee3daf0be9f5250e58fcd"

class GitDrivenTesterImplTest :
  DescribeSpec({

    describe("GIVEN git driven tester").config(enabledIf = { isIntegTestEnabled() }) {
      val gitDrivenTester =
        gitDrivenTester(
          UnitTestFactory.outFactory(),
          additionalTestFolderPrefix = "GitDrivenTesterImplTest-1",
        )

      val fileWithNumber =
        gitDrivenTester
          .repoDirectory()
          .resolve("file-with-number.txt")

      describe("WHERE is the test repo") {
        it("THEN not in thorg root path, should be a copy somewhere else") {
          val repoDirectory = gitDrivenTester.repoDirectory()
          repoDirectory.absoluteNormalizedPathStr shouldNotContain "thorg-root"
        }
      }

      describe("WHEN reset hard to commit") {
        gitDrivenTester.setStateToCommit(commitFileWithNumberHas1)

        it("THEN validate state matches commit") {
          gitDrivenTester.validateStateMatchesCommit(commitFileWithNumberHas1)
        }

        describe("WHEN I modify a file within the repo THEN it matches expected commit") {
          describe("WHEN I modify file within repo") {
            fileWithNumber.writeText("2\n")

            it("THEN validate state matches commit") {
              gitDrivenTester.validateStateMatchesCommit(commitFileWithNumberHas2)
            }
          }
        }

        it("WHEN shorthand commit is used THEN work") {
          gitDrivenTester.setStateToCommit(commitFileWithNumberHas1)
          val shortHash = commitFileWithNumberHas2.take(7)
          shortHash.length shouldBe 7
          gitDrivenTester.setStateToCommit(shortHash)

          gitDrivenTester.validateStateMatchesCommit(commitFileWithNumberHas2)
        }

        it("WHEN the file does not match the commit THEN throw test verify exception") {
          fileWithNumber.writeText("3\n")

          assertFailsWith<TestVerifyException> {
            gitDrivenTester.validateStateMatchesCommit(commitFileWithNumberHas2)
          }
        }

        it("WHEN new file is added not accounted by expected commit THEN throw") {
          gitDrivenTester.setStateToCommit(commitFileWithNumberHas1)
          gitDrivenTester.validateStateMatchesCommit(commitFileWithNumberHas1)

          gitDrivenTester
            .repoDirectory()
            .resolve("new-file.txt")
            .writeText("new file")

          assertFailsWith<TestVerifyException> {
            gitDrivenTester.validateStateMatchesCommit(commitFileWithNumberHas1)
          }
        }

        it("WHEN expected file is removed THEN throw") {
          gitDrivenTester.setStateToCommit(commitFileWithNumberHas1)
          gitDrivenTester.validateStateMatchesCommit(commitFileWithNumberHas1)

          fileWithNumber.delete()

          assertFailsWith<TestVerifyException> {
            gitDrivenTester.validateStateMatchesCommit(commitFileWithNumberHas1)
          }
        }

        it("WHEN a new file is added without performing validation AND hard reset is used THEN tester is clean") {
          gitDrivenTester.setStateToCommit(commitFileWithNumberHas1)
          gitDrivenTester.validateStateMatchesCommit(commitFileWithNumberHas1)

          gitDrivenTester
            .repoDirectory()
            .resolve("new-file.txt")
            .writeText("new file")

          gitDrivenTester.setStateToCommit(commitFileWithNumberHas1)

          gitDrivenTester.validateStateMatchesCommit(commitFileWithNumberHas1)
        }
      }

      describe("WHEN asking for another gitDrivenTester") {
        it("By default give one pointing to the same test dir") {
          val anotherGitDrivenTester =
            gitDrivenTester(
              UnitTestFactory.outFactory(),
              additionalTestFolderPrefix = "GitDrivenTesterImplTest-2",
            )

          anotherGitDrivenTester.repoDirectory() shouldBe gitDrivenTester.repoDirectory()
        }

        it("When reuseCopiedRepo is false THEN give one pointing to a different test dir") {
          val anotherGitDrivenTester =
            gitDrivenTester(
              UnitTestFactory.outFactory(),
              reuseCopiedRepo = false,
              additionalTestFolderPrefix = "GitDrivenTesterImplTest-3",
            )

          anotherGitDrivenTester.repoDirectory() shouldNotBe gitDrivenTester.repoDirectory()
        }
      }
    }
  })
