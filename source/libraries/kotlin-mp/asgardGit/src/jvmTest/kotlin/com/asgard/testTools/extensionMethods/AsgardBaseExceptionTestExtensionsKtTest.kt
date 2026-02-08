package com.asgard.testTools.extensionMethods

import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.exception.base.AsgardBaseException
import com.asgard.core.file.impl.FileImpl
import com.asgard.core.thorgSpecific.data.ThorgDocNoteId
import com.asgard.testTools.exception.TestVerifyException
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

class AsgardBaseExceptionTestExtensionsKtTest :
  DescribeSpec({

    describe("shouldHaveThorgDocId") {
      context("when the exception has a ThorgDocId") {
        val exception =
          AsgardBaseException(
            "test message",
            Val(ThorgDocNoteId.NoteName, ValType.SERVER_DOC_NOTE_ID),
          )

        it("WHEN matching thorg id no exception is thrown") {
          exception.shouldHaveThorgDocId(ThorgDocNoteId.NoteName)
        }

        it("WHEN mismatch thorg id THEN exception is thrown") {
          shouldThrow<TestVerifyException> {
            exception.shouldHaveThorgDocId(ThorgDocNoteId.NoteFrontMatterMustHaveValidId)
          }
        }
      }
    }

    describe("shouldHaveFileWithName") {
      it("WHEN the exception has a file with the given name THEN no exception is thrown") {
        val exception =
          AsgardBaseException(
            "test message",
            Val(FileImpl("test_file.txt"), ValType.FILE),
          )

        exception.shouldHaveFileWithName("test_file.txt")
      }

      it("WHEN the exception has a file with a different name THEN exception is thrown") {
        val exception =
          AsgardBaseException(
            "test message",
            Val(FileImpl("test_file.txt"), ValType.FILE),
          )

        val exc =
          shouldThrow<TestVerifyException> {
            exception.shouldHaveFileWithName("some_other_file.txt")
          }
        exc.message shouldBe "Expected test_file.txt to be equal to some_other_file.txt"
      }
    }
  })
