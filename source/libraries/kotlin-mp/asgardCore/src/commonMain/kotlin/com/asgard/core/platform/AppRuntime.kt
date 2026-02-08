package com.asgard.core.platform

/**
 * Identifier enum to determine the runtime environment of an application calling a Thorg kernel.
 * This is not expected to be a 1:1 mapping from the Operating System. For example, a macOS desktop
 * may call a Thorg kernel from a JVM server, or a Javascript Electron app.
 */
enum class AppRuntime {
  JAVASCRIPT,
  JVM_MOBILE,

  /** JVM runtime when we are not on mobile, this is envisioned to be used for
   *  macOS, Linux, Windows (desktop, laptop use case).
   *
   * Prompting use case for this is usage of [Directory Watcher](thorg://notes/7qhk23wq2k6wkehzvjvakm2)
   */
  JVM_NON_MOBILE,
}
