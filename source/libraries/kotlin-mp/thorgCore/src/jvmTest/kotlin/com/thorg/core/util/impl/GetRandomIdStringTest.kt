package com.thorg.core.util.impl

import com.thorg.core.Constants
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.comparables.shouldBeGreaterThan
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe

class GetRandomIdStringTest :
  DescribeSpec({
    describe("Random alpha numeric id") {
      it("should generate a random alpha numeric id") {
        getRandomAlphaNumericIdString() shouldNotBe getRandomAlphaNumericIdString()
      }
      it("should constant amount of chars") {
        getRandomAlphaNumericIdString().length shouldBe Constants.ID.ALPHA_NUMERIC_ID_DEFAULT_LENGTH
      }

      it("length should be more than 20 chars") {
        getRandomAlphaNumericIdString().length shouldBeGreaterThan 20
      }
    }
  })
