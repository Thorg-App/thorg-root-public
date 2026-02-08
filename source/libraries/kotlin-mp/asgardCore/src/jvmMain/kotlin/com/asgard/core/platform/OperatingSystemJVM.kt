package com.asgard.core.platform

import com.asgard.core.platform.impl.JavaRetrievedOSName

private var cachedOperatingSystem: OperatingSystem? = null

/**
 * Returns the current operating system.
 */
actual fun getOperatingSystem(appRuntime: com.asgard.core.platform.AppRuntime): OperatingSystem {
  if (appRuntime == AppRuntime.JVM_MOBILE) {
    // Without this override the System.getProperty("os.name") check makes OS
    // check think we are on Linux when we are running on android.
    return OperatingSystem.ANDROID
  }

  if (cachedOperatingSystem == null) {
    cachedOperatingSystem = JavaRetrievedOSName.get().toOperatingSystem()
  }

  return cachedOperatingSystem!!
}
