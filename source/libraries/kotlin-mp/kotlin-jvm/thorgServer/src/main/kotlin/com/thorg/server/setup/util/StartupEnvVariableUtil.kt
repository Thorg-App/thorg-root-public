package com.thorg.server.setup.util

import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.out.LogLevel
import com.asgard.core.out.OutFactory
import com.asgard.core.util.system

class StartupEnvVariableUtil {
  companion object {
    private val ENV_VARIABLES_OF_INTEREST =
      listOf(
        Pair("THORG_SERVER_PORT", ValType.USER_AGNOSTIC_ENV_VARIABLE),
        Pair("MICRONAUT_SERVER_PORT", ValType.USER_AGNOSTIC_ENV_VARIABLE),
      )

    suspend fun logEnvironmentVariablesOfInterest(outFactory: OutFactory) {
      val out = outFactory.getOutForClass(StartupEnvVariableUtil::class)

      out.log(
        LogLevel.INFO_HIGHLIGHT,
        "highlighted_env_variables",
      ) {
        ENV_VARIABLES_OF_INTEREST.map {
          val value = system().getEnvVariable(it.first)

          Val(value, it.second, name = it.first)
        }
      }
    }
  }
}
