package com.thorg.buildtime.event.impl

class FilePathConstants {
  companion object {
    val thorgRoot = System.getenv("THORG_ROOT")

    val eventTSFilePath = "/$thorgRoot/source/libraries/npm/thorgCoreJS/src/event/Event.ts"
    val eventTypeTSFilePath = "/$thorgRoot/source/libraries/npm/thorgCoreJS/src/event/EventType.ts"

    val eventTypeTemplateFilePath = "/$thorgRoot/.templates/tsFileTemplates/EventTypeTemplate.ts"
    val eventTypeMemberPlaceholderStringFilePath = "/$thorgRoot/.templates/tsFileTemplates/EventTypeMemberPlaceholderString.txt"

    val eventTemplateFilePath = "/$thorgRoot/.templates/tsFileTemplates/EventTemplate.ts"
    val eventMemberPlaceholderStringFilePath = "/$thorgRoot/.templates/tsFileTemplates/EventMemberPlaceholderString.txt"
  }
}
