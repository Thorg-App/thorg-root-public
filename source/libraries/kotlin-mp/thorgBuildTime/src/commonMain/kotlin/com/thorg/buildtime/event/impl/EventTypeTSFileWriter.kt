package com.thorg.buildtime.event.impl

import com.asgard.core.file.FilePath
import com.thorg.buildtime.event.AbstractEventTSFileWriter
import com.thorg.core.orchestration.events.EventType

class EventTypeTSFileWriter(
  override val templateFilePath: FilePath,
  override val memberDeclarationPlaceholder: String,
) : AbstractEventTSFileWriter() {
  private val eventTypeTemplateStr = "\tpublic static readonly {{EventName}} = new EventType({{EventPayloadClass}})"

  override fun formatMemberDeclaration(member: EventType): String =
    eventTypeTemplateStr
      .replace("{{EventName}}", member.name)
      .replace(
        "{{EventPayloadClass}}",
        member.eventPayloadClass.let { "${it.simpleName}" },
      )
}
