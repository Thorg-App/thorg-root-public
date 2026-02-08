package com.asgard.core.extensions

import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import io.kotest.matchers.shouldBe

class StringExtensionsKtTest :
  AsgardDescribeSpec({

    describe("splitLines") {

      it("should split a string into lines") {
        val input = "line1\nline2\nline3"
        val expected = listOf("line1", "line2", "line3")

        input.splitLines() shouldBe expected
      }

      it("should return a single element list when no newline is present") {
        val input = "singleline"
        val expected = listOf("singleline")

        input.splitLines() shouldBe expected
      }

      it("should handle an empty string") {
        val input = ""
        val expected = listOf("")

        input.splitLines() shouldBe expected
      }

      it("should split a string with Windows line endings (CRLF)") {
        val input = "line1\r\nline2\r\nline3"
        val expected = listOf("line1", "line2", "line3")

        input.splitLines() shouldBe expected
      }

      it("should split a string with mixed line endings (LF and CRLF)") {
        val input = "line1\nline2\r\nline3\nline4\r\n"
        val expected = listOf("line1", "line2", "line3", "line4", "")

        input.splitLines() shouldBe expected
      }

      it("should handle string ending with Windows line ending") {
        val input = "line1\r\n"
        val expected = listOf("line1", "")

        input.splitLines() shouldBe expected
      }
    }

    describe("isAlphanumericAllowUnderscoreDash") {

      it("should return true for alphanumeric strings with underscores and dashes") {
        val input = "abc123_def-ghi"

        input.isAlphanumericAllowUnderscoreDash() shouldBe true
      }

      it("should return false for strings with special characters") {
        val input = "abc@123"

        input.isAlphanumericAllowUnderscoreDash() shouldBe false
      }

      it("should return false for strings with spaces") {
        val input = "abc 123"

        input.isAlphanumericAllowUnderscoreDash() shouldBe false
      }

      it("should handle an empty string") {
        val input = ""

        input.isAlphanumericAllowUnderscoreDash() shouldBe false
      }
    }

    describe("isLowerCase") {

      it("should return true for strings in all lowercase") {
        val input = "lowercase"

        input.isLowerCase() shouldBe true
      }

      it("should return false for strings with uppercase letters") {
        val input = "LowerCase"

        input.isLowerCase() shouldBe false
      }

      it("should return false for an empty string") {
        val input = ""

        input.isLowerCase() shouldBe false
      }

      it("should return true for a string with only lowercase special characters") {
        val input = "_dash-and-underscore-"

        input.isLowerCase() shouldBe true
      }
    }

    describe("containsNewLine") {
      it("When contains new line") {
        /** Use """ input which I presume will be better cross
         *  platform test than just using '\n' */
        val input =
          """
          line1
          line2
          """

        input.containsNewLine() shouldBe true
      }

      it("When does not contain new line") {
        val input = "line1 line2"

        input.containsNewLine() shouldBe false
      }
    }
  })
