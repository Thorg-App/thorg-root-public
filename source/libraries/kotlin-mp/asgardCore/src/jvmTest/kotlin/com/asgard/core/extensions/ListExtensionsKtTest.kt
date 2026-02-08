package com.asgard.core.extensions

import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe

class ListExtensionsKtTest :
  AsgardDescribeSpec({

    describe("List<T>.splitAt") {
      context("valid split at 498 on a 500‑element list") {
        val list = (1..500).toList()
        val result = list.splitAt(498)

        it("has before of size 498") {
          result.before shouldHaveSize 498
        }
        it("has after of size 2") {
          result.after shouldHaveSize 2
        }
        it("recombines to original") {
          (result.before + result.after) shouldBe list
        }
      }

      context("valid split at 0 on a 2‑element list") {
        val list = listOf(1, 2)
        val result = list.splitAt(0)

        it("has before of size 0") {
          result.before shouldHaveSize 0
        }
        it("has after of size 2") {
          result.after shouldHaveSize 2
        }
        it("recombines to original") {
          (result.before + result.after) shouldBe list
        }
      }

      context("valid split at 1 on a 3‑element list") {
        val list = listOf(1, 2, 3)
        val result = list.splitAt(1)

        it("has before of size 1") {
          result.before shouldHaveSize 1
        }
        it("has after of size 2") {
          result.after shouldHaveSize 2
        }
        it("recombines to original") {
          (result.before + result.after) shouldBe list
        }
      }

      context("index out of bounds") {
        val list = listOf(1, 2, 3)

        it("throws for negative index") {
          shouldThrow<IllegalArgumentException> {
            list.splitAt(-1)
          }
        }

        it("throws for index > size") {
          shouldThrow<IllegalArgumentException> {
            list.splitAt(4)
          }
        }
      }
    }

    describe("List<T>.addIfNotNull") {
      context("adding non-null element to non-empty list") {
        val list = listOf(1, 2, 3)
        val result = list.addIfNotNull(4)

        it("increases size by 1") {
          result shouldHaveSize 4
        }
        it("contains original elements plus new element") {
          result shouldBe listOf(1, 2, 3, 4)
        }
        it("does not modify original list") {
          list shouldBe listOf(1, 2, 3)
        }
      }

      context("adding null element to non-empty list") {
        val list = listOf("a", "b", "c")
        val result = list.addIfNotNull(null)

        it("maintains same size") {
          result shouldHaveSize 3
        }
        it("returns original list") {
          result shouldBe list
        }
      }

      context("adding non-null element to empty list") {
        val list = emptyList<String>()
        val result = list.addIfNotNull("first")

        it("creates single-element list") {
          result shouldHaveSize 1
        }
        it("contains only the added element") {
          result shouldBe listOf("first")
        }
      }

      context("adding null element to empty list") {
        val list = emptyList<Int>()
        val result = list.addIfNotNull(null)

        it("remains empty") {
          result shouldHaveSize 0
        }
        it("returns empty list") {
          result shouldBe emptyList()
        }
      }
    }
  })
