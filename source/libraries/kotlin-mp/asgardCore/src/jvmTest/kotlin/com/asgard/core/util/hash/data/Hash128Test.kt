package com.asgard.core.util.hash.data

import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

class Hash128Test :
  DescribeSpec({

    describe("Hash128") {

      describe("toString") {
        it("should return 32-character hex string for zero values") {
          val hash = Hash128(0u, 0u)
          hash.toString() shouldBe "00000000000000000000000000000000"
        }

        it("should return 32-character hex string for max values") {
          val hash = Hash128(ULong.MAX_VALUE, ULong.MAX_VALUE)
          hash.toString() shouldBe "ffffffffffffffffffffffffffffffff"
        }

        it("should pad hex values with leading zeros") {
          val hash = Hash128(1u, 2u)
          hash.toString() shouldBe "00000000000000010000000000000002"
        }

        it("should handle mixed values correctly") {
          val hash = Hash128(0x123456789ABCDEFuL, 0xFEDCBA9876543210uL)
          hash.toString() shouldBe "0123456789abcdeffedcba9876543210"
        }
      }

      describe("constructor") {
        it("should create Hash128 with given parts") {
          val hash = Hash128(42u, 84u)
          hash.part1 shouldBe 42u
          hash.part2 shouldBe 84u
        }
      }

      describe("data class behavior") {
        it("should support equality") {
          val hash1 = Hash128(123u, 456u)
          val hash2 = Hash128(123u, 456u)
          val hash3 = Hash128(123u, 457u)

          hash1 shouldBe hash2
          hash1 shouldBe hash1
          (hash1 == hash3) shouldBe false
        }

        it("should support copy") {
          val original = Hash128(100u, 200u)
          val copy = original.copy()
          val modifiedCopy = original.copy(part2 = 300u)

          copy shouldBe original
          modifiedCopy.part1 shouldBe 100u
          modifiedCopy.part2 shouldBe 300u
        }
      }
    }
  })
