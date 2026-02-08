package com.thorg.server.util.version

import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.exception.base.AsgardBaseException
import com.asgard.core.out.OutFactory
import jakarta.inject.Singleton
import kotlinx.coroutines.runBlocking

/**
 * Implementation of [ThorgServerVersionGetter] that reads version from classpath resource.
 *
 * The version is read from version.txt bundled in the JAR and cached on first access.
 * Concurrent reads during initialization are harmless - at worst, multiple threads
 * may read the file, but they will all get the same value.
 */
@Singleton
class ThorgServerVersionGetterImpl(
  outFactory: OutFactory,
) : ThorgServerVersionGetter {
  private val out = outFactory.getOutForClass(ThorgServerVersionGetterImpl::class)

  // Simple caching - concurrent reads during initialization are harmless
  private var cachedVersion: String? = null

  override fun getVersion(): String {
    // Return cached version if available
    cachedVersion?.let { return it }

    try {
      // Read version from classpath resource
      val versionText =
        javaClass.classLoader
          .getResourceAsStream("version.txt")
          ?.bufferedReader()
          ?.use { it.readText() }
          ?.trim()
          ?: throw VersionFileNotFoundException("version.txt not found in classpath")

      if (versionText.isBlank()) {
        throw VersionFileEmptyException("version.txt is empty")
      }

      cachedVersion = versionText

      // Log version loaded (using runBlocking since Out methods are suspend)
      runBlocking {
        out.info("version_loaded", Val(versionText, ValType.SERVER_VERSION))
      }

      return versionText
    } catch (e: VersionException) {
      // Re-throw version-specific exceptions
      throw e
    } catch (e: Exception) {
      throw VersionLoadException("Failed to load server version from version.txt", e)
    }
  }
}

/**
 * Base exception for version-related errors.
 */
sealed class VersionException(
  message: String,
  cause: Throwable? = null,
) : AsgardBaseException(message, cause)

/**
 * Thrown when version.txt file is not found in the classpath.
 */
class VersionFileNotFoundException(
  message: String,
) : VersionException(message)

/**
 * Thrown when version.txt file is empty.
 */
class VersionFileEmptyException(
  message: String,
) : VersionException(message)

/**
 * Thrown when there's a generic error loading the version.
 */
class VersionLoadException(
  message: String,
  cause: Throwable,
) : VersionException(message, cause)
