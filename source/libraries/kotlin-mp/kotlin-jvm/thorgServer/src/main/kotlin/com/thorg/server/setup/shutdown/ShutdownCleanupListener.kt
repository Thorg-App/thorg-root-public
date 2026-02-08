package com.thorg.server.setup.shutdown

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.lifecycle.impl.CloseUtil
import com.asgard.core.out.OutFactory
import com.thorg.core.kernel.ThorgKernel
import com.thorg.server.setup.startup.factory.nonMicronaut.PreMicronautStartupData
import io.micronaut.context.event.ApplicationEventListener
import io.micronaut.runtime.server.event.ServerShutdownEvent
import io.netty.util.concurrent.GlobalEventExecutor
import jakarta.inject.Singleton
import kotlinx.coroutines.runBlocking
import java.util.concurrent.TimeUnit

/**
 * [Thorg Server shutdown-close handler](thorg://notes/b3f6fhz2p7hemedueext0h4)
 *
 * This is the listener that will be invoked when we are shutting down.
 *
 * Clean up methods should be placed here.
 * */
@AnchorPoint("anchor_point.7kiyftZYAXVEPzHmTFvP3vxp")
@Singleton
class ShutdownCleanupListener(
  @Suppress("MnInjectionPoints") private val startupData: PreMicronautStartupData,
  private val thorgKernel: ThorgKernel,
  private val outFactory: OutFactory,
) : ApplicationEventListener<ServerShutdownEvent> {
  val out = outFactory.getOutForClass(ShutdownCleanupListener::class)

  val osProcessChecker = this.startupData.osProcessChecker

  override fun onApplicationEvent(event: ServerShutdownEvent) =
    runBlocking {
      val currentPIDAsVal =
        Val(osProcessChecker.getCurrentPid(), ValType.PID_PROCESS_ID, "current_pid")

      out.infoHighlight(
        "ServerShutdownEvent received — cleaning up.",
        currentPIDAsVal,
      )

      val closeUtil = CloseUtil(outFactory, ShutdownCleanupListener::class)

      closeUtil.closeIfErrorLogDontThrow(thorgKernel)
      startupData.close()
    }
}
