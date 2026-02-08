package com.thorg.buildtime.event.impl

import com.asgard.core.file.FilePath
import com.asgard.core.file.impl.filePath
import com.thorg.core.orchestration.events.EventType

class EventSyncTS(
  private val fileWriterFactory: TSFileWriterFactoryImpl = TSFileWriterFactoryImpl(),
  private val eventFilePathTS: FilePath =
    filePath(FilePathConstants.eventTSFilePath),
  private val eventTypeFilePathTS: FilePath =
    filePath(FilePathConstants.eventTypeTSFilePath),
) {
  private val eventTSFileWriter =
    fileWriterFactory
      .getTSFileWriterForClass(EventTSFileWriter::class) as EventTSFileWriter

  private val eventTypeTSFileWriter =
    fileWriterFactory
      .getTSFileWriterForClass(EventTypeTSFileWriter::class) as EventTypeTSFileWriter

  fun syncEventsToTS() {
    println("Syncing events between kotlin and TS")

    eventTypeTSFileWriter.addMembers(EventType.values().toList())
    eventTSFileWriter.addMembers(EventType.values().toList())
    eventTypeTSFileWriter.writeToFile(eventTypeFilePathTS)
    eventTSFileWriter.writeToFile(eventFilePathTS)
  }
}
