package com.thorg.server

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.platform.AppRuntime
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.thorg.core.kernel.ThorgKernel
import io.kotest.core.spec.Spec
import io.micronaut.context.ApplicationContext
import io.micronaut.http.client.HttpClient
import io.micronaut.runtime.server.EmbeddedServer

/**
 * Base class for Kotest DescribeSpec tests that need access to Micronaut-wired beans.
 *
 * This combines [AsgardDescribeSpec]'s testing infrastructure (structured logging,
 * test lifecycle management, etc.) with Micronaut's dependency injection.
 *
 * ### Usage Example:
 * ```kotlin
 * class MyControllerIntegTest : MicronautAsgardDescribeSpec({
 *   describe("my controller endpoint") {
 *     it("should return expected response") {
 *       val response = httpClient.toBlocking().retrieve(
 *         HttpRequest.GET<Any>("/my-endpoint"),
 *         String::class.java
 *       )
 *       response shouldBe "expected"
 *     }
 *   }
 * })
 * ```
 *
 * ### Available Properties:
 * - [applicationContext] - Micronaut application context
 * - [embeddedServer] - HTTP server for making requests
 * - [httpClient] - HTTP client configured for the embedded server
 * - [thorgKernel] - The ThorgKernel instance
 * - [micronautTestWorkspace] - Test workspace with sample data
 * - [appRuntime] - Application runtime information
 * - [outFactory] - Structured logging (from AsgardDescribeSpec)
 *
 * ### Lifecycle:
 * - `beforeSpec`: Starts Micronaut context, embedded server, and wires up beans
 * - `afterSpec`: Closes HTTP client, stops server, and closes context
 */
@AnchorPoint("anchor_point.micronautAsgardDescribeSpec")
abstract class MicronautAsgardDescribeSpec(
  body: MicronautAsgardDescribeSpec.() -> Unit = {},
  private val config: MicronautAsgardDescribeSpecConfig = MicronautAsgardDescribeSpecConfig.FOR_INTEG_TEST,
) : AsgardDescribeSpec(
    config = config.asgardDescribeSpecConfig,
  ) {
  private val out = outFactory.getOutForClass(MicronautAsgardDescribeSpec::class)

  // Lateinit properties for Micronaut beans
  private lateinit var applicationContextImpl: ApplicationContext
  private lateinit var embeddedServerImpl: EmbeddedServer
  private lateinit var httpClientImpl: HttpClient
  private lateinit var thorgKernelImpl: ThorgKernel
  private lateinit var micronautTestWorkspaceImpl: MicronautTestWorkspace
  private lateinit var appRuntimeImpl: AppRuntime

  /** Public accessor to the Micronaut application context. */
  val applicationContext: ApplicationContext get() = applicationContextImpl

  /** Public accessor to the embedded HTTP server. */
  val embeddedServer: EmbeddedServer get() = embeddedServerImpl

  /** Public accessor to the HTTP client configured for the embedded server. */
  val httpClient: HttpClient get() = httpClientImpl

  /** Public accessor to the ThorgKernel instance. */
  val thorgKernel: ThorgKernel get() = thorgKernelImpl

  /** Public accessor to the test workspace. */
  val micronautTestWorkspace: MicronautTestWorkspace get() = micronautTestWorkspaceImpl

  /** Public accessor to the application runtime. */
  val appRuntime: AppRuntime get() = appRuntimeImpl

  override suspend fun beforeSpec(spec: Spec) {
    // First let the superclass perform its configuration
    super.beforeSpec(spec)

    out.info("Starting Micronaut ApplicationContext")

    // Start Micronaut context
    applicationContextImpl = ApplicationContext.run()

    // Get embedded server and start it
    embeddedServerImpl = applicationContextImpl.getBean(EmbeddedServer::class.java)
    embeddedServerImpl.start()

    out.info("Embedded server started on port: ${embeddedServerImpl.port}")

    // Create HTTP client for the server
    httpClientImpl = applicationContextImpl.createBean(HttpClient::class.java, embeddedServerImpl.url)

    // Get other beans
    thorgKernelImpl = applicationContextImpl.getBean(ThorgKernel::class.java)
    micronautTestWorkspaceImpl = applicationContextImpl.getBean(MicronautTestWorkspace::class.java)
    appRuntimeImpl = applicationContextImpl.getBean(AppRuntime::class.java)

    out.info("Micronaut beans wired up successfully")
  }

  override suspend fun afterSpec(spec: Spec) {
    out.info("Cleaning up Micronaut resources")

    // Close in reverse order
    if (::httpClientImpl.isInitialized) {
      httpClientImpl.close()
    }

    if (::embeddedServerImpl.isInitialized) {
      embeddedServerImpl.stop()
      out.info("Embedded server stopped")
    }

    if (::applicationContextImpl.isInitialized) {
      applicationContextImpl.close()
      out.info("ApplicationContext closed")
    }

    super.afterSpec(spec)
  }

  init {
    body()
  }
}
