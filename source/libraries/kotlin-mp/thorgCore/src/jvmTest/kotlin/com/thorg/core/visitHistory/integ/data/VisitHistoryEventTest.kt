package com.thorg.core.visitHistory.integ.data

import com.asgard.core.exception.surface.DeserializationException
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.thorg.core.visitHistory.data.VisitAction
import com.thorg.core.visitHistory.data.VisitHistoryEvent
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain

class VisitHistoryEventTest :
  AsgardDescribeSpec({

    describe("Happy path serialization and deserialization") {
      it("should serialize and deserialize FOCUS event correctly") {
        val event = VisitHistoryEvent(VisitAction.FOCUS, 1753911954503L)
        val serialized = event.compactSerialized()
        serialized shouldBe "F:1753911954503"

        val deserialized = VisitHistoryEvent.uncompactDeserialize(serialized)
        deserialized shouldBe event
      }

      it("should serialize and deserialize UNFOCUS event correctly") {
        val event = VisitHistoryEvent(VisitAction.UNFOCUS, 1753911959100L)
        val serialized = event.compactSerialized()
        serialized shouldBe "U:1753911959100"

        val deserialized = VisitHistoryEvent.uncompactDeserialize(serialized)
        deserialized shouldBe event
      }

      it("should handle zero timestamp") {
        val event = VisitHistoryEvent(VisitAction.FOCUS, 0L)
        val serialized = event.compactSerialized()
        serialized shouldBe "F:0"

        val deserialized = VisitHistoryEvent.uncompactDeserialize(serialized)
        deserialized shouldBe event
      }

      it("should handle maximum timestamp") {
        val event = VisitHistoryEvent(VisitAction.FOCUS, Long.MAX_VALUE)
        val serialized = event.compactSerialized()
        serialized shouldBe "F:${Long.MAX_VALUE}"

        val deserialized = VisitHistoryEvent.uncompactDeserialize(serialized)
        deserialized shouldBe event
      }
    }

    describe("Edge case timestamps") {
      it("should serialize and deserialize timestamp with many zeros (1110000)") {
        val event = VisitHistoryEvent(VisitAction.FOCUS, 1110000L)
        val serialized = event.compactSerialized()
        serialized shouldBe "F:1110000"

        val deserialized = VisitHistoryEvent.uncompactDeserialize(serialized)
        deserialized shouldBe event
        deserialized.timestampMillis shouldBe 1110000L
      }

      it("should serialize and deserialize timestamp ending with zeros") {
        val event = VisitHistoryEvent(VisitAction.UNFOCUS, 1753911000000L)
        val serialized = event.compactSerialized()
        serialized shouldBe "U:1753911000000"

        val deserialized = VisitHistoryEvent.uncompactDeserialize(serialized)
        deserialized shouldBe event
        deserialized.timestampMillis shouldBe 1753911000000L
      }

      it("should handle single digit timestamp") {
        val event = VisitHistoryEvent(VisitAction.FOCUS, 5L)
        val serialized = event.compactSerialized()
        serialized shouldBe "F:5"

        val deserialized = VisitHistoryEvent.uncompactDeserialize(serialized)
        deserialized shouldBe event
      }
    }

    describe("Focus and Unfocus event specifics") {
      it("should correctly serialize Focus event") {
        val event = VisitHistoryEvent(VisitAction.FOCUS, 1234567890L)
        val serialized = event.compactSerialized()
        serialized shouldBe "F:1234567890"
      }

      it("should correctly serialize Unfocus event") {
        val event = VisitHistoryEvent(VisitAction.UNFOCUS, 9876543210L)
        val serialized = event.compactSerialized()
        serialized shouldBe "U:9876543210"
      }

      it("should correctly deserialize Focus event from string") {
        val deserialized = VisitHistoryEvent.uncompactDeserialize("F:1234567890")
        deserialized.action shouldBe VisitAction.FOCUS
        deserialized.timestampMillis shouldBe 1234567890L
      }

      it("should correctly deserialize Unfocus event from string") {
        val deserialized = VisitHistoryEvent.uncompactDeserialize("U:9876543210")
        deserialized.action shouldBe VisitAction.UNFOCUS
        deserialized.timestampMillis shouldBe 9876543210L
      }
    }

    describe("Invalid format deserialization should throw DeserializationException") {
      it("should throw when action type is invalid") {
        val exception =
          shouldThrow<DeserializationException> {
            VisitHistoryEvent.uncompactDeserialize("X:1753911954503")
          }
        exception.cause?.message shouldContain "Unknown VisitAction shortName: X"
      }

      it("should throw when action type is lowercase") {
        shouldThrow<DeserializationException> {
          VisitHistoryEvent.uncompactDeserialize("f:1753911954503")
        }
      }

      it("should throw when action type is missing") {
        shouldThrow<DeserializationException> {
          VisitHistoryEvent.uncompactDeserialize(":1753911954503")
        }
      }

      it("should throw when colon separator is missing") {
        shouldThrow<DeserializationException> {
          VisitHistoryEvent.uncompactDeserialize("F1753911954503")
        }
      }

      it("should throw when timestamp is invalid (not a number)") {
        shouldThrow<DeserializationException> {
          VisitHistoryEvent.uncompactDeserialize("F:abc123")
        }
      }

      it("should throw when timestamp is missing") {
        shouldThrow<DeserializationException> {
          VisitHistoryEvent.uncompactDeserialize("F:")
        }
      }

      it("should throw when timestamp has decimal point") {
        shouldThrow<DeserializationException> {
          VisitHistoryEvent.uncompactDeserialize("F:1753911954.503")
        }
      }

      it("should throw when timestamp is negative") {
        shouldThrow<DeserializationException> {
          VisitHistoryEvent.uncompactDeserialize("F:-1753911954503")
        }
      }

      it("should throw when there is extra content after timestamp") {
        shouldThrow<DeserializationException> {
          VisitHistoryEvent.uncompactDeserialize("F:1753911954503extra")
        }
      }

      it("should throw when there are multiple colons") {
        shouldThrow<DeserializationException> {
          VisitHistoryEvent.uncompactDeserialize("F:1753911954:503")
        }
      }

      it("should throw when input is empty string") {
        shouldThrow<DeserializationException> {
          VisitHistoryEvent.uncompactDeserialize("")
        }
      }

      it("should throw when input contains only whitespace") {
        shouldThrow<DeserializationException> {
          VisitHistoryEvent.uncompactDeserialize("   ")
        }
      }

      it("should throw when input has leading/trailing whitespace") {
        shouldThrow<DeserializationException> {
          VisitHistoryEvent.uncompactDeserialize(" F:1753911954503 ")
        }
      }

      it("should throw when action type has extra characters") {
        shouldThrow<DeserializationException> {
          VisitHistoryEvent.uncompactDeserialize("FF:1753911954503")
        }
      }

      it("should throw when timestamp exceeds Long.MAX_VALUE") {
        shouldThrow<DeserializationException> {
          VisitHistoryEvent.uncompactDeserialize("F:${Long.MAX_VALUE}0")
        }
      }

      it("should throw when input contains newlines") {
        shouldThrow<DeserializationException> {
          VisitHistoryEvent.uncompactDeserialize("F:1753911954503\n")
        }
      }

      it("should throw when input contains tabs") {
        shouldThrow<DeserializationException> {
          VisitHistoryEvent.uncompactDeserialize("F\t:1753911954503")
        }
      }

      it("should throw when only colon is provided") {
        shouldThrow<DeserializationException> {
          VisitHistoryEvent.uncompactDeserialize(":")
        }
      }

      it("should throw when timestamp contains letters mixed with numbers") {
        shouldThrow<DeserializationException> {
          VisitHistoryEvent.uncompactDeserialize("F:123abc456")
        }
      }
    }

    describe("Additional edge cases") {
      it("should handle very large valid timestamps") {
        val event = VisitHistoryEvent(VisitAction.FOCUS, 9223372036854775000L)
        val serialized = event.compactSerialized()
        val deserialized = VisitHistoryEvent.uncompactDeserialize(serialized)
        deserialized shouldBe event
      }

      it("should be case sensitive for action types") {
        shouldThrow<DeserializationException> {
          VisitHistoryEvent.uncompactDeserialize("u:1753911954503")
        }
      }

      it("should handle timestamp with leading zeros in deserialization") {
        val deserialized = VisitHistoryEvent.uncompactDeserialize("F:001753911954503")
        deserialized.timestampMillis shouldBe 1753911954503L
      }
    }
  })
