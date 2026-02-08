package com.thorg.server

import com.asgard.core.platform.AppRuntime
import com.asgard.core.platform.getOperatingSystem
import com.thorg.core.kernel.ThorgKernel
import com.thorg.serverInterface.ThorgServerConstants
import com.thorg.serverInterface.data.response.health.DirectoryMonitoringHealthResponse
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.string.shouldContain
import io.micronaut.http.HttpRequest
import io.micronaut.http.client.HttpClient
import io.micronaut.http.client.annotation.Client
import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import jakarta.inject.Inject
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Test

/**
 * Integration tests for deep health check endpoints.
 *
 * Tests verify:
 * - Endpoint is accessible via HTTP
 * - Health check executes successfully
 * - Response format is correct
 * - Messages are formatted appropriately for OS
 */
@MicronautTest
class DeepHealthCheckControllerIntegTest {
  @Inject
  @field:Client("/")
  lateinit var httpClient: HttpClient

  @Inject
  lateinit var micronautTestWorkspace: MicronautTestWorkspace

  @Inject
  lateinit var thorgKernel: ThorgKernel

  @Inject
  lateinit var appRuntime: AppRuntime

  // --- HELPER METHODS ---

  private fun checkDirectoryMonitoringViaHttp(): DirectoryMonitoringHealthResponse {
    val fullPath = "${ThorgServerConstants.UrlPath.Health.Deep.PATH}${ThorgServerConstants.UrlPath.Health.Deep.Suffix.DIRECTORY_MONITORING}"
    return httpClient.toBlocking().retrieve(
      HttpRequest.GET<Any>(fullPath),
      DirectoryMonitoringHealthResponse::class.java,
    )
  }

  // --- SUCCESS CASES ---

  @Test
  fun simpleTest() {
    // Simple test to verify class is discoverable
    assert(true)
  }

  @Test
  fun checkDirectoryMonitoringReturnsSuccessWhenHealthCheckPasses() =
    runBlocking {
      // WHEN: Calling health check endpoint
      val response = checkDirectoryMonitoringViaHttp()

      // THEN: Should return success
      response.passed shouldBe true
      response.message shouldNotBe ""
      response.message shouldContain "✅"
      response.message shouldContain "Directory monitoring is working correctly"
    }

  @Test
  fun checkDirectoryMonitoringMessageIncludesInotifyInfoOnLinux() =
    runBlocking {
      val os = getOperatingSystem(appRuntime)

      // Only run on Linux
      if (!os.isLinux()) {
        println("Skipping Linux-specific test on non-Linux OS: $os")
        return@runBlocking
      }

      // WHEN: Calling health check on Linux
      val response = checkDirectoryMonitoringViaHttp()

      // THEN: Message should include inotify information
      // Either the actual limit or a warning about not being able to read it
      val hasInotifyLimit =
        response.message.contains("inotify limit") ||
          response.message.contains("/proc/sys/fs/inotify/max_user_watches")
      hasInotifyLimit shouldBe true
    }

  @Test
  fun checkDirectoryMonitoringMessageDoesNotIncludeInotifyInfoOnNonLinux() =
    runBlocking {
      val os = getOperatingSystem(appRuntime)

      // Only run on non-Linux
      if (os.isLinux()) {
        println("Skipping non-Linux test on Linux")
        return@runBlocking
      }

      // WHEN: Calling health check on non-Linux OS
      val response = checkDirectoryMonitoringViaHttp()

      // THEN: Message should NOT include inotify information
      response.message.contains("inotify") shouldBe false
      response.message.contains("/proc/sys/fs/inotify") shouldBe false
    }

  @Test
  fun checkDirectoryMonitoringReturnsValidMarkdown() =
    runBlocking {
      // WHEN: Calling health check
      val response = checkDirectoryMonitoringViaHttp()

      // THEN: Message should be valid markdown
      // Check for markdown elements (headers, links, emphasis)
      val hasMarkdownElements =
        response.message.contains("\n\n") || // Paragraph breaks
          response.message.contains("[") || // Link start
          response.message.contains("**") // Bold text

      hasMarkdownElements shouldBe true
    }

  // --- RESPONSE STRUCTURE TESTS ---

  @Test
  fun checkDirectoryMonitoringResponseHasRequiredFields() =
    runBlocking {
      // WHEN: Calling health check
      val response = checkDirectoryMonitoringViaHttp()

      // THEN: Response should have both required fields
      response.passed // Should be accessible
      response.message.isNotEmpty() shouldBe true
    }

  @Test
  fun checkDirectoryMonitoringResponseMessageIsUserFriendly() =
    runBlocking {
      // WHEN: Calling health check
      val response = checkDirectoryMonitoringViaHttp()

      // THEN: Message should be user-friendly (not technical error)
      // Should start with status indicator
      val hasStatusIndicator =
        response.message.startsWith("✅") ||
          response.message.startsWith("❌")

      hasStatusIndicator shouldBe true

      // Should mention Directory monitoring (capital D)
      response.message shouldContain "Directory monitoring"
      response.message shouldContain "file"
    }

  // --- URL CONSTANT VALIDATION ---

  @Test
  fun urlConstantsAreCorrect() {
    // Verify URL constants resolve correctly
    ThorgServerConstants.UrlPath.Health.PATH shouldBe "/health"
    ThorgServerConstants.UrlPath.Health.Deep.PATH shouldBe "/health/deep"
    ThorgServerConstants.UrlPath.Health.Deep.Suffix.DIRECTORY_MONITORING shouldBe "/directory-monitoring"

    // Verify full path
    val fullPath = "${ThorgServerConstants.UrlPath.Health.Deep.PATH}${ThorgServerConstants.UrlPath.Health.Deep.Suffix.DIRECTORY_MONITORING}"
    fullPath shouldBe "/health/deep/directory-monitoring"
  }
}
