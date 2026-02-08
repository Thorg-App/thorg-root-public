package com.thorg.server.setup.util

import com.asgard.AsgardEnvironment

class EnvHelper {
  companion object {
    fun getHomeDir(): String {
      /**
       * System.getProperty("user.home"):
       * - On **Linux** or **macOS**, it returns the path specified by the `$HOME`
       *   environment variable (e.g., `/home/username`).
       * - On **Windows**, it returns the path corresponding to `%USERPROFILE%`
       *   (e.g., `C:\Users\username`). #gpt4o
       * */
      return System.getProperty("user.home")
    }

    fun isMacOS(): Boolean = System.getProperty("os.name").lowercase().contains("mac")

    fun shouldLogLatestLogLinesSeparately() = AsgardEnvironment.buildType == AsgardEnvironment.BuildType.TEST_BUILD
  }
}
