package com.thorg.buildtime.event.impl

import com.asgard.core.file.FilePath
import com.thorg.buildtime.event.AbstractEventTSFileWriter
import com.thorg.core.orchestration.events.EventType

class EventTSFileWriter(
  override val templateFilePath: FilePath,
  override val memberDeclarationPlaceholder: String,
) : AbstractEventTSFileWriter() {
  private val eventTemplateStr = "export const {{EventName}}: Event = { eventType: EventType.{{EventType}} }"

  override fun formatMemberDeclaration(member: EventType): String =
    eventTemplateStr
      .replace(
        "{{EventName}}",
        member.eventPayloadClass.let { "${it.simpleName}" },
      ).replace("{{EventType}}", member.name)
}
