package com.thorg.core.noteName.truncation

import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe

class TruncationConfigTest :
  AsgardDescribeSpec({

    describe("GIVEN TruncationConfig") {

      describe("WHEN creating with valid parameters") {
        it("THEN should create with default values") {
          val config = TruncationConfig()

          config.beginningPercentage shouldBe 25
          config.endPercentage shouldBe 75
        }

        it("THEN should create with custom valid values") {
          val config = TruncationConfig(beginningPercentage = 30, endPercentage = 70)

          config.beginningPercentage shouldBe 30
          config.endPercentage shouldBe 70
        }

        it("THEN should create with 0/100 split") {
          val config = TruncationConfig(beginningPercentage = 0, endPercentage = 100)

          config.beginningPercentage shouldBe 0
          config.endPercentage shouldBe 100
        }

        it("THEN should create with 100/0 split") {
          val config = TruncationConfig(beginningPercentage = 100, endPercentage = 0)

          config.beginningPercentage shouldBe 100
          config.endPercentage shouldBe 0
        }

        it("THEN should create with 50/50 split") {
          val config = TruncationConfig(beginningPercentage = 50, endPercentage = 50)

          config.beginningPercentage shouldBe 50
          config.endPercentage shouldBe 50
        }
      }

      describe("WHEN creating with invalid beginningPercentage") {
        it("THEN should throw exception for negative value") {
          val exception =
            shouldThrow<IllegalArgumentException> {
              TruncationConfig(beginningPercentage = -1, endPercentage = 101)
            }
          exception.message shouldBe "beginningPercentage must be between 0 and 100."
        }

        it("THEN should throw exception for value > 100") {
          val exception =
            shouldThrow<IllegalArgumentException> {
              TruncationConfig(beginningPercentage = 101, endPercentage = -1)
            }
          exception.message shouldBe "beginningPercentage must be between 0 and 100."
        }

        it("THEN should throw exception for extreme negative value") {
          val exception =
            shouldThrow<IllegalArgumentException> {
              TruncationConfig(beginningPercentage = -999, endPercentage = 1099)
            }
          exception.message shouldBe "beginningPercentage must be between 0 and 100."
        }
      }

      describe("WHEN creating with invalid endPercentage") {
        it("THEN should throw exception for negative value") {
          val exception =
            shouldThrow<IllegalArgumentException> {
              TruncationConfig(beginningPercentage = 50, endPercentage = -1)
            }
          exception.message shouldBe "endPercentage must be between 0 and 100."
        }

        it("THEN should throw exception for value > 100") {
          val exception =
            shouldThrow<IllegalArgumentException> {
              TruncationConfig(beginningPercentage = 0, endPercentage = 101)
            }
          exception.message shouldBe "endPercentage must be between 0 and 100."
        }

        it("THEN should throw exception for extreme positive value") {
          val exception =
            shouldThrow<IllegalArgumentException> {
              TruncationConfig(beginningPercentage = 0, endPercentage = 9999)
            }
          exception.message shouldBe "endPercentage must be between 0 and 100."
        }
      }

      describe("WHEN creating with percentages that don't sum to 100") {
        it("THEN should throw exception when sum is less than 100") {
          val exception =
            shouldThrow<IllegalArgumentException> {
              TruncationConfig(beginningPercentage = 30, endPercentage = 60)
            }
          exception.message shouldBe "The sum of beginningPercentage and endPercentage must be 100."
        }

        it("THEN should throw exception when sum is greater than 100") {
          val exception =
            shouldThrow<IllegalArgumentException> {
              TruncationConfig(beginningPercentage = 60, endPercentage = 60)
            }
          exception.message shouldBe "The sum of beginningPercentage and endPercentage must be 100."
        }

        it("THEN should throw exception for extreme case") {
          val exception =
            shouldThrow<IllegalArgumentException> {
              TruncationConfig(beginningPercentage = 1, endPercentage = 1)
            }
          exception.message shouldBe "The sum of beginningPercentage and endPercentage must be 100."
        }

        it("THEN should throw exception for both values at boundaries but wrong sum") {
          val exception =
            shouldThrow<IllegalArgumentException> {
              TruncationConfig(beginningPercentage = 99, endPercentage = 0)
            }
          exception.message shouldBe "The sum of beginningPercentage and endPercentage must be 100."
        }
      }

      describe("WHEN creating with edge case combinations") {
        it("THEN should handle multiple validation failures (beginningPercentage checked first)") {
          // When multiple validations fail, the first one encountered should throw
          val exception =
            shouldThrow<IllegalArgumentException> {
              TruncationConfig(beginningPercentage = -1, endPercentage = -1)
            }
          exception.message shouldBe "beginningPercentage must be between 0 and 100."
        }

        it("THEN should handle boundary valid values") {
          // Edge case: exactly at boundaries but valid
          val config1 = TruncationConfig(beginningPercentage = 0, endPercentage = 100)
          config1.beginningPercentage shouldBe 0
          config1.endPercentage shouldBe 100

          val config2 = TruncationConfig(beginningPercentage = 100, endPercentage = 0)
          config2.beginningPercentage shouldBe 100
          config2.endPercentage shouldBe 0
        }
      }

      describe("WHEN testing data class behavior") {
        it("THEN should support equality") {
          val config1 = TruncationConfig(beginningPercentage = 30, endPercentage = 70)
          val config2 = TruncationConfig(beginningPercentage = 30, endPercentage = 70)
          val config3 = TruncationConfig(beginningPercentage = 40, endPercentage = 60)

          (config1 == config2) shouldBe true
          (config1 == config3) shouldBe false
        }

        it("THEN should support copy") {
          val original = TruncationConfig(beginningPercentage = 40, endPercentage = 60)
          val copied = original.copy(beginningPercentage = 20, endPercentage = 80)

          original.beginningPercentage shouldBe 40
          original.endPercentage shouldBe 60
          copied.beginningPercentage shouldBe 20
          copied.endPercentage shouldBe 80
        }

        it("THEN should validate even when created via copy") {
          val original = TruncationConfig(beginningPercentage = 50, endPercentage = 50)

          val exception =
            shouldThrow<IllegalArgumentException> {
              original.copy(beginningPercentage = 30, endPercentage = 60)
            }
          exception.message shouldBe "The sum of beginningPercentage and endPercentage must be 100."
        }
      }
    }
  })
