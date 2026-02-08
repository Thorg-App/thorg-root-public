package com.asgard.sandbox

import com.asgard.core.util.system

class SandboxTestEnvHelper {
  companion object {
    fun areLongRunningSandboxTestsAllowed(): Boolean {
      val value = system().getEnvVariable("THORG_SANDBOX_LONG_RUNNING_TESTS_ALLOWED")

      val areAllowed = value != null && value == "true"

      if (areAllowed) {
        println("Long running sandbox tests are allowed")
      } else {
        println(
          "Long running sandbox tests are NOT allowed, Define THORG_SANDBOX_LONG_RUNNING_TESTS_ALLOWED=true (environment variable) to allow them",
        )
      }

      return areAllowed
    }
  }
}
