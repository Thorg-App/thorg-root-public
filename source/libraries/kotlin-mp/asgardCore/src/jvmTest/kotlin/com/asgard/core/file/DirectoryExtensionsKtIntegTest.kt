package com.asgard.core.file

import com.asgard.core.exception.base.AsgardBaseException
import com.asgard.testTools.TestPathMakerV2
import com.asgard.testTools.isIntegTestEnabled
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.common.ExperimentalKotest
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

@OptIn(ExperimentalKotest::class)
class DirectoryExtensionsKtIntegTest :
  DescribeSpec({

    describe("DirectoryExtensionsKtTest").config(isIntegTestEnabled()) {

      /** Marking as integ test to keep the build quick. */
      describe("verifyDoesNotContainFileNamesAs") {
        val pathMaker = TestPathMakerV2.instance()

        it("should throw when file name matches") {
          val fileName = "file1"

          val copiedClashFile =
            pathMaker
              .getBrandNewFolderInTmpDir()
              .resolve(fileName)
              .writeText("val-1", ExtraFileWriteOptions.CREATE_DIRECTORY_PATHS)

          val dirUnderTest = pathMaker.getBrandNewFolderInTmpDir()

          dirUnderTest.resolve(fileName).writeText("val-2", ExtraFileWriteOptions.CREATE_DIRECTORY_PATHS)

          val exception =
            shouldThrow<AsgardBaseException> {
              dirUnderTest.verifyDoesNotContainFileNamesAs(listOf(copiedClashFile))
            }

          exception.message shouldBe "Directory contains file names that match the file names of the given list"
          exception.values.any {
            val value = it.value
            value is Collection<*> && value.contains(fileName)
          } shouldBe true
        }

        it("should not throw when file name is different") {

          val copiedFile =
            pathMaker
              .getBrandNewFolderInTmpDir()
              .resolve("file-1")
              .writeText("val-1", ExtraFileWriteOptions.CREATE_DIRECTORY_PATHS)

          val dirUnderTest = pathMaker.getBrandNewFolderInTmpDir()

          dirUnderTest
            .resolve("file-2")
            .writeText("val-2", ExtraFileWriteOptions.CREATE_DIRECTORY_PATHS)

          dirUnderTest.verifyDoesNotContainFileNamesAs(listOf(copiedFile))
        }
      }
    }
  })
