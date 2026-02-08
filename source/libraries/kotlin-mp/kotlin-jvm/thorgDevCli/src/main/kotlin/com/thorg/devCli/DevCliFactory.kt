package com.thorg.devCli

import com.asgard.core.out.LogLevelProvider
import com.asgard.core.out.impl.console.ConsoleOutToErrorStreamFactory
import com.thorg.devCli.internal.thorgServerClient.GetNotesClientFactory

object DevCliFactory {
  val outFactory =
    ConsoleOutToErrorStreamFactory.standard(
      logLevelProvider = LogLevelProvider.INFO_VERBOSE,
    )

  val getNotesClientFactory: GetNotesClientFactory =
    GetNotesClientFactory(
      outFactory = outFactory,
    )
}
