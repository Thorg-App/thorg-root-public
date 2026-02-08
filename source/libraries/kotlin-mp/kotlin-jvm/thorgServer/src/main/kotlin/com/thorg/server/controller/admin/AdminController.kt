package com.thorg.server.controller.admin

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.out.OutFactory
import com.asgard.core.out.impl.console.impl.Color
import com.asgard.core.out.impl.console.impl.ConsoleOutputUtil
import com.thorg.server.context.withRequestContext
import com.thorg.serverInterface.ThorgServerConstants
import com.thorg.serverInterface.data.request.ShutdownApiRequest
import com.thorg.serverInterface.data.response.admin.MemoryReportResponse
import io.micronaut.http.HttpResponse
import io.micronaut.http.annotation.Body
import io.micronaut.http.annotation.Controller
import io.micronaut.http.annotation.Get
import io.micronaut.http.annotation.Post
import io.micronaut.runtime.server.EmbeddedServer
import jakarta.inject.Inject
import kotlinx.coroutines.*

/**
 * Controller for administrative operations such as server lifecycle management.
 *
 * This controller handles system-level tasks like server shutdown, and potentially
 * future operations like restart or status checks.
 *
 */
@Controller(ThorgServerConstants.UrlPath.Admin.PATH)
class AdminController
  @Inject
  constructor(
    private val embeddedServer: EmbeddedServer,
    outFactory: OutFactory,
  ) {
    private val out = outFactory.getOutForClass(AdminController::class)

    /**
     * Reports comprehensive JVM memory usage information.
     *
     * This endpoint provides detailed memory metrics useful for monitoring
     * and debugging memory-related issues.
     *
     * ```sh
     * # Invoke example with curl (If the port is 7567)
     * curl --request GET --url "http://localhost:7567/admin/memoryReport"
     * ```
     *
     * @return MemoryReportResponse with memory usage details in bytes
     */
    @Get(ThorgServerConstants.UrlPath.Admin.Suffix.MEMORY_REPORT)
    suspend fun memoryReport(): HttpResponse<MemoryReportResponse> =
      withRequestContext(out) {
        val runtime = Runtime.getRuntime()

        val bytesToMb = { bytes: Long -> bytes.toDouble() / (1024 * 1024) }

        val totalMemoryMb = bytesToMb(runtime.totalMemory())
        val freeMemoryMb = bytesToMb(runtime.freeMemory())
        val maxMemoryMb = bytesToMb(runtime.maxMemory())
        val usedMemoryMb = totalMemoryMb - freeMemoryMb
        val availableMemoryMb = maxMemoryMb - usedMemoryMb

        out.info("Memory report requested")

        HttpResponse.ok(
          MemoryReportResponse(
            totalMemoryMb = totalMemoryMb,
            freeMemoryMb = freeMemoryMb,
            usedMemoryMb = usedMemoryMb,
            maxMemoryMb = maxMemoryMb,
            availableMemoryMb = availableMemoryMb,
          ),
        )
      }

    /**
     * [shutdownServer](thorg://notes/txtd5clx4uaq093s6rzrxve)
     *
     * Initiates a graceful shutdown of the Thorg server.
     *
     * This endpoint triggers Micronaut's shutdown process, which will:
     * 1. Send a ServerShutdownEvent that triggers ShutdownCleanupListener
     * 2. Clean up resources like PID files and port markers
     * 3. Stop the application context
     *
     * ```sh
     * # Invoke example with curl (If the port is 7567)
     * curl --request POST --url "http://localhost:7567/admin/shutdown"
     * ```
     *
     * ## Motivation
     * Supposedly the signals (SIGTERM) are not as reliable on Windows. Hence, we want
     * to add shutdown endpoint, so the server can shut itself down through HTTP endpoint
     * call rather than a process signal.
     *
     * @return HTTP 200 response confirming shutdown initiation
     */
    @AnchorPoint("anchor_point.SZjln9peuiPkAbMQ2bYLh6iS")
    @Post(ThorgServerConstants.UrlPath.Admin.Suffix.SHUTDOWN)
    suspend fun shutdownServer(
      @Body shutdownRequest: ShutdownApiRequest,
    ): HttpResponse<String> =
      withRequestContext(out) {
        if (!shutdownRequest.areYouSureOfShutdown) {
          out.error("Shutdown request received, but areYouSureOfShutdown is false. Aborting shutdown.")

          return@withRequestContext HttpResponse.badRequest("Shutdown request not confirmed. Please set 'areYouSureOfShutdown' to true.")
        }

        out.infoHighlight(
          "Received shutdown request for Thorg server via ${ThorgServerConstants.UrlPath.Admin.PATH}${ThorgServerConstants.UrlPath.Admin.Suffix.SHUTDOWN}.",
        )

        // Launch shutdown off the Netty thread so its event‐loops can tear down.
        // We use a simple daemon Thread here because:
        // 1. It's fully isolated from Micronaut's coroutine scopes or Netty event‐loops.
        // 2. As a daemon, it won't block JVM exit if something goes wrong.
        Thread({
          runBlocking {
            try {
              val delayBeforeStopMs: Long = 100
              out.info("EmbeddedServer will be stopped in [${delayBeforeStopMs}ms]")
              Thread.sleep(delayBeforeStopMs) // give HTTP response a moment to flush

              embeddedServer.stop()
            } catch (e: InterruptedException) {
              // unlikely here, but just in case
              Thread.currentThread().interrupt()
            } catch (e: CancellationException) {
              throw e
            } catch (e: Exception) {
              out.error("Error during server shutdown: ${e.message}")

              // We don't know the current state of 'out' tear down at this point, so at
              // least log something to the STDOUT. When we are running from plugin
              // STDOUT & STDERR should be captured.
              ConsoleOutputUtil.println("Error during server shutdown: ${e.message}", Color.RED)
            }
          }
        }, "AdminControllerSpawnedShutdownThread").apply { isDaemon = true }.start()

        out.infoHighlight("Shutdown command accepted. Server will stop shortly.")
        HttpResponse.ok("Server shutdown process initiated. The server will stop shortly.")
      }
  }
