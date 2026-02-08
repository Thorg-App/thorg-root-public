package com.thorg.server.controller.thorg.api

import com.thorg.core.visitHistory.data.VisitAction
import com.thorg.serverInterface.ThorgServerConstants
import com.thorg.serverInterface.data.request.visitHistory.RecordVisitEventByPathApiRequest
import io.micronaut.http.MediaType
import io.micronaut.http.annotation.Body
import io.micronaut.http.annotation.Post

/**
 * All record operations support [Auto Unfocus](thorg://notes/mxo8g632keryd5uutlxr87b)
 * to handle the use case WHEN we perform back to back [VisitAction.FOCUS] on different
 * notes the server will automatically fill in the [VisitAction.UNFOCUS] that was missing.
 * */
interface VisitHistoryOperations {
  @Post(
    uri = ThorgServerConstants.UrlPath.VisitHistory.Suffix.ENQUEUE_EVENT_BY_PATH,
    produces = [MediaType.APPLICATION_JSON],
  )
  suspend fun enqueueVisitEvent(
    @Body request: RecordVisitEventByPathApiRequest,
  )
}
