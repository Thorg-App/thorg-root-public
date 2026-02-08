package com.asgard.core.file.watcher

/** Added here to make it easier to process events of alike state of file.
 *  For example to branch when the file is present VS not present. */
enum class FilePresence {
  /** File is present (created, modified) */
  Present,

  /** Example: deleted. */
  NotPresent,
}

enum class FileWatcherEventType(
  val filePresence: FilePresence,
) {
  // Common scenarios:
  FileCreated(FilePresence.Present),
  FileModified(FilePresence.Present),
  FileDeleted(FilePresence.NotPresent),

  // Unexpected scenarios:
  OverflowOccurredFileChangeEventsWereLostFilePresent(FilePresence.Present),
  OverflowOccurredFileChangeEventsWereLostFileAbsent(FilePresence.NotPresent),
  UnknownFilePresent(FilePresence.Present),
  UnknownFileAbsent(FilePresence.NotPresent),
}
