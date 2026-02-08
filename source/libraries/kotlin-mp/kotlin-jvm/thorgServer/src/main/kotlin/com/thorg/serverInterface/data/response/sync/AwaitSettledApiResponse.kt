package com.thorg.serverInterface.data.response.sync

import io.micronaut.serde.annotation.Serdeable

/**
 * Response from await settled endpoint.
 *
 * @property settled Whether the kernel reached a settled state (all events processed).
 */
@Serdeable
data class AwaitSettledApiResponse(
  val settled: Boolean,
)
