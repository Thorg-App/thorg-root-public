package com.asgard.git.exception

import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain

class AsgardGitExceptionTest :
  DescribeSpec({

    describe("constructor with 'message: String, vararg values: Val'") {
      it("WHEN used without vals THEN Works without Vals") {
        val exc = AsgardGitException("message-val")
        exc.values.size shouldBe 0

        exc.message shouldContain "message-val"
      }

      describe("WHEN used with Vals") {
        val exc = AsgardGitException("message-val", Val("val1", ValType.GIT_BRANCH_NAME), Val("val2", ValType.FILE_NAME))
        it("GIT_BRANCH_NAME Val (first val) is there") {
          exc.values.size shouldBe 2
          exc.values[0].value shouldBe "val1"
          exc.values[0].valType shouldBe ValType.GIT_BRANCH_NAME
        }

        it("FILE_NAME Val (second val) is there") {
          exc.values.size shouldBe 2
          exc.values[1].value shouldBe "val2"
          exc.values[1].valType shouldBe ValType.FILE_NAME
        }
      }
    }
  })
