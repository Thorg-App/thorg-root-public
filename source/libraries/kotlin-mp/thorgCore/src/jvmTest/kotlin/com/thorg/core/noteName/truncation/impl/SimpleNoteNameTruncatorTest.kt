package com.thorg.core.noteName.truncation.impl

import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.thorg.core.noteName.truncation.NoteNameTruncator
import com.thorg.core.noteName.truncation.TruncationConfig
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe

class SimpleNoteNameTruncatorTest :
  AsgardDescribeSpec({
    describe("SimpleNoteNameTruncator") {
      describe("truncate") {
        it("should return original string when it fits within maxSize") {
          val truncator = SimpleNoteNameTruncator(TruncationConfig())
          val input = "short string"

          truncator.truncate(input, 20) shouldBe input
        }

        it("should truncate with default config (25% beginning, 75% end)") {
          val truncator = SimpleNoteNameTruncator(TruncationConfig())
          val input = "abcdefghijklmnopqrstuvwxyz"

          // maxSize=16, budget=13 (16-3), beginning=3 (13*0.25), end=10
          truncator.truncate(input, 16) shouldBe "abc...qrstuvwxyz"
        }

        it("should truncate with custom config (50% beginning, 50% end)") {
          val truncator = SimpleNoteNameTruncator(TruncationConfig(50, 50))
          val input = "abcdefghijklmnopqrstuvwxyz"

          // maxSize=17, budget=14 (17-3), beginning=7, end=7
          truncator.truncate(input, 17) shouldBe "abcdefg...tuvwxyz"
        }

        it("should truncate with custom config (75% beginning, 25% end)") {
          val truncator = SimpleNoteNameTruncator(TruncationConfig(75, 25))
          val input = "abcdefghijklmnopqrstuvwxyz"

          // maxSize=17, budget=14 (17-3), beginning=10 (14*0.75), end=4
          truncator.truncate(input, 17) shouldBe "abcdefghij...wxyz"
        }

        it("should handle exact boundary case") {
          val truncator = SimpleNoteNameTruncator(TruncationConfig())
          val input = "abcdefghijklmnop" // 16 chars

          // Input equals maxSize, should return as-is
          truncator.truncate(input, 16) shouldBe input
        }

        it("should handle unicode characters correctly") {
          val truncator = SimpleNoteNameTruncator(TruncationConfig(50, 50))
          val input = "Hello🌍World🌎Peace"

          // maxSize=17, budget=14 (17-3), beginning=7, end=7
          truncator.truncate(input, 17) shouldBe "Hello🌍...🌎Peace"
        }

        it("should throw when maxSize is below minimum") {
          val truncator = SimpleNoteNameTruncator(TruncationConfig())

          shouldThrow<IllegalArgumentException> {
            truncator.truncate("test", NoteNameTruncator.MIN_ALLOWS_MAX_SIZE - 1)
          }.message shouldBe "maxSize must be at least ${NoteNameTruncator.MIN_ALLOWS_MAX_SIZE} to allow for truncation."
        }

        it("should throw when input is empty") {
          val truncator = SimpleNoteNameTruncator(TruncationConfig())

          shouldThrow<IllegalArgumentException> {
            truncator.truncate("", 20)
          }.message shouldBe "input must not be empty."
        }

        it("should handle case where beginning percentage results in 0 chars") {
          val truncator = SimpleNoteNameTruncator(TruncationConfig(10, 90))
          val input = "abcdefghijklmnopqrstuvwxyz"

          // maxSize=16, budget=13 (16-3), beginning=1 (13*0.1), end=12
          truncator.truncate(input, 16) shouldBe "a...opqrstuvwxyz"
        }

        it("should handle case where end percentage results in 0 chars") {
          val truncator = SimpleNoteNameTruncator(TruncationConfig(90, 10))
          val input = "abcdefghijklmnopqrstuvwxyz"

          // maxSize=16, budget=13 (16-3), beginning=11 (13*0.9), end=2
          truncator.truncate(input, 16) shouldBe "abcdefghijk...yz"
        }

        it("should handle percentage edge case (100% beginning, 0% end)") {
          val truncator = SimpleNoteNameTruncator(TruncationConfig(100, 0))
          val input = "abcdefghijklmnopqrstuvwxyz"

          // maxSize=16, budget=13 (16-3), beginning=13, end=0
          truncator.truncate(input, 16) shouldBe "abcdefghijklm..."
        }

        it("should handle percentage edge case (0% beginning, 100% end)") {
          val truncator = SimpleNoteNameTruncator(TruncationConfig(0, 100))
          val input = "abcdefghijklmnopqrstuvwxyz"

          // maxSize=16, budget=13 (16-3), beginning=0, end=13
          truncator.truncate(input, 16) shouldBe "...nopqrstuvwxyz"
        }
      }
    }
  })
