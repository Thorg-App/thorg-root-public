package com.asgard.core.file

import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe

class FileExtensionTest :
  DescribeSpec({

    describe("code coverage") {
      it("constructor") {
        val fileExtension = FileExtension.MARKDOWN
        fileExtension shouldNotBe null

        fileExtension.value shouldBe "md"
      }
    }
  })
