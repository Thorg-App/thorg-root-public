package com.asgard.testTools.platform

object MemoryUtil {
  val javaHeapSpaceMB by lazy {
    Runtime.getRuntime().maxMemory() / (1024 * 1024)
  }
}
