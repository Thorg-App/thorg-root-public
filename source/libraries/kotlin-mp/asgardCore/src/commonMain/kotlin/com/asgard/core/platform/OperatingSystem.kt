package com.asgard.core.platform

/**
 * Represents the operating system on which the application is running.
 *
 * 🔨 for simplified version refer to [SimplifiedOS] that focuses on division
 *    between Windows and Unixy system.
 *
 * ⚠️ WARNING: This implementation does NOT work correctly on Android!
 * Android devices will be incorrectly identified as Linux systems.
 * This is intended for testing purposes only and should not be used
 * in production code that needs to run on Android.
 */
enum class OperatingSystem {
  WINDOWS,
  MAC,
  LINUX,
  ANDROID,
  IOS,
  UNKNOWN,
  ;

  fun isMac(): Boolean = this == MAC

  fun isLinux(): Boolean = this == LINUX

  fun isWindows(): Boolean = this == WINDOWS
}

/**
 * Returns the current operating system.
 *
 * NOTE: if [com.asgard.core.platform.AppRuntime.JVM_MOBILE] is used this method
 * will state that [OperatingSystem] is [OperatingSystem.ANDROID] bypassing
 * the entire check.
 */
expect fun getOperatingSystem(appRuntime: com.asgard.core.platform.AppRuntime): OperatingSystem
