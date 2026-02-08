package com.thorg.server.listeners

import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.out.OutFactory
import io.micronaut.context.event.ApplicationEventListener
import io.micronaut.runtime.server.EmbeddedServer
import io.micronaut.runtime.server.event.ServerStartupEvent
import jakarta.inject.Singleton
import kotlinx.coroutines.runBlocking

/** Class that listens for the server startup event and logs the port number. */
@Singleton
class ServerStartupListenerPortLogger(
  outFactory: OutFactory,
  private val embeddedServer: EmbeddedServer,
) : ApplicationEventListener<ServerStartupEvent> {
  val out = outFactory.getOutForClass(ServerStartupListenerPortLogger::class)

  override fun onApplicationEvent(event: ServerStartupEvent) {
    val port = embeddedServer.port

    val msg = "Thorg Server started."
    val valueDescription = "embeddedServer.port"

    /** Print to console the port that the server started on so  */
    System.out.println("$msg $valueDescription=$port")
    runBlocking {
      out.info(
        msg,
        Val(
          port.toString(),
          ValType.PORT_AS_STRING,
          valueDescription,
        ),
      )
    }
  }
}
