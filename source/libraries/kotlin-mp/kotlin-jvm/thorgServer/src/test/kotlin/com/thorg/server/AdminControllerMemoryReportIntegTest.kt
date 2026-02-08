package com.thorg.server

import com.thorg.serverInterface.ThorgServerConstants
import com.thorg.serverInterface.data.response.admin.MemoryReportResponse
import io.kotest.matchers.doubles.shouldBeGreaterThan
import io.kotest.matchers.doubles.shouldBeGreaterThanOrEqual
import io.kotest.matchers.shouldBe
import io.micronaut.http.HttpRequest
import io.micronaut.http.client.HttpClient
import io.micronaut.http.client.annotation.Client
import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import jakarta.inject.Inject
import org.junit.jupiter.api.Test

/**
 * Integration tests for AdminController memory report endpoint.
 *
 * Tests verify:
 * - Endpoint is accessible via HTTP GET
 * - Response contains valid memory information
 * - Memory values follow expected relationships
 * - URL constants are correctly configured
 */
@MicronautTest
class AdminControllerMemoryReportIntegTest {
  @Inject
  @field:Client("/")
  lateinit var httpClient: HttpClient

  // --- HELPER METHODS ---

  private fun getMemoryReportViaHttp(): MemoryReportResponse {
    val fullPath = "${ThorgServerConstants.UrlPath.Admin.PATH}${ThorgServerConstants.UrlPath.Admin.Suffix.MEMORY_REPORT}"
    return httpClient.toBlocking().retrieve(
      HttpRequest.GET<Any>(fullPath),
      MemoryReportResponse::class.java,
    )
  }

  // --- BASIC FUNCTIONALITY TESTS ---

  @Test
  fun simpleTest() {
    // Simple test to verify class is discoverable
    assert(true)
  }

  @Test
  fun memoryReportEndpointReturnsValidResponse() {
    // WHEN: Calling memory report endpoint
    val response = getMemoryReportViaHttp()

    // THEN: Should return valid memory data
    response.totalMemoryMb shouldBeGreaterThan 0.0
    response.freeMemoryMb shouldBeGreaterThanOrEqual 0.0
    response.usedMemoryMb shouldBeGreaterThan 0.0
    response.maxMemoryMb shouldBeGreaterThan 0.0
    response.availableMemoryMb shouldBeGreaterThanOrEqual 0.0
  }

  @Test
  fun memoryValuesFollowExpectedRelationships() {
    // WHEN: Calling memory report endpoint
    val response = getMemoryReportViaHttp()

    // THEN: Memory values should follow logical relationships
    // usedMemoryMb = totalMemoryMb - freeMemoryMb
    response.usedMemoryMb shouldBe (response.totalMemoryMb - response.freeMemoryMb)

    // availableMemoryMb = maxMemoryMb - usedMemoryMb
    response.availableMemoryMb shouldBe (response.maxMemoryMb - response.usedMemoryMb)

    // totalMemoryMb should not exceed maxMemoryMb
    assert(response.totalMemoryMb <= response.maxMemoryMb) {
      "totalMemoryMb [${response.totalMemoryMb}] should not exceed maxMemoryMb [${response.maxMemoryMb}]"
    }
  }

  @Test
  fun totalMemoryDoesNotExceedMaxMemory() {
    // WHEN: Calling memory report endpoint
    val response = getMemoryReportViaHttp()

    // THEN: Total memory should not exceed max memory
    assert(response.totalMemoryMb <= response.maxMemoryMb) {
      "totalMemoryMb [${response.totalMemoryMb}] should not exceed maxMemoryMb [${response.maxMemoryMb}]"
    }
  }

  @Test
  fun usedMemoryDoesNotExceedTotalMemory() {
    // WHEN: Calling memory report endpoint
    val response = getMemoryReportViaHttp()

    // THEN: Used memory should not exceed total memory
    assert(response.usedMemoryMb <= response.totalMemoryMb) {
      "usedMemoryMb [${response.usedMemoryMb}] should not exceed totalMemoryMb [${response.totalMemoryMb}]"
    }
  }

  // --- URL CONSTANT VALIDATION ---

  @Test
  fun urlConstantsAreCorrect() {
    // Verify URL constants resolve correctly
    ThorgServerConstants.UrlPath.Admin.PATH shouldBe "/admin"
    ThorgServerConstants.UrlPath.Admin.Suffix.MEMORY_REPORT shouldBe "/memoryReport"

    // Verify full path
    val fullPath = "${ThorgServerConstants.UrlPath.Admin.PATH}${ThorgServerConstants.UrlPath.Admin.Suffix.MEMORY_REPORT}"
    fullPath shouldBe "/admin/memoryReport"
  }

  // --- RESPONSE CONSISTENCY TESTS ---

  @Test
  fun multipleCallsReturnConsistentStructure() {
    // WHEN: Calling memory report endpoint multiple times
    val response1 = getMemoryReportViaHttp()
    val response2 = getMemoryReportViaHttp()

    // THEN: Both responses should have valid data
    // Note: Memory values themselves may differ between calls due to GC, allocations, etc.
    response1.maxMemoryMb shouldBe response2.maxMemoryMb // Max memory should be constant

    // Both should have positive values for used memory
    response1.usedMemoryMb shouldBeGreaterThan 0.0
    response2.usedMemoryMb shouldBeGreaterThan 0.0
  }
}
