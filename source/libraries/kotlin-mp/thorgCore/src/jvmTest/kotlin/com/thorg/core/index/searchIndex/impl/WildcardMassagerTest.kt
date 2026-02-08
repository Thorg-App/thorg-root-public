package com.thorg.core.index.searchIndex.impl

import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import io.kotest.matchers.shouldBe

class WildcardMassagerTest :
  AsgardDescribeSpec({
    describe("massageForSecondarySearchQuery") {
      it("should massage values for secondary search query") {
        val values = listOf("value1", "value2")
        val expected = listOf("*value1*", "*value2*")
        val result = WildcardMassager.massageForSecondarySearchQuery(values)
        result shouldBe expected
      }
    }

    describe("massageLookupString") {
      it("should massage lookup string") {
        val str = "lookup"
        val expected = "*lookup*"
        val result = WildcardMassager.massageLookupString(str)
        result shouldBe expected
      }

      it("should massage lookup string with start ^") {
        val str = "^lookup"
        val expected = "lookup*"
        val result = WildcardMassager.massageLookupString(str)
        result shouldBe expected
      }

      it("should massage lookup string with end $") {
        val str = "lookup$"
        val expected = "*lookup"
        val result = WildcardMassager.massageLookupString(str)
        result shouldBe expected
      }

      it("should massage lookup string with start ^ and end $") {
        val str = "^lookup$"
        val expected = "lookup"
        val result = WildcardMassager.massageLookupString(str)
        result shouldBe expected
      }
    }
  })
