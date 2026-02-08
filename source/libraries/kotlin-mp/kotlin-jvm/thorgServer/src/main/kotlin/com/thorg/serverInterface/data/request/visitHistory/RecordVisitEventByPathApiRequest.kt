package com.thorg.serverInterface.data.request.visitHistory

import com.asgard.core.file.impl.filePath
import com.asgard.core.serialization.AsgardJson
import com.asgard.core.serialization.AsgardSerializable
import com.thorg.core.visitHistory.data.UnresolvedPendingVisitEvent
import com.thorg.core.visitHistory.data.VisitAction
import io.micronaut.serde.annotation.Serdeable
import kotlinx.serialization.Serializable

@Serializable
@Serdeable
data class RecordVisitEventByPathApiRequest(
  // TODO: Rename to filePath as this request aims to accept note paths and NON note-paths.
  val notePath: String,
  val action: VisitAction,
  // We pass in the timestamp from the client instead of taking it on the server,
  // so that the timestamp is as close as possible to when the actual event happened.
  val timestampMillisSinceEpoch: Long,
) : AsgardSerializable {
  override fun toJson(): String = AsgardJson.toJson(serializer(), this)

  fun toUnresolvedVisitEvent(): UnresolvedPendingVisitEvent =
    UnresolvedPendingVisitEvent(
      filePath(notePath),
      action,
      timestampMillisSinceEpoch,
    )
}
