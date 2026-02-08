package com.asgard.git.internal

import com.asgard.core.file.impl.listDirectories
import com.asgard.testTools.impl.TestReaderImpl
import io.kotest.core.spec.style.DescribeSpec
import kotlin.test.assertEquals

class GitConflictingFileImplTest :
  DescribeSpec({
    val testReader = TestReaderImpl(GitConflictingFileImplTest::class)

    describe("GitConflictingFileImplTest reconstructTestCases") {

      testReader
        .getTestDir("GitConflictingFileImplTest")
        .listDirectories()
        .forEach { testDir ->
          run {
            describe(testDir.path.name) {
              val conflictFile = testDir.resolve("conflict.txt")

              val conflictingFile = GitConflictingFileParser().parse(conflictFile)

              it("THEN Able to reconstruct ours") {
                assertEquals(
                  testDir.resolve("ours.txt").readText().replace("\r\n", "\n"),
                  conflictingFile.oursContent(),
                )
              }

              it("THEN Able to reconstruct theirs") {
                assertEquals(
                  testDir.resolve("theirs.txt").readText().replace("\r\n", "\n"),
                  conflictingFile.theirsContent(),
                )
              }
            }
          }
        }
    }
  })
