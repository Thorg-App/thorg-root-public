package com.asgard.platform

actual fun getTmpDirRoot(): String {
  // java.io.tmpdir is a standard JVM property, always set on all platforms
  return System
    .getProperty("java.io.tmpdir")
    ?.trimEnd('\\', '/') // Normalize trailing slashes
    ?: error("System property [java.io.tmpdir] not found")
}
