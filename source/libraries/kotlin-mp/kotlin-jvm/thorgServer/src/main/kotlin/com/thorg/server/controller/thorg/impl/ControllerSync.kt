package com.thorg.server.controller.thorg.impl

import com.asgard.core.out.Out
import com.asgard.core.out.OutFactory
import com.thorg.core.kernel.ThorgKernel
import com.thorg.server.context.withRequestContext
import com.thorg.server.controller.thorg.api.SyncOperations
import com.thorg.serverInterface.ThorgServerConstants
import com.thorg.serverInterface.data.request.sync.AwaitSettledApiRequest
import com.thorg.serverInterface.data.response.sync.AwaitSettledApiResponse
import io.micronaut.http.annotation.Controller
import kotlin.time.Duration.Companion.milliseconds

/**
 * Controller for synchronization operations.
 */
@Controller(ThorgServerConstants.UrlPath.Sync.PATH)
class ControllerSync(
  private val thorgKernel: ThorgKernel,
  private val outFactory: OutFactory,
) : SyncOperations {
  private val out: Out = outFactory.getOutForClass(ControllerSync::class)

  override suspend fun awaitSettled(request: AwaitSettledApiRequest): AwaitSettledApiResponse =
    withRequestContext(out) {
      val timeout = request.timeoutMillis.milliseconds
      thorgKernel.api.sync.awaitSettled(timeout)
      AwaitSettledApiResponse(settled = true)
    }
}
