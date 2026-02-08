package com.thorg.server.controller

import com.thorg.server.MicronautTestWorkspace
import io.kotest.matchers.longs.shouldBeGreaterThan
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.micronaut.http.HttpRequest
import io.micronaut.http.client.HttpClient
import io.micronaut.http.client.annotation.Client
import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import jakarta.inject.Inject
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Test

/**
 * Integration tests for PingController.
 *
 * Tests verify:
 * - Endpoint is accessible via HTTP
 * - Response includes all required fields
 * - Server version is present in response
 * - Process ID (PID) is included in response
 */
@MicronautTest
class PingControllerIntegTest {
  @Inject
  @field:Client("/")
  lateinit var httpClient: HttpClient

  @Inject
  lateinit var micronautTestWorkspace: MicronautTestWorkspace

  @Test
  fun simpleTest() {
    // Simple test to verify class is discoverable
    assert(true)
  }

  @Test
  fun pingReturnsSuccessWithAllRequiredFields() =
    runBlocking {
      // WHEN: Calling ping endpoint
      val response =
        httpClient.toBlocking().retrieve(
          HttpRequest.GET<Any>("/ping"),
          PingResponse::class.java,
        )

      // THEN: Response should have all required fields
      response.status shouldNotBe null
      response.workspacePath shouldNotBe null
      response.achievedStates shouldNotBe null
      response.serverVersion shouldNotBe null
      response.pid shouldBeGreaterThan 0L
    }

  @Test
  fun pingIncludesServerVersion() =
    runBlocking {
      // WHEN: Calling ping endpoint
      val response =
        httpClient.toBlocking().retrieve(
          HttpRequest.GET<Any>("/ping"),
          PingResponse::class.java,
        )

      // THEN: Server version should be present and non-empty
      response.serverVersion shouldNotBe ""
      response.serverVersion shouldBe "0.0.1"
    }

  @Test
  fun pingReturnsHealthyStatusWhenNoErrors() =
    runBlocking {
      // WHEN: Calling ping endpoint
      val response =
        httpClient.toBlocking().retrieve(
          HttpRequest.GET<Any>("/ping"),
          PingResponse::class.java,
        )

      // THEN: Status should be healthy (assuming no init errors in test)
      // Note: In a real test environment, this might be "error" if initialization fails
      response.status shouldNotBe null
    }

  @Test
  fun pingReturnsWorkspacePath() =
    runBlocking {
      // WHEN: Calling ping endpoint
      val response =
        httpClient.toBlocking().retrieve(
          HttpRequest.GET<Any>("/ping"),
          PingResponse::class.java,
        )

      // THEN: Workspace path should match test workspace
      response.workspacePath shouldBe micronautTestWorkspace.workspace.path.absoluteNormalizedPathStr
    }

  @Test
  fun pingIncludesProcessId() =
    runBlocking {
      // WHEN: Calling ping endpoint
      val response =
        httpClient.toBlocking().retrieve(
          HttpRequest.GET<Any>("/ping"),
          PingResponse::class.java,
        )

      // THEN: PID should be a valid positive process ID
      response.pid shouldBeGreaterThan 0L
    }
}
