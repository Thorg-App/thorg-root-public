package com.asgard.testTools

import org.junit.platform.commons.util.RuntimeUtils

class TestEnvUtil {
  companion object {
    val isDebugMode: Boolean by lazy {
      RuntimeUtils.isDebugMode()
    }

    val isRunningInIntelliJ: Boolean by lazy {
      isRunningInIntelliJImpl()
    }

    private fun isRunningInIntelliJImpl(): Boolean {
      // Check for IntelliJ-specific system properties
      val throughSystemPropertyCheck =
        System.getProperty("idea.test.cyclic.buffer.size") != null ||
          System.getProperty("idea.launcher.port") != null ||
          System.getProperty("idea.launcher.bin.path") != null

      return throughSystemPropertyCheck ||
        // Check for IntelliJ classes in classpath
        try {
          Class.forName("com.intellij.rt.execution.application.AppMainV2")
          true
        } catch (e: ClassNotFoundException) {
          false
        }
    }
  }
}
