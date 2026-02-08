package com.thorg.core.mutate

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.exception.surface.AsgardFileException
import com.asgard.core.exception.surface.AtomicWriteSkippedException
import com.asgard.core.file.File
import com.asgard.core.file.watcher.FileWatcher
import com.thorg.core.data.core.FrontMatter
import com.thorg.core.data.core.Note
import com.thorg.core.data.core.Vault

/**
 * [NoteMutator](thorg://notes/v3eqjj1a9wkpn7pnejtonpx)
 *
 * Internal interface for note mutation operations.
 *
 * IMPORTANT: This is a low-level internal API. It does NOT check note creation eligibility.
 * Production code should use [com.thorg.core.kernel.internalApi.NoteCreationAPI] which enforces eligibility.
 * Test code may use this directly with appropriate caution.
 */
@AnchorPoint("anchor_point.qDuNMq8TYtDclgSjpnQVI4fT.E")
interface NoteMutator {
  companion object {
    val DEFAULT_EVENT_STRATEGY_TRIGGER: EventStrategy = EventStrategy.TRIGGER_POST_MUTATION
  }

  /** @param noteName [Note Name](thorg://notes/0j9jbeegeekkgh3facwp5tq) */
  suspend fun createNewNote(
    noteName: String,
    rawNoteContent: String,
    optionalFrontMatter: FrontMatter = FrontMatter.empty(),
    vault: Vault,
    eventStrategy: EventStrategy = DEFAULT_EVENT_STRATEGY_TRIGGER,
  ): Note

  suspend fun writeToFile(
    note: Note,
    eventStrategy: EventStrategy = DEFAULT_EVENT_STRATEGY_TRIGGER,
  ): File

  suspend fun deleteNote(
    note: Note,
    eventStrategy: EventStrategy = DEFAULT_EVENT_STRATEGY_TRIGGER,
  )

  suspend fun deleteNote(
    file: File,
    eventStrategy: EventStrategy = DEFAULT_EVENT_STRATEGY_TRIGGER,
  ): File

  /**
   * @param note to update
   * @param newMarkdownContent this is the MARKDOWN portion of the note (without frontmatter).
   * */
  suspend fun updateNoteContentAndWriteToFile(
    note: Note,
    newMarkdownContent: String,
    eventStrategy: EventStrategy = DEFAULT_EVENT_STRATEGY_TRIGGER,
  ): File

  /**
   * ### If previous unchanged
   * In case the previous note's content changed on disk and doesn't match the current content
   * then we WILL SKIP the write operation.
   *
   * In case the previous does NOT exist on disk anymore we WILL SKIP the write operation.
   *
   * ### Atomic write
   * This will perform an atomic write by making a temporary file next to the previous file.
   *
   * @throws AtomicWriteSkippedException if atomic write was skipped.
   * @throws AsgardFileException if there is an issue writing temporary file.
   * */
  suspend fun atomicallyWriteToFileIfPreviousUnchanged(
    previous: Note, new: Note,
    eventStrategy: EventStrategy = DEFAULT_EVENT_STRATEGY_TRIGGER,
  )

  /** Event strategy for [NoteMutator]. */
  enum class EventStrategy {
    /**
     * Don't trigger any additional events. Only rely on [FileWatcher]
     * noticing file changes.
     *
     * Also note for load tests that aim to test [FileWatcher]'s ability to get events,
     * we should use this strategy ([EventStrategy.NONE]. And NOT [TRIGGER_POST_MUTATION].
     * */
    NONE,

    /**
     * Trigger the events ourselves post mutation occurring.
     *
     * ## Usage
     * When this is used the user is still responsible for awaiting kernel to settle.
     * However, for the notes that have used this strategy, the await can happen without
     * minimum delay.
     *
     * ## Motivation
     * Implementation of [FileWatcher] on MacOS show to have about 500ms delay for
     * file changes (much lower for file creates, see note [note](thorg://notes/oupaxlyt0va98romyo9vfcf)).
     * Hence, with this strategy we will trigger the events ourselves.
     *
     * This WILL NOT prevent [FileWatcher] from triggering the same events. Hence,
     * this strategy is going to create duplicate events. But our implementation is
     * ready for duplicate events so for small number of notes being modified this is
     * preferred strategy.
     *
     * The immediate motivation is to be able to have integration tests without 500ms+
     * in between changes within tests. But, we should consider signalling events ourselves
     * when we know of note modifications, and it's not massive amount of modifications.
     * */
    TRIGGER_POST_MUTATION,
  }
}
