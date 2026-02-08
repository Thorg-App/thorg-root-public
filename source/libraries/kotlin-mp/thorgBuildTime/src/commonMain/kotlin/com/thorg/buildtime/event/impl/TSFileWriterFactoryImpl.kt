package com.thorg.buildtime.event.impl

import com.asgard.core.file.FilePath
import com.asgard.core.file.impl.filePath
import com.thorg.buildtime.event.TSFileWriter
import com.thorg.buildtime.event.TSFileWriterFactory
import kotlin.reflect.KClass

class TSFileWriterFactoryImpl : TSFileWriterFactory {
  override fun getTSFileWriterForClass(clazz: KClass<*>): TSFileWriter<*> =
    when (clazz) {
      EventTypeTSFileWriter::class -> eventTypeTSFileWriter()
      EventTSFileWriter::class -> eventTSFileWriter()
      else -> throw IllegalArgumentException("No TSFileWriter found for class $clazz")
    }

  private fun eventTypeTSFileWriter(): TSFileWriter<*> =
    EventTypeTSFileWriter(
      templateFilePath = filePath(FilePathConstants.eventTypeTemplateFilePath),
      memberDeclarationPlaceholder =
        readPlaceholderFromTemplate(
          filePath(FilePathConstants.eventTypeMemberPlaceholderStringFilePath),
        ),
    )

  private fun eventTSFileWriter(): TSFileWriter<*> =
    EventTSFileWriter(
      templateFilePath = filePath(FilePathConstants.eventTemplateFilePath),
      memberDeclarationPlaceholder =
        readPlaceholderFromTemplate(
          filePath(FilePathConstants.eventMemberPlaceholderStringFilePath),
        ),
    )

  fun readPlaceholderFromTemplate(templateFilePath: FilePath): String = templateFilePath.toFile().readText()
}
