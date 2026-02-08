package com.thorg.server

import com.asgard.core.data.value.Val
import com.asgard.core.out.Out
import com.thorg.server.setup.startup.factory.nonMicronaut.PreMicronautStartupData
import io.kotest.common.runBlocking

class ThorgServerMainOutUtil(
  private val out: Out,
) {
  fun outInterrupted(exc: InterruptedException) {
    runBlocking {
      out.infoHighlight(
        "[ThorgServer] Main application interrupted",
        Val(exc),
      )
    }
  }

  /** Note this should be different FROM typical exceptions that can be
   *  thrown by thorg kernel which would be handled by unhandled exception handler.
   *  See [com.thorg.server.setup.exceptionHandler.GlobalExceptionHandler]*/
  fun outErrorOccurredFromServerStart(exc: Exception) {
    runBlocking {
      out.error(
        "[ThorgServer] Error occurred when running ThorgServer application",
        Val(exc),
      )
    }
  }

  companion object {
    fun from(startupData: PreMicronautStartupData): ThorgServerMainOutUtil =
      ThorgServerMainOutUtil(startupData.outFactory.getOutForClass(ThorgServerMain::class))
  }
}
