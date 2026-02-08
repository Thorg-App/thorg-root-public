package com.asgard.core.context

import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

/**
 * Tests for RequestId coroutine context element.
 */
class RequestIdTest :
  AsgardDescribeSpec({

    describe("getCurrentRequestId") {
      it("returns null when not set") {
        // WHEN no RequestId in context
        val result = getCurrentRequestId()

        // THEN returns null
        result shouldBe null
      }

      it("returns RequestId object when set in context") {
        // GIVEN a request id
        val testId = "test-id-123"
        val requestId = RequestId(testId)

        // WHEN id is set in context
        withContext(requestId) {
          val result = getCurrentRequestId()

          // THEN returns the RequestId object
          result shouldBe requestId
        }
      }

      it("returns null outside context block") {
        // GIVEN a request id set in context block
        val testId = "test-id-456"
        val requestId = RequestId(testId)

        withContext(requestId) {
          // WHEN inside context
          getCurrentRequestId() shouldBe requestId
        }

        // THEN outside context block, returns null
        getCurrentRequestId() shouldBe null
      }
    }

    describe("getCurrentRequestIdAsString") {
      it("returns null when not set") {
        // WHEN no RequestId in context
        val result = getCurrentRequestId()?.id

        // THEN returns null
        result shouldBe null
      }

      it("returns id string when set in context") {
        // GIVEN a request id
        val testId = "test-id-123"

        // WHEN id is set in context
        withContext(RequestId(testId)) {
          val result = getCurrentRequestId()?.id

          // THEN returns the id string
          result shouldBe testId
        }
      }
    }

    describe("RequestId serialization") {
      it("serializes to simple string format") {
        // GIVEN a request id
        val testId = "test-id-123"
        val requestId = RequestId(testId)

        // WHEN serialized to JSON
        val json = Json.encodeToString(requestId)

        // THEN serializes as a simple string, not an object
        json shouldBe "\"test-id-123\""
      }

      it("deserializes from simple string format") {
        // GIVEN a JSON string
        val jsonString = "\"test-id-456\""

        // WHEN deserialized
        val requestId = Json.decodeFromString<RequestId>(jsonString)

        // THEN creates RequestId with correct id
        requestId.id shouldBe "test-id-456"
      }

      it("round-trip serialization preserves value") {
        // GIVEN a request id
        val original = RequestId("test-id-789")

        // WHEN serialized and deserialized
        val json = Json.encodeToString(original)
        val deserialized = Json.decodeFromString<RequestId>(json)

        // THEN value is preserved
        deserialized shouldBe original
        deserialized.id shouldBe "test-id-789"
      }
    }
  })
