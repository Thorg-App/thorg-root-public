package com.thorg.core.orchestration.events.data

import com.asgard.core.serialization.AsgardCompactSerializable
import com.asgard.core.serialization.AsgardJson
import com.asgard.core.serialization.AsgardSerializable
import com.thorg.core.data.core.Note
import com.thorg.core.index.fileChangeProcessor.data.IndexIntent
import com.thorg.core.index.fileChangeProcessor.data.StagedEntry
import com.thorg.core.orchestration.events.EventType
import kotlinx.serialization.Serializable
import kotlinx.serialization.serializer

enum class ProcessingType {
  PROCESSED,

  NO_OP_DEEMED_AS_NOT_IN_A_VAULT,
  NO_OP_DEEMED_NOT_MARKDOWN,
  NO_OP_COULD_NOT_SHALLOW_PARSE,
}

@Serializable
class StagedEntryProcessedEvent(
  /** StagedEntry that was processed. */
  val processed: StagedEntry,
  /**
   * We are expecting a Note object that was processed to be set on processed
   * event when the [[processed.intent]] is [[IndexIntent.TO_INDEX]]
   * */
  val note: Note? = null,
  val processingType: ProcessingType,
) : Event(EventType.StagedEntryProcessed),
  AsgardCompactSerializable {

  override fun toCompactJson(): String =
    CompactStagedEntryProcessedEvent(
      filePath = this.processed.filePath.toString(),
      fileNotificationEvent = this.processed.fileNotificationEventOrNull(),
      noteId = this.note?.id,
      processingType = this.processingType,
      intent = this.processed.intent,
    ).toJson()
}

@Serializable
private data class CompactStagedEntryProcessedEvent(
  val filePath: String,
  val fileNotificationEvent: FileNotificationEvent?,
  val noteId: String?,
  val processingType: ProcessingType,
  val intent: IndexIntent,
) : AsgardSerializable {
  override fun toJson(): String = AsgardJson.toJson(serializer(), this)
}
