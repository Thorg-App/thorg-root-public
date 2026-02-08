package com.asgard.core.util.preconditions

import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

class OnlyOneIsNotNullTest :
  DescribeSpec({

    describe("onlyOneIsNotNull") {

      describe("Should return TRUE") {
        it("WHEN first is NOT null and second IS null") {
          onlyOneIsNotNull("value", null) shouldBe true
          onlyOneIsNotNull(42, null) shouldBe true
          onlyOneIsNotNull(listOf(1, 2, 3), null) shouldBe true
        }

        it("WHEN first IS null and second is NOT null") {
          onlyOneIsNotNull(null, "value") shouldBe true
          onlyOneIsNotNull(null, 42) shouldBe true
          onlyOneIsNotNull(null, listOf(1, 2, 3)) shouldBe true
        }
      }

      describe("Should return FALSE") {
        it("WHEN BOTH ARE null") {
          onlyOneIsNotNull(null, null) shouldBe false
        }

        it("WHEN BOTH are NOT null") {
          onlyOneIsNotNull("first", "second") shouldBe false
          onlyOneIsNotNull(1, 2) shouldBe false
          onlyOneIsNotNull(listOf(1), mapOf("a" to 1)) shouldBe false
        }
      }

      it("should handle different types correctly") {
        onlyOneIsNotNull("string", null) shouldBe true
        onlyOneIsNotNull(null, 123) shouldBe true
        onlyOneIsNotNull(Unit, null) shouldBe true
        onlyOneIsNotNull(null, emptyList<String>()) shouldBe true
      }
    }
  })
