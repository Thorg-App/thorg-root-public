package com.thorg.core.markdown.shallowParse.data

import com.asgard.core.file.file
import com.asgard.core.file.impl.filePath
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe

class ShallowParsedResultTest :
  AsgardDescribeSpec({

    describe("QuickParsedResult.nonParseableOrMissing") {
      it("WHEN called with failure reason THEN parseFailReason is set") {
        val file = file(filePath("tmp", "test.md"))
        val reason = ShallowParseStatus.MissingRequiredField("id")
        val result = ShallowParsedResult.nonParseable(file, "metadata", reason)

        result.status.isShallowParseSuccess shouldBe false
        result.status.shouldNotBeNull()
        result.status shouldBe reason
      }
    }
  })
