package com.thorg.server.util.version

/**
 * Interface for retrieving the thorg-server version.
 *
 * Implementations should cache the version to avoid repeated file I/O operations.
 */
interface ThorgServerVersionGetter {
  /**
   * Gets the server version.
   *
   * The version is read from version.txt (located next to build.gradle.kts)
   * and cached on first access.
   *
   * @return The server version string (e.g., "0.0.1")
   */
  fun getVersion(): String
}
