package com.thorg.serverInterface.data.request.sync

import io.micronaut.core.annotation.Introspected
import io.micronaut.serde.annotation.Serdeable

/**
 * Request to await for the kernel to settle.
 *
 * @property timeoutMillis Maximum time in milliseconds to wait for settlement.
 */
@Introspected
@Serdeable
data class AwaitSettledApiRequest(
  val timeoutMillis: Long,
)
