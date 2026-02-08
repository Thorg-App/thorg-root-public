package com.thorg.server.controller.thorg.api

import com.thorg.serverInterface.ThorgServerConstants
import com.thorg.serverInterface.data.request.sync.AwaitSettledApiRequest
import com.thorg.serverInterface.data.response.sync.AwaitSettledApiResponse
import io.micronaut.http.MediaType
import io.micronaut.http.annotation.Body
import io.micronaut.http.annotation.Post

/**
 * Operations for synchronization.
 */
interface SyncOperations {
  /**
   * Awaits until all outstanding events have been processed.
   *
   * This is useful for ensuring consistency after operations that trigger
   * asynchronous events (e.g., vault registration, file modifications).
   *
   * NOTE: Be careful of this method, as it does NOT add any minimum delays for file modification
   * propagation prior to awaiting for settlement.
   *
   * @param request Contains the timeout in milliseconds
   * @return Response indicating whether the kernel settled within the timeout
   */
  @Post(
    uri = ThorgServerConstants.UrlPath.Sync.Suffix.AWAIT_SETTLED,
    produces = [MediaType.APPLICATION_JSON],
  )
  suspend fun awaitSettled(
    @Body request: AwaitSettledApiRequest,
  ): AwaitSettledApiResponse
}
