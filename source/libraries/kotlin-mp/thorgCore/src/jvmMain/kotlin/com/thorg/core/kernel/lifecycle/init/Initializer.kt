package com.thorg.core.kernel.lifecycle.init

import com.asgard.AsgardEnvironment
import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.data.toSerializableThrowable
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.exception.base.AsgardBaseException
import com.asgard.core.file.LogCleanerImpl
import com.asgard.core.file.watcher.FileWatcher
import com.asgard.core.out.Out
import com.asgard.core.out.OutFactory
import com.asgard.core.out.time
import com.asgard.core.thorgSpecific.data.ThorgDocNoteId
import com.asgard.core.thorgSpecific.data.toVal
import com.asgard.core.threading.extensions.awaitCatching
import com.asgard.core.util.env
import com.asgard.core.util.envBooleanDefaultFalse
import com.asgard.core.util.envLongOrNull
import com.asgard.core.util.system
import com.asgard.core.util.time.MainStartTimeMark
import com.thorg.core.data.InternalObjects
import com.thorg.core.data.PathToNoteMap
import com.thorg.core.data.Workspace
import com.thorg.core.data.WorkspaceSupporters
import com.thorg.core.data.core.IsVaultCheckerImpl
import com.thorg.core.data.core.Note
import com.thorg.core.data.core.NoteId
import com.thorg.core.data.core.vault.VaultIdProvider
import com.thorg.core.index.data.IndexUpdateRequest
import com.thorg.core.index.fileChangeProcessor.*
import com.thorg.core.index.fileChangeProcessor.data.UpsertedNotes
import com.thorg.core.index.nameIndex.NameIndexUpdateResult
import com.thorg.core.index.searchIndex.SearchIndex
import com.thorg.core.kernel.ThorgKernel
import com.thorg.core.kernel.lifecycle.init.init_tracking.InitializationTracker
import com.thorg.core.kernel.lifecycle.init.verify.singleProcess.SingleProcessPerWorkspaceVerifier
import com.thorg.core.markdown.shallowParse.NoteShallowParserL2
import com.thorg.core.markdown.shallowParse.NoteShallowParserL3VaultAwareImpl
import com.thorg.core.orchestration.config.ThorgConfigManager
import com.thorg.core.orchestration.events.EventSystem
import com.thorg.core.orchestration.events.data.*
import com.thorg.core.orchestration.file.FileChangeEventEmitterFactory
import com.thorg.core.testing.chaos.ChaosSnail
import com.thorg.core.testing.chaos.ChaosSnail.InteractionPoint.InInitializationAfterSearchIndexReadyBeforeDirectoriesMonitored
import com.thorg.core.visitHistory.VisitHistoryService
import com.thorg.core.visitHistory.data.VisitPair
import kotlinx.coroutines.*

/**
 * Class with responsibility of performing initialization actions.
 *
 * For startup diagram refer to:
 * [[tm.diagram.open-app-data-flow-sequence]]/v5ul5xsjirppn1ck0vtdbek
 *  */
