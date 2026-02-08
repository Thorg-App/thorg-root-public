package com.asgard.core.platform.impl

import com.asgard.core.platform.OperatingSystem
import com.asgard.core.platform.SimplifiedOS
import com.asgard.core.platform.impl.JavaRetrievedOSName.Companion.get
import java.util.*

/** Use [get] to retrieve. */
class JavaRetrievedOSName private constructor(
  private val osName: String,
) {
  fun toOperatingSystem(): OperatingSystem =
    when {
      isWindows() -> OperatingSystem.WINDOWS
      isMac() -> OperatingSystem.MAC
      isLinux() -> OperatingSystem.LINUX
      else -> OperatingSystem.UNKNOWN
    }

  private fun isLinux(): Boolean = osName.contains("nix") || osName.contains("nux") || osName.contains("aix")

  private fun isMac(): Boolean = osName.contains("mac") || osName.contains("darwin")

  private fun isWindows(): Boolean = osName.contains("win")

  fun toSimplifiedOS(): SimplifiedOS {
    if (isWindows()) {
      return SimplifiedOS.Windows
    }
    if (isMac()) {
      return SimplifiedOS.Unixy
    }
    if (isLinux()) {
      return SimplifiedOS.Unixy
    }
    error("Unknown operating system: [$osName]")
  }

  companion object {
    private var cachedOperatingSystem: JavaRetrievedOSName? = null

    fun get(): JavaRetrievedOSName {
      if (cachedOperatingSystem == null) {
        cachedOperatingSystem =
          JavaRetrievedOSName(
            System.getProperty("os.name")?.lowercase(Locale.ROOT) ?: error("Operating system property [os.name] not found"),
          )
      }

      return cachedOperatingSystem!!
    }
  }
}
