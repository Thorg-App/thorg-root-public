package com.thorg.server.setup.startup

import com.asgard.core.out.Out
import com.thorg.server.setup.startup.factory.nonMicronaut.PreMicronautStartupData
import io.kotest.common.runBlocking
import io.micronaut.context.event.ApplicationEventListener
import io.micronaut.runtime.server.event.ServerStartupEvent
import jakarta.inject.Singleton

@Singleton
class StartupReadyLoggerListener(
  @Suppress("MnInjectionPoints") private val startupData: PreMicronautStartupData,
) : ApplicationEventListener<ServerStartupEvent> {
  private val out: Out = startupData.outFactory.getOutForClass(StartupReadyLoggerListener::class)

  override fun onApplicationEvent(event: ServerStartupEvent) {
    runBlocking {
      out.infoHighlight(
        "server_is_ready",
        startupData.mainStartTimeMark.elapsedSinceMainStartAsVal(),
        startupData.thorgBackendConfig.toVal(),
      )
    }
  }
}
