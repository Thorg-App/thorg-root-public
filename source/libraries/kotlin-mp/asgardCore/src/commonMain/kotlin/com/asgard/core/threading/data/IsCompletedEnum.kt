package com.asgard.core.threading.data

/**
 * To be used with withTimeoutOrNull to make it more explicit of what were are passing.
 *
 * ###  Example usage:
 * ```
 *    withTimeoutOrNull(Constants.Timeout.Shutdown.EVENT_SYSTEM_PROCESSING_ON_SHUTDOWN) {
 *       //...
 *
 *       COMPLETED
 *     }
 * ```
 *     */
enum class IsCompletedEnum {
  COMPLETED,
}
