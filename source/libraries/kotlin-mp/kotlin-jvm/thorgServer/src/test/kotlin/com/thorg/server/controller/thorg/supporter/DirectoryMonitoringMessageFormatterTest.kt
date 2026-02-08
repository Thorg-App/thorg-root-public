package com.thorg.server.controller.thorg.supporter

import com.asgard.core.platform.AppRuntime
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.thorg.core.health.DirectoryMonitoringHealthResult
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import kotlinx.coroutines.runBlocking

/**
 * Unit tests for DirectoryMonitoringMessageFormatter.
 *
 * Tests message formatting logic in isolation without
 * requiring full server setup or real OS detection.
 */
class DirectoryMonitoringMessageFormatterTest :
  AsgardDescribeSpec({

    describe("formatResponse") {
      describe("success messages") {
        it("creates success message with check mark") {
          // GIVEN: Successful health check result
          val result =
            DirectoryMonitoringHealthResult(
              success = true,
              durationMs = 150,
              errorMessage = null,
              eventType = "FileCreated",
            )
          val formatter =
            DirectoryMonitoringMessageFormatter(
              appRuntime = AppRuntime.JVM_NON_MOBILE,
              outFactory = outFactory,
            )

          // WHEN: Formatting response
          val response = runBlocking { formatter.formatResponse(result) }

          // THEN: Response should indicate success
          response.passed shouldBe true
          response.message shouldContain "✅"
          response.message shouldContain "working correctly"
          response.message shouldContain "150ms"
        }

        it("includes duration in success message") {
          // GIVEN: Result with specific duration
          val result =
            DirectoryMonitoringHealthResult(
              success = true,
              durationMs = 250,
              errorMessage = null,
              eventType = "FileCreated",
            )
          val formatter =
            DirectoryMonitoringMessageFormatter(
              appRuntime = AppRuntime.JVM_NON_MOBILE,
              outFactory = outFactory,
            )

          // WHEN: Formatting response
          val response = runBlocking { formatter.formatResponse(result) }

          // THEN: Message should include duration
          response.message shouldContain "250ms"
        }
      }

      describe("failure messages") {
        it("creates failure message with cross mark") {
          // GIVEN: Failed health check result
          val result =
            DirectoryMonitoringHealthResult(
              success = false,
              durationMs = 1500,
              errorMessage = "Timeout waiting for file event after 1500ms",
              eventType = null,
            )
          val formatter =
            DirectoryMonitoringMessageFormatter(
              appRuntime = AppRuntime.JVM_NON_MOBILE,
              outFactory = outFactory,
            )

          // WHEN: Formatting response
          val response = runBlocking { formatter.formatResponse(result) }

          // THEN: Response should indicate failure
          response.passed shouldBe false
          response.message shouldContain "❌"
          response.message shouldContain "not working correctly"
          response.message shouldContain "Timeout"
        }

        it("includes doc links in failure message") {
          // GIVEN: Failed health check
          val result =
            DirectoryMonitoringHealthResult(
              success = false,
              durationMs = 1500,
              errorMessage = "Timeout waiting for file event",
              eventType = null,
            )
          val formatter =
            DirectoryMonitoringMessageFormatter(
              appRuntime = AppRuntime.JVM_NON_MOBILE,
              outFactory = outFactory,
            )

          // WHEN: Formatting response
          val response = runBlocking { formatter.formatResponse(result) }

          // THEN: Message should include markdown links (either inotify or file issue link depending on OS)
          response.message shouldContain "[" // Link syntax
          response.message shouldContain "notes.thorg.app/notes/" // Doc link domain
        }

        it("handles null error message gracefully") {
          // GIVEN: Failed result with null error message
          val result =
            DirectoryMonitoringHealthResult(
              success = false,
              durationMs = 1500,
              errorMessage = null,
              eventType = null,
            )
          val formatter =
            DirectoryMonitoringMessageFormatter(
              appRuntime = AppRuntime.JVM_NON_MOBILE,
              outFactory = outFactory,
            )

          // WHEN: Formatting response
          val response = runBlocking { formatter.formatResponse(result) }

          // THEN: Should have fallback message
          response.passed shouldBe false
          response.message shouldContain "❌"
          // Should not crash, should have some meaningful content
          response.message.isNotEmpty() shouldBe true
        }
      }

      describe("OS-specific formatting") {
        it("formats response for JVM_NON_MOBILE runtime") {
          // GIVEN: Result on JVM_NON_MOBILE (typically Linux in tests)
          val result =
            DirectoryMonitoringHealthResult(
              success = true,
              durationMs = 120,
              errorMessage = null,
              eventType = "FileCreated",
            )
          val formatter =
            DirectoryMonitoringMessageFormatter(
              appRuntime = AppRuntime.JVM_NON_MOBILE,
              outFactory = outFactory,
            )

          // WHEN: Formatting response
          val response = runBlocking { formatter.formatResponse(result) }

          // THEN: Message format should be appropriate for current OS
          response.passed shouldBe true
          // Actual inotify content depends on real OS
          // Just verify no crash and has basic structure
          response.message shouldContain "✅"
        }
      }

      describe("response structure") {
        it("has required fields") {
          // GIVEN: Any result
          val result =
            DirectoryMonitoringHealthResult(
              success = true,
              durationMs = 100,
              errorMessage = null,
              eventType = "FileCreated",
            )
          val formatter =
            DirectoryMonitoringMessageFormatter(
              appRuntime = AppRuntime.JVM_NON_MOBILE,
              outFactory = outFactory,
            )

          // WHEN: Formatting response
          val response = runBlocking { formatter.formatResponse(result) }

          // THEN: Response should have both required fields
          response.passed // Should be accessible
          response.message.isNotEmpty() shouldBe true
        }

        it("produces user-friendly message") {
          // GIVEN: Any result
          val result =
            DirectoryMonitoringHealthResult(
              success = true,
              durationMs = 100,
              errorMessage = null,
              eventType = "FileCreated",
            )
          val formatter =
            DirectoryMonitoringMessageFormatter(
              appRuntime = AppRuntime.JVM_NON_MOBILE,
              outFactory = outFactory,
            )

          // WHEN: Formatting response
          val response = runBlocking { formatter.formatResponse(result) }

          // THEN: Message should be user-friendly (not technical error)
          // Should start with status indicator
          val hasStatusIndicator =
            response.message.startsWith("✅") ||
              response.message.startsWith("❌")

          hasStatusIndicator shouldBe true

          // Should mention directory monitoring (capital D)
          response.message shouldContain "Directory monitoring"
          response.message shouldContain "file"
        }
      }
    }
  })
