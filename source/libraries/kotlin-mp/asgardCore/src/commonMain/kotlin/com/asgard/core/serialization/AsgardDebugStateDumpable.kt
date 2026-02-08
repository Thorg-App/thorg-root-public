package com.asgard.core.serialization

/**
 * Provides functionality to serialize and dump partial state information
 * of an object or system for development debugging purposes. The data
 * generated is **INCOMPLETE** and intended solely for aiding debugging.
 *
 * Example usage:
 * Add into your test:
 * ```
 *  file("/tmp/out").writeText(thorgKernel.dumpDebugStateAsJson())
 * ```
 */
interface AsgardDebugStateDumpable {
  suspend fun dumpDebugStateAsJson(): String
}