@AnchorPoint("anchor_point.LzkEQvV0zL30SDy4cdRTOisO")
class Initializer(
  val outFactory: OutFactory,
  private val mainStartTimeMark: MainStartTimeMark,
  private val kernel: ThorgKernel,
  val thorgConfigManager: ThorgConfigManager,
  val workspace: Workspace,
  private val eventSystem: EventSystem,
  private val noteShallowParserL2: NoteShallowParserL2,
  private val fileWatcher: FileWatcher,
  private val initializationTracker: InitializationTracker,
  private val processorCoroutineScope: CoroutineScope,
  private val chaosSnail: ChaosSnail,
  private val singleProcessPerWorkspaceVerifier: SingleProcessPerWorkspaceVerifier,
) {
  private val out: Out = outFactory.getOutForClass(Initializer::class)

  @AnchorPoint("anchor_point.TZ49dudN4eqFalhHOkXygizb")
  fun kickOffInitialBackgroundParsing(): Initializer {
    // this will use the coroutineContext defined above
    processorCoroutineScope.launch {
      try {
        initialize()
      } catch (exc: CancellationException) {
        out.info("Initializer__got-cancellation-exception")
        throw exc
      } catch (exc: Exception) {
        out.fatal("Initializer Failed to initialize ThorgKernel", Val(exc, ValType.THROWABLE_KT))

        // Mark error on tracker for ping endpoint to access
        initializationTracker.markInitializationFailed(exc)

        eventSystem.enqueueEventForEmission(
          InstantiationErrorEvent(exc.toSerializableThrowable()),
        )
      }
    }

    return this
  }

  /**
   * This method right now has a dependency that isn't very apparent on
   * `root.md` notes to be shallow parsed, as [VisitHistoryService]
   * relies on being able to use [VaultIdProvider] to get vault id.
   * But [VaultIdProvider] needs 'root.md' notes to be parsed.
   *
   * Related benchmark data:
   * [Reading events Benchmarks](thorg://notes/gpz36v96y8b3di2v64q9pfk)
   * For 5,000 visit history files we are talking about 30milliseconds.
   * */
  suspend fun readInVisitEventsAndEnableConsumption(): Map<NoteId, VisitPair> {
    try {
      val lastEvents =
        kernel.visitHistoryService.readInLastVisitPairsForUserDuringInit(workspace.getVaults())

      return lastEvents
    } finally {
      // Putting this into a finally block, presuming that even in the failure
      // to read in initial events we want to enable consumption of events
      // from the channel otherwise it's just going to grow consuming memory,
      // and not recording any of the visit events.
      kernel.visitHistoryService.enableConsumption()
    }
  }

  @AnchorPoint("anchor_point.VNV31Ordh2tmPidygrMrBuMQ")
  suspend fun initialize() {
    failOnInitIfEnvVarIsSet()
    delayOnInitIfEnvVarIsSet()

    out.time({ initializeImpl() }, "Initializer__entire_initialize__on_init")
  }

  /**
   * [THORG_DEV_DELAY_ON_INIT_MILLIS](thorg://notes/q14lwac70c3a8h9ni9jwoqy)
   * */
  private suspend fun delayOnInitIfEnvVarIsSet() {
    if (AsgardEnvironment.buildType.isNonRelease) {
      envLongOrNull("THORG_DEV_DELAY_ON_INIT_MILLIS")?.let { delayMs ->
        out.warn("THORG_DEV_DELAY_ON_INIT_MILLIS is set. Delaying initialization by [$delayMs] ms")

        delay(delayMs)
      }
    }
  }

  /**
   * In NON-Release IF [THORG_DEV_FAIL_SERVER_ON_INIT](thorg://notes/1cmoliu1ts0rxf5y96bl0tj)
   * environment variable is set to 'true' will throw an exception. */
  @AnchorPoint("anchor_point.qTbFT5hrmIVqJ8K6n6UECOxc.E")
  private fun failOnInitIfEnvVarIsSet() {
    if (AsgardEnvironment.buildType.isNonRelease &&
      envBooleanDefaultFalse("THORG_DEV_FAIL_SERVER_ON_INIT")
    ) {
      throw AsgardBaseException(
        "THORG_DEV_FAIL_ON_INIT=true we are failing on purpose",
        Val(env("THORG_ROOT"), ValType.FILE_PATH_STRING),
        ThorgDocNoteId.Workspace.toVal("sample description added in server"),
        ThorgDocNoteId.NoteName.toVal("Just another doc id added"),
      )
    }
  }

  private suspend fun initializeImpl() {
    // We add supervisorScope so that we can get the more optional data of visitation history,
    // without crashing parent scope if visitation history retrieval fails.
    //
    // See: [Pattern: Getting Nice To Have Data In Async Without Crashing Required Data Get](http://www.glassthought.com/notes/tuc816mbd0fu96ydcn8gbqy)
    supervisorScope {
      out.info("initialize-started")

      val deferredSingleProcessVerification =
        async {
          singleProcessPerWorkspaceVerifier.verifyRecordSideEffects()
        }

      // We are primarily doing this so that [vault Id](thorg://notes/d0hjf6wbbrfeiriivbahumm) can
      // be used early right away in initialization.
      val rootNoteList = out.time({ quickParseJustRootNotes() }, "quick_parse_just_root_notes_on_init")
      workspace.supporters.pathToNoteMap.setFromNotes(rootNoteList)

      // Ideally we want to spawn this off BEFORE the note shallow parse. However,
      // right now reading visitation history requires root.md notes to be parsed, as
      // [vault Id](thorg://notes/d0hjf6wbbrfeiriivbahumm) comes from root.md note.
      // In the future we will want to optimize this such that we can shallow parse
      // root.md notes right at beginning to have their metadata.
      val deferredVisitEvents: Deferred<Map<NoteId, VisitPair>> =
        async {
          readInVisitEventsAndEnableConsumption()
        }

      val initialNotesList = out.time({ quickParseAll() }, "quick_parse_all_notes_on_init")
      workspace.supporters.pathToNoteMap.setFromNotes(initialNotesList)

      val notes = workspace.notes()

      val nameIndexUpdateResult = out.time({ initNameIndex(notes) }, "init_name_index_on_init")

      out.time({ initNoteIdIdx(notes, nameIndexUpdateResult) }, "init_note_id_index_on_init")

      out.time({
        deferredVisitEvents.awaitCatching(out, "visit_history_last_events_on_init")
      }, "await_visit_history_last_events_on_init")

      // Await on single process verification BEFORE starting working with the index.
      // This ensures only a single process touches the Lucene index.
      //
      // Note: Lock acquisition (~100ms) runs in parallel with the parsing/indexing above,
      // so it adds zero latency as long as the above work takes longer than lock acquisition.
      deferredSingleProcessVerification.await()

      val searchIndex = out.time({ initSearchIndex(notes) }, "init_search_index_on_init")

      chaosSnail.touchSnail(InInitializationAfterSearchIndexReadyBeforeDirectoriesMonitored)

      out.time({ markdownResolveOnInit(notes) }, "markdown_resolve_on_init")

      setupIndexUpdateListener(
        workspace.supporters.pathToNoteMap,
        searchIndex,
        IsVaultCheckerImpl(workspace),
        workspace.supporters,
        kernel.internalObjects(),
      )
    }

    // Perform clean actions after the main initialization is done.
    supervisorScope {
      launch {
        LogCleanerImpl(outFactory, system())
          .cleanLogs(
            listOf(
              kernel.homeThorgDirectory.notUnderScm.logs,
              kernel.homeThorgDirectory.notUnderScm.combinedLogs,
              workspace.directoryWorkspace.thorg.tmp.logs,
            ),
            retentionDays = 10,
          )
      }
    }
  }

  private suspend fun markdownResolveOnInit(notes: List<Note>) {
    workspace.supporters.markdownResolutionProcessor.processAddedOrModified(
      UpsertedNotes(
        notes = notes,
      ),
    )
  }

  private suspend fun initNoteIdIdx(
    notes: List<Note>,
    nameIndexUpdateResult: NameIndexUpdateResult,
  ) {
    workspace.noteIdIndex.update(
      IndexUpdateRequest(
        addedOrModifiedNotes = notes,
        deletedNoteIDs = emptyList(),
      ),
      nameIndexUpdateResult.stubChanges,
    )
  }

  private suspend fun Initializer.initNameIndex(notes: List<Note>): NameIndexUpdateResult {
    val noteNameIndex = workspace.noteNameIndex()

    val nameIndexUpdateResult: NameIndexUpdateResult =
      noteNameIndex.updateIndexWithNotes(
        addedOrModifiedNotes = notes,
      )
    // We have set the note name index on all notes, hence we can signal hierarchy is ready.
    announceHierarchyReady()

    return nameIndexUpdateResult
  }

  private suspend fun Initializer.initSearchIndex(notes: List<Note>): SearchIndex {
    check(this.singleProcessPerWorkspaceVerifier.hasVerified) {
      "We expect single process per workspace verification to have been performed before " +
        "initializing search index to avoid multiple processes touching the lucene index."
    }
    check(this.kernel.visitHistoryService.haveAllVisitEventsBeenAttemptedToReadIn) {
      "We expect visitation history events to be attempted to fully read in before indexing " +
        "search index. As in happy case we will be pulling last visited events from " +
        "visitation history service during lucene document building."
    }

    // This typically takes 1-2ms so doubtful if its worth adding async for this.
    out.time({ nukeLuceneIndex() }, "nuke_lucene_index_on_init")

    val workspace = kernel.workspace()
    workspace.getSearchIndex().initialize(notes)

    // Because SearchIndexImpl initializes synchronously, and is set to initialize on create,
    // we know that the index is ready after the `createSearchIndex` factory method returns.
    announceSearchIndexReady()
    return workspace.getSearchIndex()
  }

  private suspend fun quickParseJustRootNotes(): List<Note> {
    val rootNotes = mutableListOf<Note>()
    workspace.getVaults().forEach { vault ->
      val notes = noteShallowParserL2.shallowParse(vault, listOf(vault.rootNoteFile))

      rootNotes.addAll(notes)
    }

    return rootNotes
  }

  private suspend fun quickParseAll(): List<Note> {
    val initialNotesList = mutableListOf<Note>()
    workspace.getVaults().forEach { vault ->
      val notes = noteShallowParserL2.shallowParse(vault)

      initialNotesList.addAll(notes)
    }

    return initialNotesList
  }

  private fun nukeLuceneIndex() {
    check(this.singleProcessPerWorkspaceVerifier.hasVerified) {
      "Nuke index is only safe if there is a single process for the workspace." +
        "Otherwise we are removing the lock file."
    }

    // We delete lucene index directory so that if there were notes in workspace that
    // were deleted while thorg server is not running, they will be wiped out of the
    // lucene index. Otherwise, remnants of those notes stay in lucene index forever.
    //
    // More info in [recreate-index-on-startup](thorg://notes/bizrxk8qlzfuz0o0gl5cnp3)
    workspace.directoryWorkspace.thorg.tmp.luceneIndexDir
      .deleteRecursively()
  }

  private suspend fun setupIndexUpdateListener(
    pathToNoteMap: PathToNoteMap,
    searchIndex: SearchIndex,
    isVaultChecker: IsVaultCheckerImpl,
    workspaceSupporters: WorkspaceSupporters,
    internalObjects: InternalObjects,
  ) {
    startFileChangeListener(
      pathToNoteMap,
      searchIndex,
      isVaultChecker,
      workspaceSupporters,
      internalObjects = internalObjects,
    )

    startFileChangeEmitter()
  }

  /**
   * Creates file change listener pipeline. See more documentation at:
   * [FileChangeEventListener](thorg://notes/s3g5ywpjjmvogvv2j8k7pe8)
   *
   * We want to be really sure that we only have one instance of [FileChangeEventListener]] registered
   * with the [EventSystem], and that this updater is only registered to listen once.
   */
  private suspend fun startFileChangeListener(
    pathToNoteMap: PathToNoteMap,
    searchIndex: SearchIndex,
    isVaultChecker: IsVaultCheckerImpl,
    workspaceSupporters: WorkspaceSupporters,
    internalObjects: InternalObjects,
  ) {
    out.functionMarker("startFileChangeListener")

    val fileChangeEventShallowParser = FileChangeEventShallowParser(
      NoteShallowParserL3VaultAwareImpl(
        outFactory,
        noteShallowParserL2,
        internalObjects.byPathFind,
      ),
    )

    val descendantNotifierToReindex = DescendantNotifierToReindex(
      pathToNoteMap = pathToNoteMap,
      noteNameIndex = workspaceSupporters.noteNameIndex,
      manualFileChangesEventEmitter = internalObjects.manualFileChangesEventEmitter,
      outFactory = outFactory,
    )

    val fileChangeEventProcessorL1 =
      FileChangeEventProcessorL1(
        FileChangeEventProcessorL0(
          outFactory,
          pathToNoteMap,
          searchIndex,
          workspaceSupporters.noteNameIndex,
          workspaceSupporters.noteIdIndex,
          workspaceSupporters.markdownResolutionProcessor,
          fileChangeEventShallowParser,
          descendantNotifierToReindex,
        ),
        eventSystem = eventSystem,
        processingDecider = ProcessingDecider(isVaultChecker),
      )

    // We aren't keeping the reference to the created background co-routine. It will
    // remain alive until it is cancelled. It will communicate with listener by means
    // of the staging area.
    BackgroundFileChangeProcessorCoroutine.createStartedLooping(
      internalObjects.stagingArea,
      fileChangeEventProcessorL1,
      thorgConfigManager,
      outFactory,
      processorCoroutineScope,
      internalObjects,
    )

    eventSystem.registerToListenForEvent(
      FileChangeEventListener(
        stagingArea = internalObjects.stagingArea,
        outFactory = outFactory,
        fileChangeOutstandingEventsCounter = internalObjects.fileChangeOutstandingEventsCounter,
      ),
    )

    eventSystem.registerToListenForEvent(
      IndexChangeRequestEventListener(
        stagingArea = internalObjects.stagingArea,
        outFactory = outFactory,
        fileChangeOutstandingEventsCounter = internalObjects.fileChangeOutstandingEventsCounter,
      ),
    )

  }

  private suspend fun startFileChangeEmitter() {
    out.functionMarker("startFileChangeEmitter")

    val fileChangeEventEmitter =
      FileChangeEventEmitterFactory.createFileChangeEmitter(
        fileWatcher = fileWatcher,
        eventSystem = eventSystem,
        outFactory,
      )
    fileChangeEventEmitter.addVaults(*workspace.getVaults().toTypedArray())
    // Callback that will be used by [[com.asgard.core.file.watcher.FileWatcher]]
    val startedToWatchDirectoriesCallback =
      suspend {
        eventSystem.enqueueEventForEmission(DirectoriesAreNowBeingMonitoredEvent())

        initializationTracker.markFlagAsComplete(InitializationTracker.Flag.DIRECTORIES_ARE_MONITORED)
      }
    fileChangeEventEmitter.start(startedToWatchDirectoriesCallback)
  }

  private suspend fun announceHierarchyReady() {
    eventSystem.enqueueEventForEmission(HierarchyIsReadyEvent())
  }

  private suspend fun announceSearchIndexReady() {
    eventSystem.enqueueEventForEmission(LookupReadyEvent())
    eventSystem.enqueueEventForEmission(SearchReadyEvent())
    initializationTracker.markFlagAsComplete(InitializationTracker.Flag.SEARCH_IS_READY)
  }
}
