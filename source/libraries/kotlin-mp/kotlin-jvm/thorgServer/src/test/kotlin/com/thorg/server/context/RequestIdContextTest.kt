package com.thorg.server.context

import com.asgard.core.context.getCurrentRequestId
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import io.kotest.matchers.shouldBe
import io.micronaut.http.HttpRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Tests for withRequestId() helper function.
 */
class RequestIdContextTest :
  AsgardDescribeSpec({
    describe("withRequestId") {
      it("sets request ID in coroutine context") {
        val request = createHttpRequest("test-123")

        withRequestId(request) {
          getCurrentRequestId()?.id shouldBe "test-123"
        }
      }

      it("clears request ID outside withRequestId block") {
        val request = createHttpRequest("test-456")

        withRequestId(request) {
          getCurrentRequestId()?.id shouldBe "test-456"
        }

        // Outside block → no request ID
        getCurrentRequestId()?.id shouldBe null
      }

      it("preserves request ID across dispatcher switches") {
        val request = createHttpRequest("test-789")

        withRequestId(request) {
          getCurrentRequestId()?.id shouldBe "test-789"

          // Switch to IO dispatcher
          withContext(Dispatchers.IO) {
            getCurrentRequestId()?.id shouldBe "test-789"
          }

          // Switch to Default dispatcher
          withContext(Dispatchers.Default) {
            getCurrentRequestId()?.id shouldBe "test-789"
          }

          // Back to original dispatcher
          getCurrentRequestId()?.id shouldBe "test-789"
        }
      }

      it("defaults to unknown when request ID attribute is missing") {
        // Test explicit: Missing attribute → "unknown" fallback (per reviewer feedback)
        val request = HttpRequest.GET<Any>("/test")
        // Don't set REQUEST_ID_ATTRIBUTE, so it defaults to "unknown"

        withRequestId(request) {
          getCurrentRequestId()?.id shouldBe "unknown"
        }
      }

      it("returns the block result") {
        val request = createHttpRequest("test-result")

        val result =
          withRequestId(request) {
            "computed-value"
          }

        result shouldBe "computed-value"
      }
    }
  })

private fun createHttpRequest(requestId: String): HttpRequest<*> {
  val request = HttpRequest.GET<Any>("/test")
  request.setAttribute(REQUEST_ID_ATTRIBUTE, requestId)
  return request
}
