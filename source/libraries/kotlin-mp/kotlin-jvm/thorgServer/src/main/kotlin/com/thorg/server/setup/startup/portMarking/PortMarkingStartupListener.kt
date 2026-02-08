package com.thorg.server.setup.startup.portMarking

import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.out.Out
import com.asgard.core.out.OutFactory
import com.thorg.server.setup.startup.factory.nonMicronaut.PreMicronautStartupData
import io.kotest.common.runBlocking
import io.micronaut.context.event.ApplicationEventListener
import io.micronaut.runtime.server.event.ServerStartupEvent
import jakarta.inject.Singleton

/**
 * Listens for the Micronaut ServerStartupEvent and uses the PortMarker
 * to record the actual port the server started on into the port file.
 *
 * @param portMarker The service responsible for writing the port to the file.
 * @param outFactory Factory for creating structured loggers.
 */
@Singleton // Make it a Singleton bean so Micronaut automatically registers it
class PortMarkingStartupListener(
  @Suppress("MnInjectionPoints") private val startupData: PreMicronautStartupData,
  outFactory: OutFactory,
) : ApplicationEventListener<ServerStartupEvent> { // Listen for ServerStartupEvent

  private val out: Out = outFactory.getOutForClass(PortMarkingStartupListener::class)

  /**
   * Handles the server startup event.
   *
   * @param event The ServerStartupEvent containing information about the running server.
   */
  override fun onApplicationEvent(event: ServerStartupEvent) {
    // The event source is the EmbeddedServer instance
    val server = event.source
    val actualPort = server.port.toLong() // Get the actual port the server bound to
    val portVal = Val(actualPort, ValType.PORT_AS_LONG, "actual_server_port")

    runBlocking {
      out.info("Server startup event received. Marking port.", portVal)

      // Use the PortMarker to write the port to the file
      startupData.portMarker.markPort(actualPort)
    }
  }
}
