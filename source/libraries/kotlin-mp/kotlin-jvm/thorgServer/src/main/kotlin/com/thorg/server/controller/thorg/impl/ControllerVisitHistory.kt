package com.thorg.server.controller.thorg.impl

import com.asgard.core.out.Out
import com.asgard.core.out.OutFactory
import com.thorg.core.kernel.ThorgKernel
import com.thorg.server.context.withRequestContext
import com.thorg.server.controller.thorg.api.VisitHistoryOperations
import com.thorg.serverInterface.ThorgServerConstants
import com.thorg.serverInterface.data.request.visitHistory.RecordVisitEventByPathApiRequest
import io.micronaut.http.annotation.Controller

@Controller(ThorgServerConstants.UrlPath.VisitHistory.PATH)
class ControllerVisitHistory(
  private val thorgKernel: ThorgKernel,
  outFactory: OutFactory,
) : VisitHistoryOperations {
  private val out: Out = outFactory.getOutForClass(ControllerVisitHistory::class)

  override suspend fun enqueueVisitEvent(request: RecordVisitEventByPathApiRequest) =
    withRequestContext(out) {
      val unresolvedVisitEvent = request.toUnresolvedVisitEvent()

      thorgKernel.visitHistoryService.enqueueUnresolvedEvent(unresolvedVisitEvent)
    }
}
