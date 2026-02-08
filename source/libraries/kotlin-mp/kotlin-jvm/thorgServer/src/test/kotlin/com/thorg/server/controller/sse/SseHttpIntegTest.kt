package com.thorg.server.controller.sse

import com.asgard.testTools.isIntegTestEnabled
import com.thorg.serverInterface.ThorgServerConstants
import io.kotest.matchers.string.shouldContain
import io.micronaut.runtime.server.EmbeddedServer
import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import jakarta.inject.Inject
import org.junit.jupiter.api.Assumptions
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration

/**
 * HTTP-level integration test for SSE endpoints.
 *
 * Verifies actual HTTP behavior:
 * - Content-Type header is text/event-stream
 *
 * Event structure/content verification is done in ThorgMainWebviewSseControllerIntegTest
 * which tests at the Flux level (avoiding HTTP timing complexities).
 *
 * Uses JUnit5 + @MicronautTest per thorgServer testing conventions.
 */
@MicronautTest
class SseHttpIntegTest {
    @Inject
    lateinit var embeddedServer: EmbeddedServer

    @BeforeEach
    fun checkIntegTestEnabled() {
        Assumptions.assumeTrue(
            isIntegTestEnabled(),
            "Skipping SSE HTTP integration test (ASGARD_RUN_INTEG_TESTS not set)"
        )
    }

    /**
     * Verifies SSE endpoint returns correct Content-Type header.
     *
     * HTTP-level verification that the endpoint is correctly configured for SSE.
     */
    @Test
    fun sseEndpointReturnsCorrectContentType() {
        val client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build()

        val request = HttpRequest.newBuilder()
            .uri(URI.create("http://localhost:${embeddedServer.port}${ThorgServerConstants.Sse.PerView.THORG_MAIN_WEBVIEW}"))
            .header("Accept", "text/event-stream")
            .GET()
            .build()

        // WHEN: Connect to SSE endpoint
        val httpResponse = client.send(request, HttpResponse.BodyHandlers.ofInputStream())

        // THEN: Content-Type contains text/event-stream
        val contentType = httpResponse.headers().firstValue("Content-Type").orElse("")
        contentType shouldContain "text/event-stream"

        // Cleanup: close the connection
        httpResponse.body().close()
    }
}
