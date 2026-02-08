package com.thorg.core.index

import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.exception.base.asgardError
import com.asgard.core.file.impl.filePath
import com.asgard.core.file.watcher.FileWatcherEventType
import com.asgard.core.out.LogLevel
import com.asgard.core.out.Out
import com.asgard.core.out.OutFactory
import com.asgard.core.testTools.out.CommonTestFactory.Companion.outFactory
import com.thorg.core.Constants
import com.thorg.core.data.PathToNoteMap
import com.thorg.core.index.fileChangeProcessor.awaiter.SingleFileProcessedAwaiter
import com.thorg.core.orchestration.events.EventSystem
import com.thorg.core.orchestration.events.data.FileNotificationEvent
import com.thorg.core.orchestration.events.data.StagedEntryProcessedEvent
import com.thorg.core.orchestration.events.data.ProcessingType

interface IEnsureNoteIndexedLogic {
  /**
   * Ensures that a file at the given path has been processed by the indexing system.
   *
   * If the file is already indexed as a note, returns it immediately (fast path).
   *    - 🔔 Does NOT ensure that most updated content of note is indexed. Only that a note is indexed. 🔔
   * If not indexed, triggers file notification processing and waits for completion with timeout.
   *
   * @param filePath Absolute path to the file
   * @return FileIndexingResult indicating the outcome:
   *   - [FileIndexingResult.Indexed] if successfully indexed as markdown note
   *   - [FileIndexingResult.NotMarkdown] if file is not markdown
   *   - [FileIndexingResult.NotInVault] if file is outside vault boundaries
   *   - [FileIndexingResult.ParseFailed] if markdown file could not be parsed (check logs)
   *   - [FileIndexingResult.FileNotFound] if file does not exist
   * @throws com.asgard.core.exception.surface.AsgardTimeoutException if processing takes longer than
   *         [Constants.Timeout.EnsureNoteIndexed.PROCESSING_TIMEOUT]. Timeouts remain as exceptions
   *         because they indicate system problems (not normal file processing outcomes).
   */
  suspend fun getOrIndex(filePath: String): FileIndexingResult
}

/**
 * Logic for ensuring a note at a given file path is indexed in PathToNoteMap.
 *
 * If the note is already indexed, returns it immediately.
 * If not indexed, triggers file notification processing and waits for completion.
 */
class EnsureNoteIndexedLogic(
  private val pathToNoteMap: PathToNoteMap,
  private val eventSystem: EventSystem,
  private val outFactory: OutFactory,
) : IEnsureNoteIndexedLogic {
  private val out: Out = outFactory.getOutForClass(EnsureNoteIndexedLogic::class)

  /** See [IEnsureNoteIndexedLogic.getOrIndex] */
  override suspend fun getOrIndex(filePath: String): FileIndexingResult {
    // 1. Fast path: check if already indexed
    pathToNoteMap.getNoteForFileIfExists(filePath)?.let { note ->
      out.log(
        LogLevel.DEBUG,
        "ensureIndexed_foundExistingNote",
        Val(filePath, ValType.FILE_PATH_STRING),
      )

      return FileIndexingResult.Indexed(note)
    }

    out.debug("did_not_find_indexed_note_attempting_to_index") {
      listOf(Val(filePath, ValType.FILE_PATH_STRING))
    }

    // 2. Verify file exists
    val filePathTyped = filePath(filePath)
    val file =
      com.asgard.core.file
        .file(filePathTyped)
    if (!file.exists()) {
      return FileIndexingResult.FileNotFound(filePathTyped)
    }

    // 3. Create awaitable event listener
    val listener = SingleFileProcessedAwaiter(file.path)
    eventSystem.registerToListenForEvent(listener)

    try {
      out.log(
        LogLevel.DEBUG,
        "ensure_indexed_triggering_event",
        Val(filePath, ValType.FILE_PATH_STRING),
      )

      // 4. Emit file notification event
      // Use FileModified even for potentially new files because:
      // 1) File exists at emission time (verified above)
      // 2) More general than FileCreated (works for re-indexing)
      // 3) FileChangeProcessor handles both types identically
      eventSystem.enqueueEventForEmission(
        FileNotificationEvent(
          filePath = file.path,
          updateType = FileWatcherEventType.FileModified,
          extraDebugInfo = "ensureNoteIndexedForPath",
        ),
      )

      // 5. Await processing with timeout
      // Note: await() can throw AsgardTimeoutException - we let it propagate.
      // Timeouts are exceptional (indicate system problem like event processing stuck),
      // not a normal file processing outcome, so they remain as exceptions rather
      // than becoming a FileIndexingResult case.
      listener.await(Constants.Timeout.EnsureNoteIndexed.PROCESSING_TIMEOUT)

      val event = listener.getProcessedEvent()
      val result = mapEventToResult(event)

      // Log completion for successful indexing
      if (result is FileIndexingResult.Indexed) {
        out.debug("ensure_indexed_completed") {
          listOf(
            Val(filePath, ValType.FILE_PATH_STRING),
            Val(result.note.id, ValType.NOTE_ID),
          )
        }
      }

      return result
    } finally {
      eventSystem.unregisterEventListener(listener)
    }
  }

  /**
   * Maps StagedEntryProcessedEvent to FileIndexingResult.
   *
   * Uses processingType to determine the appropriate result case.
   * The event is obtained from SingleFileProcessedAwaiter.getProcessedEvent().
   *
   * Note: No else branch in the when expression - compiler enforces exhaustiveness.
   * If a new ProcessingType is added to the enum, this function will fail to compile
   * until a corresponding FileIndexingResult case is added and handled here.
   * This provides compile-time safety against missing case handling.
   */
  private fun mapEventToResult(event: StagedEntryProcessedEvent): FileIndexingResult {
    val filePath = event.processed.filePath

    return when (event.processingType) {
      ProcessingType.PROCESSED -> {
        if (filePath.exists()) {
          // PROCESSED when the file exists means successfully indexed as a note
          // Note: event.note should always be present for PROCESSED type
          event.note?.let { FileIndexingResult.Indexed(it) }
            ?: asgardError("PROCESSED event missing note for file") {
              listOf(Val(filePath, ValType.FILE_PATH_STRING))
            }
        } else {
          FileIndexingResult.FileNotFound(filePath)
        }
      }

      ProcessingType.NO_OP_DEEMED_AS_NOT_IN_A_VAULT -> {
        FileIndexingResult.NotInVault(filePath)
      }

      ProcessingType.NO_OP_DEEMED_NOT_MARKDOWN -> {
        FileIndexingResult.NotMarkdown(filePath)
      }

      ProcessingType.NO_OP_COULD_NOT_SHALLOW_PARSE -> {
        FileIndexingResult.ParseFailed(filePath)
      }
    }
  }
}
