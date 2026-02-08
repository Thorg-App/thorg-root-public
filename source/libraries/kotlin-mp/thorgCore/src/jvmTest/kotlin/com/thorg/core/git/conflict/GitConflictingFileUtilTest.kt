package com.thorg.core.git.conflict

import com.asgard.core.file.impl.listDirectories
import com.asgard.gitTestTools.TestConflictCreator
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.extensionMethods.normalizeLineEndings
import com.asgard.testTools.shouldRegenerateTestData
import com.thorg.testsetup.ThorgCoreTestFileReader
import com.thorg.testsetup.UnitTestFactory
import io.kotest.matchers.shouldBe

private const val TEST_DIR_WITH_SUBDIRS = "GitConflictingFileUtilTest"

/** Look at documentation of [[TestConflictCreator.generateConflictFilesInAllSubdirectories]] */
class GitConflictingFileUtilTestDataGenerator :
  AsgardDescribeSpec({

    describe("generate_test_data")
      .config(enabledIf = { tc -> shouldRegenerateTestData() }) {
        it("generate_test_data") {
          TestConflictCreator.generateConflictFilesInAllSubdirectories(
            ThorgCoreTestFileReader.getTestDirInSourceDir(
              TEST_DIR_WITH_SUBDIRS,
            ),
          )
        }
      }
  })

class GitConflictingFileUtilTest :
  AsgardDescribeSpec({
    val util = GitConflictingFileUtil()

    describe("getMarkdownPartOfConflict") {
      ThorgCoreTestFileReader
        .getTestDirInSourceDir(TEST_DIR_WITH_SUBDIRS)
        .listDirectories()
        .forEach { directory ->
          describe(directory.path.name) {
            it("THEN we are able to get expected markdown content") {
              val conflictFile = directory.resolve("conflict.md")
              val parsedConflictFile = UnitTestFactory.gitConflictingFilerParser().parse(conflictFile)

              val expectedMarkdown = directory.resolve("expected_markdown.md").readText().normalizeLineEndings()
              val actual = util.getMarkdownPartOfConflict(parsedConflictFile).normalizeLineEndings()

              actual shouldBe expectedMarkdown
            }
          }
        }
    }
  })
