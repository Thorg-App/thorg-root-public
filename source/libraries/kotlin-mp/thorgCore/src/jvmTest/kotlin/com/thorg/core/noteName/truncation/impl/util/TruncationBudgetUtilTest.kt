package com.thorg.core.noteName.truncation.impl.util

import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.thorg.core.noteName.truncation.TruncationConfig
import io.kotest.matchers.shouldBe

class TruncationBudgetUtilTest :
  AsgardDescribeSpec({

    describe("GIVEN budget 100 and 50% split") {
      val config = TruncationConfig(beginningPercentage = 50, endPercentage = 50)

      describe("WHEN calculateBudgets") {
        val result = TruncationBudgetUtil.calculateBudgets(totalBudget = 100, config = config)

        it("THEN left budget is 50") {
          result.leftBudget shouldBe 50
        }

        it("THEN right budget is 50") {
          result.rightBudget shouldBe 50
        }
      }
    }

    describe("GIVEN budget 100 and 70% split") {
      val config = TruncationConfig(beginningPercentage = 70, endPercentage = 30)

      describe("WHEN calculateBudgets") {
        val result = TruncationBudgetUtil.calculateBudgets(totalBudget = 100, config = config)

        it("THEN left budget is 70") {
          result.leftBudget shouldBe 70
        }

        it("THEN right budget is 30") {
          result.rightBudget shouldBe 30
        }
      }
    }

    describe("GIVEN budget 101 and 50% split") {
      val config = TruncationConfig(beginningPercentage = 50, endPercentage = 50)

      describe("WHEN calculateBudgets") {
        val result = TruncationBudgetUtil.calculateBudgets(totalBudget = 101, config = config)

        it("THEN left budget is 50 due to toInt truncation") {
          // (101 * 50 / 100.0).toInt() = (50.5).toInt() = 50
          result.leftBudget shouldBe 50
        }

        it("THEN right budget is 51 (remainder goes to right)") {
          // 101 - 50 = 51
          result.rightBudget shouldBe 51
        }
      }
    }

    describe("GIVEN budget 0") {
      val config = TruncationConfig(beginningPercentage = 50, endPercentage = 50)

      describe("WHEN calculateBudgets") {
        val result = TruncationBudgetUtil.calculateBudgets(totalBudget = 0, config = config)

        it("THEN left budget is 0") {
          result.leftBudget shouldBe 0
        }

        it("THEN right budget is 0") {
          result.rightBudget shouldBe 0
        }
      }
    }
  })
