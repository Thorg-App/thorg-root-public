package com.asgard.core.extensions

import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import io.kotest.matchers.shouldBe

class MapExtensionsTest :
  AsgardDescribeSpec({

    describe("doesNotContainKey") {
      it("should return true when key is not present in map") {
        val map = mapOf("a" to 1, "b" to 2)
        map.doesNotContainKey("c") shouldBe true
      }

      it("should return false when key is present in map") {
        val map = mapOf("a" to 1, "b" to 2)
        map.doesNotContainKey("a") shouldBe false
      }

      it("should return true for empty map") {
        val map = emptyMap<String, Int>()
        map.doesNotContainKey("any") shouldBe true
      }

      it("should work with null keys when map allows nulls") {
        val map = mapOf<String?, Int>(null to 1, "a" to 2)
        map.doesNotContainKey(null) shouldBe false
        map.doesNotContainKey("b") shouldBe true
      }

      it("should work with different key types") {
        val intMap = mapOf(1 to "one", 2 to "two")
        intMap.doesNotContainKey(3) shouldBe true
        intMap.doesNotContainKey(1) shouldBe false
      }
    }
  })
