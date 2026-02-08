package com.thorg.core.orchestration.events

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.file.watcher.FileWatcherEventType
import com.asgard.core.out.LogLevel
import com.asgard.core.thorgSpecific.data.ThorgDocNoteId
import com.thorg.core.kernel.lifecycle.init.init_tracking.InitializationTracker
import com.thorg.core.orchestration.events.data.*
import com.thorg.core.orchestration.events.data.ErrorLoggedEvent
import com.thorg.core.orchestration.events.data.TestFromJSSide
import kotlin.reflect.KClass

enum class EventType(
  val eventPayloadClass: KClass<*>,
  val isError: Boolean,
) {
  /**
   * An event listener registered to All will receive notifications for all events.
   */
  All(Any::class, isError = false),

  InstantiationError(InstantiationErrorEvent::class, isError = true),

  /**
   * Emitted when a log message at [LogLevel.ERROR] or [LogLevel.FATAL] is recorded.
   * Enables error notification systems to react to logged errors.
   *
   * Note: [LogLevel.DATA_ERROR] does NOT trigger this event.
   */
  ErrorLogged(ErrorLoggedEvent::class, isError = true),

  /**
   *  Signals that parent/children hierarchy is ready.
   *
   *  Related doc: [[ThorgDocNoteId.NoteChildren]], [[ThorgDocNoteId.NoteParents]]
   *  */
  HierarchyIsReady(HierarchyIsReadyEvent::class, isError = false),

  LookupReady(LookupReadyEvent::class, isError = false),
  SearchReady(SearchReadyEvent::class, isError = false),

  /**
   * Emitted when we detect a file change.
   *
   * Notes:
   * - There is some delay between the file change and event emission (and therefore processing).
   *   This delay depends on the file system and the file watcher implementation.
   *   On MAC M2Pro with directory watcher
   *   [Modify Events take about 500ms, create about 20ms](thorg://notes/oupaxlyt0va98romyo9vfcf)
   * - This event is triggered on file change detection, not on file change processing. If you
   *   want file change processing event, listen to [[StagedEntryProcessed]].
   * - Look at [[FileWatcherEventType]] for subtypes of file changes this event can carry.
   * */
  FileNotification(FileNotificationEvent::class, isError = false),

  /**
   * Emitted when a StagedEntry has been processed by
   * [[com.thorg.core.index.FileChangeEventProcessor]].
   *
   * Note if deduplication of events is added at event system the expectation that each
   * [[FileNotification]] will be mirrored by [[StagedEntryProcessed]] (we can add a flag in
   * staged entry processed event to make it clear that deduplication type of processing has occurred). */
  StagedEntryProcessed(StagedEntryProcessedEvent::class, isError = false),

  /**
   * Should only be used for testing purposes.
   */
  TestEventFromJSSide(TestFromJSSide::class, isError = false),

  /**
   * Initialization related event: Emitted when we have started to watch directories.
   * This event align with when [[InitializationTracker.Flag.DIRECTORIES_ARE_MONITORED]]
   * is marked as complete.
   *
   * This event is meant to be emitted when we have already STARTED watching directories.
   * Meaning we are already watching directories when this event has happened.
   *
   * Note: I first named it 'StartedWatchingDirectories' but that can be somewhat conflated
   * with event that we are starting to watch directories. Hence, for clarity of current state*/
  DirectoriesAreNowBeingMonitored(DirectoriesAreNowBeingMonitoredEvent::class, isError = false),

  /** Event to be used with unit tests. We should not see these events in production
   * (unless we manually emitted them).
   *
   * Main motivation: is to avoid unit tests that are specific to Event be dependent on
   * implementation of other events. So that when other events change the unit tests
   * for Event remain stable. As well as being able to make unit tests more clear
   * by making fields of this event more specifically named to what we aim to test. */
  EventForUnitTest(UnitTestEvent::class, isError = false),

  /**
   * Emitted when an explicit index/de-index request is made.
   *
   * Unlike [FileNotification], this event does not require file changes on disk.
   * It allows callers to explicitly request indexing or de-indexing of a specific file.
   */
  IndexChangeRequest(IndexChangeRequestEvent::class, isError = false),

  /**
   * Emitted when the focused note changes.
   *
   * Scenarios:
   * - Focus changes from no note to a note
   * - Focus changes from one note to another
   */
  FocusedNoteChanged(FocusedNoteChangedEvent::class, isError = false),

  /**
   * Emitted when markdown content changes need to be synchronized between editors.
   *
   * This event is emitted after a markdown change is written to disk,
   * allowing the SSE layer to broadcast the change to the appropriate editor
   * (native or webview, depending on origin).
   */
  MarkdownContentChanged(MarkdownContentChangedEvent::class, isError = false),

  /**
   * Emitted when native editor content has a frontmatter issue.
   *
   * The WYSIWYG webview editor should react by blocking edits and
   * displaying a call-to-action for the user to fix the issue.
   */
  NativeEditorFrontmatterIssue(NativeEditorFrontmatterIssueEvent::class, isError = false),
  ;

  @AnchorPoint("anchor_point.N74PhnlunXyXFlJCkOxKuov7.E")
  fun getEventLogLevel(): LogLevel {
    // If it is an error at this time do NOT set LogLevel.ERROR as that would cause
    // circular calls from [ErrorLogEventOutConsumer](thorg://notes/wads8kfnnfn95r3rg3m5eue)
    val logLevel = if (this.isError) LogLevel.WARN else LogLevel.INFO_CHATTER

    return logLevel
  }
}
