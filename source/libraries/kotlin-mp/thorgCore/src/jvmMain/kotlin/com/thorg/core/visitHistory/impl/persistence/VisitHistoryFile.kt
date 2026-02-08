package com.thorg.core.visitHistory.impl.persistence

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.data.value.MessageWithValues
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.exception.base.usercaused.AsgardUserCausedException
import com.asgard.core.exception.surface.AsgardFileException
import com.asgard.core.file.File
import com.asgard.core.file.ShouldContinueReading
import com.asgard.core.out.Out
import com.asgard.core.thorgSpecific.data.ThorgDocNoteId
import com.asgard.core.thorgSpecific.data.toVal
import com.asgard.core.util.verify
import com.thorg.core.data.core.NoteId
import com.thorg.core.visitHistory.data.VisitPair
import kotlinx.coroutines.CancellationException

/**
 * [VisitHistoryFile](thorg://notes/kq0q698kwhvzgm5pqxbouf7)
 *
 * Represents visit history file.
 *
 * Each line is a [VisitPair] in compact format: `<focusTimestampMillis>:<durationOfVisitMillis>`
 *
 * ## Synchronization:
 * This class does not do its synchronization that responsibility lives
 * at [com.thorg.core.visitHistory.impl.VisitHistoryServiceImpl].
 *
 * ## File Located at:
 * [Visit History file Location](thorg://notes/cqgcad6pqaiwysbesyijq4n)
 *
 * ## Note on performance
 * We must NOT read the entire file unless its absolutely necessary. Adding
 * pairs or retrieving latest pairs MUST be done WITHOUT reading the
 * entire file.
 * */
@AnchorPoint("anchor_point.OesCvAJCPa4DZmQQRv7TEKlr")
class VisitHistoryFile(
  val file: File,
  val noteId: NoteId,
  val out: Out,
) {
  /**
   * Reads the last [VisitPair] from file if exists.
   * Returns null if file doesn't exist or is empty.
   */
  suspend fun readLastVisitPairIfExists(): VisitPair? {
    return if (file.exists()) {
      try {
        readLastVisitPair()
      } catch (e: CancellationException) {
        throw e
      } catch (exc: Exception) {
        out.dataError(
          "Failure to read the last visit pair from existing visit file",
          Val(file, ValType.FILE),
          Val(noteId, ValType.NOTE_ID),
          Val(exc),
        )
        null
      }
    } else {
      null
    }
  }

  /**
   * Reads the last [VisitPair] from file.
   * @throws AsgardFileException if file doesn't exist, is empty, or cannot be parsed.
   */
  fun readLastVisitPair(): VisitPair {
    file.verifyExists()

    var lastValidLine: String? = null

    file.readFromEnd { line ->
      val trimmedLine = line.trim()
      if (trimmedLine.isNotEmpty()) {
        lastValidLine = trimmedLine
        ShouldContinueReading.STOP
      } else {
        ShouldContinueReading.CONTINUE
      }
    }

    val pairLine =
      lastValidLine
        ?: throw AsgardFileException("No valid visit pair found in file", file)

    val lastPair =
      try {
        VisitPair.uncompactDeserialize(pairLine)
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        throw AsgardFileException(
          "Failed to parse last visit pair from file line",
          Val(file, ValType.FILE),
          Val(pairLine, ValType.FILE_LINE_USER_AGNOSTIC, "pair_line"),
          Val(e),
        )
      }

    return lastPair
  }

  /**
   * Appends a [VisitPair] to the file.
   *
   * Validates that the new pair does not overlap with the last pair:
   * `newPair.focusTimestampMillis >= lastPair.unfocusTimestampMillis`
   */
  suspend fun appendVisitPair(newVisitPair: VisitPair) {
    val lastPair = readLastVisitPairIfExists()

    if (lastPair != null) {
      verify(newVisitPair.focusTimestampMillis >= lastPair.unfocusTimestampMillis) {
        MessageWithValues(
          "Cannot append visit pair that overlaps with the last pair.",
          Val(file),
          Val(newVisitPair.compactSerialized(), ValType.VISIT_PAIR_COMPACTED, "new_pair"),
          Val(lastPair.compactSerialized(), ValType.VISIT_PAIR_COMPACTED, "last_pair"),
        )
      }
    }

    val compactedPair = newVisitPair.compactSerialized()

    try {
      this.file.appendText(
        "$compactedPair\n",
        asNewLine = false,
        createParentDirectories = true,
      )
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      throw VisitPairWriteFailedException(newVisitPair, e)
    }

    out.debug("recorded-visit-pair") {
      listOf(
        Val(noteId, ValType.NOTE_ID),
        Val(compactedPair, ValType.VISIT_PAIR_COMPACTED),
      )
    }
  }

  /**
   * Reads all [VisitPair]s from the file.
   */
  fun readAllVisitPairs(): List<VisitPair> =
    file
      .readLines()
      .filter { it.isNotEmpty() }
      .map { line ->
        VisitPair.uncompactDeserialize(line)
      }
}

class VisitPairWriteFailedException(
  newVisitPair: VisitPair,
  cause: Throwable,
) : AsgardUserCausedException(
    MessageWithValues(
      message = "Failed to record visit history. Please check disk space and permissions.",
      Val(newVisitPair.compactSerialized(), ValType.VISIT_PAIR_COMPACTED),
      ThorgDocNoteId.VisitHistoryFileLocation.toVal(),
    ),
    cause,
  )
