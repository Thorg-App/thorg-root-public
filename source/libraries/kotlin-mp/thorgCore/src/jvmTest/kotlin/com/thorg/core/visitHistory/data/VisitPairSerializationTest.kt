package com.thorg.core.visitHistory.data

import com.asgard.core.exception.surface.DeserializationException
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain

class VisitPairSerializationTest :
  AsgardDescribeSpec({

    describe("VisitPair.compactSerialized()") {

      it("GIVEN typical values THEN serializes to focusTimestamp:duration format") {
        val pair = VisitPair(focusTimestampMillis = 1704067200000L, durationOfVisitMillis = 60000L)

        val serialized = pair.compactSerialized()

        serialized shouldBe "1704067200000:60000"
      }

      it("GIVEN zero duration THEN serializes correctly") {
        val pair = VisitPair(focusTimestampMillis = 1000L, durationOfVisitMillis = 0L)

        val serialized = pair.compactSerialized()

        serialized shouldBe "1000:0"
      }

      it("GIVEN large values THEN serializes without overflow") {
        val pair = VisitPair(
          focusTimestampMillis = Long.MAX_VALUE - 1000L,
          durationOfVisitMillis = 1000L,
        )

        val serialized = pair.compactSerialized()

        serialized shouldBe "${Long.MAX_VALUE - 1000}:1000"
      }
    }

    describe("VisitPair.uncompactDeserialize()") {

      describe("GIVEN valid input") {

        it("THEN deserializes to correct VisitPair") {
          val compacted = "1704067200000:60000"

          val pair = VisitPair.uncompactDeserialize(compacted)

          pair.focusTimestampMillis shouldBe 1704067200000L
          pair.durationOfVisitMillis shouldBe 60000L
          pair.unfocusTimestampMillis shouldBe 1704067260000L
        }

        it("THEN handles zero duration") {
          val compacted = "1000:0"

          val pair = VisitPair.uncompactDeserialize(compacted)

          pair.focusTimestampMillis shouldBe 1000L
          pair.durationOfVisitMillis shouldBe 0L
        }

        it("THEN handles large values") {
          val compacted = "${Long.MAX_VALUE - 1000}:1000"

          val pair = VisitPair.uncompactDeserialize(compacted)

          pair.focusTimestampMillis shouldBe Long.MAX_VALUE - 1000L
          pair.durationOfVisitMillis shouldBe 1000L
        }
      }

      describe("GIVEN invalid input") {

        it("THEN throws on empty string") {
          val exception = shouldThrow<DeserializationException> {
            VisitPair.uncompactDeserialize("")
          }

          exception.message shouldContain "Cannot deserialize empty or blank string"
        }

        it("THEN throws on blank string") {
          val exception = shouldThrow<DeserializationException> {
            VisitPair.uncompactDeserialize("   ")
          }

          exception.message shouldContain "Cannot deserialize empty or blank string"
        }

        it("THEN throws on missing colon") {
          val exception = shouldThrow<DeserializationException> {
            VisitPair.uncompactDeserialize("1234567890")
          }

          exception.message shouldContain "expected exactly one colon separator"
        }

        it("THEN throws on multiple colons") {
          val exception = shouldThrow<DeserializationException> {
            VisitPair.uncompactDeserialize("1000:2000:3000")
          }

          exception.message shouldContain "expected exactly one colon separator"
        }

        it("THEN throws on empty focus timestamp") {
          val exception = shouldThrow<DeserializationException> {
            VisitPair.uncompactDeserialize(":1000")
          }

          exception.message shouldContain "Focus timestamp cannot be empty"
        }

        it("THEN throws on empty duration") {
          val exception = shouldThrow<DeserializationException> {
            VisitPair.uncompactDeserialize("1000:")
          }

          exception.message shouldContain "Duration cannot be empty"
        }

        it("THEN throws on non-numeric focus timestamp") {
          val exception = shouldThrow<DeserializationException> {
            VisitPair.uncompactDeserialize("abc:1000")
          }

          exception.message shouldContain "Invalid focus timestamp format"
        }

        it("THEN throws on non-numeric duration") {
          val exception = shouldThrow<DeserializationException> {
            VisitPair.uncompactDeserialize("1000:xyz")
          }

          exception.message shouldContain "Invalid duration format"
        }

        it("THEN throws on negative focus timestamp") {
          val exception = shouldThrow<DeserializationException> {
            VisitPair.uncompactDeserialize("-1000:500")
          }

          exception.message shouldContain "Focus timestamp cannot be negative"
        }

        it("THEN throws on negative duration") {
          val exception = shouldThrow<DeserializationException> {
            VisitPair.uncompactDeserialize("1000:-500")
          }

          exception.message shouldContain "Duration cannot be negative"
        }
      }
    }

    describe("round-trip serialization") {

      it("GIVEN VisitPair WHEN serialized and deserialized THEN equals original") {
        val original = VisitPair(focusTimestampMillis = 1704067200000L, durationOfVisitMillis = 60000L)

        val roundTripped = VisitPair.uncompactDeserialize(original.compactSerialized())

        roundTripped shouldBe original
      }

      it("GIVEN zero duration WHEN serialized and deserialized THEN equals original") {
        val original = VisitPair(focusTimestampMillis = 1000L, durationOfVisitMillis = 0L)

        val roundTripped = VisitPair.uncompactDeserialize(original.compactSerialized())

        roundTripped shouldBe original
      }

      it("GIVEN edge case values WHEN serialized and deserialized THEN equals original") {
        val original = VisitPair(focusTimestampMillis = 0L, durationOfVisitMillis = 0L)

        val roundTripped = VisitPair.uncompactDeserialize(original.compactSerialized())

        roundTripped shouldBe original
      }
    }
  })
