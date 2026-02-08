package com.thorg.buildtime.event

import com.asgard.core.file.FilePath
import com.thorg.core.orchestration.events.EventType

abstract class AbstractEventTSFileWriter : TSFileWriter<EventType> {
  private val members = mutableListOf<EventType>()
  abstract val memberDeclarationPlaceholder: String
  abstract val templateFilePath: FilePath

  override fun addMembers(members: List<EventType>) {
    this.members.addAll(members)
  }

  override fun writeToFile(filePath: FilePath) {
    val templateFile = templateFilePath.toFile()
    val template = templateFile.readText()
    val formattedMemberDeclarations = members.joinToString("\n") { formatMemberDeclaration(it) }
    val fileContent = template.replace(memberDeclarationPlaceholder, formattedMemberDeclarations)
    filePath.toFile().writeText(fileContent)
  }

  abstract fun formatMemberDeclaration(member: EventType): String
}
