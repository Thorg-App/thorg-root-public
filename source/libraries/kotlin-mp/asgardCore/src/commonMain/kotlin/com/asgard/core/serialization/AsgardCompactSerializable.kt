package com.asgard.core.serialization

/**
 * Interface for classes that provide a compact JSON representation
 * optimized for logging. When implemented, logging infrastructure will use
 * the compact representation instead of full serialization (if shouldUseCompactForLogging is true).
 *
 * Also see [[AsgardSerializable]]
 *
 * This allows classes to provide a concise version of their data for logging purposes,
 * omitting verbose implementation details while retaining key identifying information.
 */
interface AsgardCompactSerializable {
  /**
   * Returns a compact JSON representation omitting verbose details.
   * Should focus on key identifying information needed for logging and debugging.
   *
   * Suggested approach,
   * 1) create private compact version of your class, use [AsgardJson] on it.
   * ```
   *    override fun toJson(): String = AsgardJson.toJson(serializer(), this)
   * ```
   *
   * @return JSON string with minimal but sufficient information for logs
   */
  fun toCompactJson(): String

  /**
   * Controls whether compact serialization should be used in logging contexts.
   * Defaults to true. Override and return false if full serialization is needed
   * for specific cases.
   *
   * @return true to use compact serialization in logs, false to use full serialization
   */
  val shouldUseCompactForLogging: Boolean
    get() = true
}
