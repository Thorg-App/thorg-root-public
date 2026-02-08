package com.thorg.core.kernel.lifecycle.init

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.coroutines.DispatcherProvider
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.file.watcher.FileWatcherFactory
import com.asgard.core.file.watcher.RealFileWatcherFactory
import com.asgard.core.out.OutFactory
import com.asgard.core.platform.AppRuntime
import com.asgard.core.serialization.yaml.YamlMapper
import com.asgard.core.serialization.yaml.yamlMapper
import com.asgard.core.threading.extensions.namedChildScope
import com.asgard.core.threading.parallel.TimeoutProvider
import com.asgard.core.threading.scope.TopCoroutineScope
import com.asgard.core.util.time.MainStartTimeMark
import com.asgard.core.util.time.NowProvider
import com.asgard.core.util.time.TimeProvider
import com.asgard.core.util.uuidFactory
import com.thorg.core.Constants
import com.thorg.core.data.*
import com.thorg.core.data.context.ContextResolver
import com.thorg.core.data.core.MachineName
import com.thorg.core.data.core.NoteSupportProviders
import com.thorg.core.data.core.NoteSupportProvidersWithoutNameIndex
import com.thorg.core.data.core.ThorgUsername

import com.thorg.core.data.config.workspaceJsonConfig.WorkspaceConfigJson
import com.thorg.core.data.config.workspaceJsonConfig.dendronMigrator.dendronMigrator
import com.thorg.core.data.core.vault.VaultFromWorkspaceProvider
import com.thorg.core.data.core.vault.VaultManager
import com.thorg.core.data.core.vault.impl.RecentVaultsProviderImpl
import com.thorg.core.data.core.vault.impl.VaultConfigStoreImpl
import com.thorg.core.data.core.vault.impl.VaultFactoryImpl
import com.thorg.core.data.core.vault.impl.VaultIdProviderImpl
import com.thorg.core.data.core.vault.impl.VaultInitializer
import com.thorg.core.data.core.vault.impl.VaultManagerImpl
import com.thorg.core.data.core.vault.impl.VaultRegistryImpl
import com.thorg.core.data.core.vault.registration.VaultRegistrationValidator
import com.thorg.core.data.environment.directories.DirectoryWorkspace
import com.thorg.core.data.environment.directories.HomeThorgDirectory
import com.thorg.core.data.impl.*
import com.thorg.core.data.workspaceState.WorkspaceStateMarker
import com.thorg.core.graph.bundler.impl.RelationshipBundlerImpl
import com.thorg.core.graph.traverserL1.impl.TraverserL1Impl
import com.thorg.core.graph.traverserL2.impl.TraverserL2Impl
import com.thorg.core.health.DeepHealthChecker
import com.thorg.core.health.impl.DeepHealthCheckerImpl
import com.thorg.core.index.EnsureNoteIndexedLogic
import com.thorg.core.index.NoteIdIndexImpl
import com.thorg.core.index.fileChangeProcessor.FileChangeOutstandingEventsCounter
import com.thorg.core.index.fileChangeProcessor.FileChangeOutstandingEventsCounterImpl
import com.thorg.core.index.fileChangeProcessor.FileChangeStagingArea

import com.thorg.core.index.linkIndex.LinkIndex
import com.thorg.core.index.linkIndex.LinkIndexBundle
import com.thorg.core.index.linkIndex.backlink.IncomingBacklinksIndex
import com.thorg.core.index.linkIndex.outgoing.OutgoingLinksIndex
import com.thorg.core.index.linkIndex.unresolved.UnresolvedLinksIndex
import com.thorg.core.index.nameIndex.NoteNameIndex
import com.thorg.core.index.nameIndex.VaultAwareNoteNameIndex
import com.thorg.core.index.nameIndex.impl.VaultAwareNoteNameIndexImpl
import com.thorg.core.index.searchIndex.impl.AnalyzerFactory
import com.thorg.core.index.searchIndex.impl.IndexDocumentFactory
import com.thorg.core.index.searchIndex.impl.IndexSearcherFactoryImpl
import com.thorg.core.index.searchIndex.impl.IndexWriterFactory
import com.thorg.core.index.searchIndex.impl.NewNoteInSearchEligibilityChecker
import com.thorg.core.kernel.logic.noteCreation.IsNoteEligibleForCreationLogic
import com.thorg.core.index.searchIndex.impl.SearchIndexImpl
import com.thorg.core.index.searchIndex.impl.SearchRequestConverterImpl
import com.thorg.core.index.searchIndex.impl.SearchRequestProcessorImpl
import com.thorg.core.index.searchIndex.impl.queryExecutor.QueryFactoryImpl
import com.thorg.core.index.searchIndex.impl.queryExecutor.SearchQueryExecutorImpl
import com.thorg.core.kernel.internalApi.KernelInternalAPI
import com.thorg.core.kernel.ThorgKernel
import com.thorg.core.kernel.impl.KernelInternalAPIImpl
import com.thorg.core.kernel.impl.NoteInternalAPIImpl
import com.thorg.core.kernel.impl.ThorgKernelImpl
import com.thorg.core.kernel.impl.internalApi.NoteCreationAPIImpl
import com.thorg.core.kernel.impl.internalApi.SyncInternalAPIImpl
import com.thorg.core.kernel.impl.internalApi.VaultInternalAPIImpl
import com.thorg.core.kernel.impl.internalApi.vsc.ThorgMarkdownEditorModelImpl
import com.thorg.core.kernel.impl.internalApi.vsc.VSCInternalAPIImpl
import com.thorg.core.kernel.impl.internalApi.vsc.WikiLinkAutoCompleteModelImpl
import com.thorg.core.kernel.impl.internalApi.vsc.WikiLinkResolverModelImpl
import com.thorg.core.kernel.impl.vsc.MarkdownEchoCacheImpl
import com.thorg.core.kernel.internalApi.vsc.MarkdownEchoDuration
import com.thorg.core.kernel.lifecycle.init.init_tracking.InitializationTracker
import com.thorg.core.kernel.lifecycle.init.verify.singleProcess.SingleProcessPerWorkspaceVerifier
import com.thorg.core.markdown.parse.createMarkdownASTParserProvider
import com.thorg.core.markdown.resolve.MarkdownResolutionProcessor
import com.thorg.core.markdown.shallowParse.NoteShallowParserL1
import com.thorg.core.markdown.shallowParse.NoteShallowParserL2Factory
import com.thorg.core.markdown.shallowParse.RealNoteShallowParserL2Factory

import com.thorg.core.markdown.shallowParse.impl.VaultFinderImpl
import com.thorg.core.markdown.shallowParse.standard
import com.thorg.core.mutate.NoteFileWriter
import com.thorg.core.mutate.impl.ManualFileChangesEventEmitter
import com.thorg.core.search.autocomplete.AutoCompletionSearcherImpl
import com.thorg.core.mutate.impl.NoteFileWriterImpl
import com.thorg.core.mutate.impl.NoteMutatorImpl
import com.thorg.core.mutate.newNote.NewNoteFactory
import com.thorg.core.orchestration.config.ThorgConfigManager
import com.thorg.core.orchestration.events.EventListener
import com.thorg.core.orchestration.events.EventSystem
import com.thorg.core.orchestration.upToDate.FileReloadEventEnqueuerImpl
import com.thorg.core.testing.chaos.ChaosSnail
import com.thorg.core.kernel.config.MarkdownEditorConfig
import com.thorg.core.visitHistory.VisitationHistoryConfig
import com.thorg.core.visitHistory.impl.VisitHistoryServiceImpl
import com.thorg.core.visitHistory.impl.persistence.RealWriteChannel
import com.thorg.core.visitHistory.impl.persistence.VisitHistoryFileLocator
import com.thorg.core.visitHistory.impl.persistence.VisitWriteChannel
import com.thorg.core.visitHistory.impl.processing.resolved.ResolvedPendingVisitEventProcessor
import com.thorg.core.visitHistory.impl.processing.resolved.impl.sequenceBasedProcessor.SequencedResolvedPendingVisitEventProcessor
import com.thorg.core.visitHistory.impl.processing.resolved.impl.sequenceBasedProcessor.SingleIterationProcessor
import com.thorg.core.util.impl.NoteIDGeneratorImpl
import com.thorg.core.visitHistory.RecentlyCreatedNoteTracker
import com.thorg.core.visitHistory.impl.RecentlyCreatedNoteTrackerImpl
import com.thorg.core.visitHistory.impl.processing.unresolved.impl.UnresolvedPendingVisitEventProcessorImpl
import kotlinx.coroutines.CancellationException
import kotlin.time.ExperimentalTime

/**
 * Responsible for producing helping to instantiate [ThorgKernel] for a given workspace.
 *
 * For application opening sequence diagram refer to:
 * [Open App Data Flow Sequence](thorg://notes/v5ul5xsjirppn1ck0vtdbek)
 */
class ThorgKernelBuilder(
  private val directoryWorkspace: DirectoryWorkspace,
  private val thorgUsername: ThorgUsername,
  private val machineName: MachineName,
  private val mainStartTimeMark: MainStartTimeMark,
  private val thorgConfigManager: ThorgConfigManager,
  private val outFactory: OutFactory,
  private val appRuntime: AppRuntime,
  private val homeThorgDirectory: HomeThorgDirectory,
  private val topCoroutineScope: TopCoroutineScope,
  private val eventSystem: EventSystem,
  private val eventListeners: List<EventListener> = listOf(),
  private val waitForInitialization: Boolean = Constants.Kernel.DEFAULT_WAIT_FOR_INITIALIZATION,
  private val yamlMapper: YamlMapper = yamlMapper(),
  private val noteShallowParserL2Factory: NoteShallowParserL2Factory = RealNoteShallowParserL2Factory(),
  private val chaosSnail: ChaosSnail = ChaosSnail.standardNoOpSnail(),
  private val timeProvider: TimeProvider,
  private val fileWatcherFactory: FileWatcherFactory = RealFileWatcherFactory(),
  private val dispatcherProvider: DispatcherProvider,
  private val visitationHistoryConfig: VisitationHistoryConfig,
  private val singleProcessPerWorkspaceVerifier: SingleProcessPerWorkspaceVerifier,
  private val markdownEditorConfig: MarkdownEditorConfig = MarkdownEditorConfig(),
  private val recentlyCreatedNoteTracker: RecentlyCreatedNoteTracker = RecentlyCreatedNoteTrackerImpl.create(),
) {
  private val out = outFactory.getOutForClass(ThorgKernelBuilder::class)

  /**
   * Note: this function will *not* create the provided `workspaceDir` if it does not exist.
   */
  @OptIn(ExperimentalTime::class)
  suspend fun build(): ThorgKernel {
    val clock = OutFactory.REAL_CLOCK
    val timeoutProvider = TimeoutProvider()

    val pathToNoteMap = PathToNoteMapImpl()
    // EventSystem is now injected via constructor rather than created here
    // This allows it to be available earlier in the initialization sequence

    // Vault management setup
    val vaultFactory = VaultFactoryImpl(outFactory)
    val vaultRegistry = VaultRegistryImpl()
    val workspaceConfigFile = directoryWorkspace.thorg.dataDir.resolve("workspace_config.json")
    val workspaceConfigJson = WorkspaceConfigJson(workspaceConfigFile.path)
    val vaultConfigStore = VaultConfigStoreImpl(
      workspaceConfigJson,
      configFileExists = { workspaceConfigFile.exists() },
    )

    val vaultInitializer = VaultInitializer(
      workspaceDir = directoryWorkspace,
      vaultRegistry = vaultRegistry,
      vaultConfigStore = vaultConfigStore,
      vaultFactory = vaultFactory,
      outFactory = outFactory,
      yamlMapper = yamlMapper,
      dendronMigrator = dendronMigrator(outFactory),
      workspaceConfigJson = workspaceConfigJson,
    )

    val vaultManager: VaultManager = VaultManagerImpl(
      vaultRegistry = vaultRegistry,
      vaultConfigStore = vaultConfigStore,
      vaultFactory = vaultFactory,
      workspaceDir = directoryWorkspace,
      outFactory = outFactory,
    )

    out.info(
      "Instantiating unparsed workspace",
      Val(
        directoryWorkspace,
        ValType.DIRECTORY,
        "Workspace directory",
      ),
    )

    val noteIdIndex = NoteIdIndexImpl()
    val initialVaults = vaultInitializer.initialize()
    val noteFileWriter: NoteFileWriter = NoteFileWriterImpl()
    val contextResolver = ContextResolver.standard(outFactory)
    val linkIndexBundle =
      LinkIndexBundle(
        OutgoingLinksIndex.standard(noteIdIndex, outFactory),
        IncomingBacklinksIndex.standard(noteIdIndex, outFactory),
        UnresolvedLinksIndex.standard(),
      )
    val linkIndex = LinkIndex.standard(linkIndexBundle, outFactory)
    val vaultIdProvider = VaultIdProviderImpl(pathToNoteMap)
    val visitHistoryFileLocator =
      VisitHistoryFileLocator(
        this.homeThorgDirectory,
        vaultIdProvider,
        thorgUsername,
        machineName,
        outFactory,
      )
    val visitWriteChannel = VisitWriteChannel(outFactory)
    val fileReloadEventEnqueuer =
      FileReloadEventEnqueuerImpl(
        eventEmitter = eventSystem,
        outFactory = outFactory,
      )
    val ensureNoteIndexedLogic =
      EnsureNoteIndexedLogic(
        pathToNoteMap = pathToNoteMap,
        eventSystem = eventSystem,
        outFactory = outFactory,
      )

    val nowProvider = NowProvider.default()

    val singleIterationProcessor =
      SingleIterationProcessor(
        nowProvider = nowProvider,
        visitationHistoryConfig = visitationHistoryConfig,
        writeEventsChannel = RealWriteChannel(visitWriteChannel),
        eventEmitter = eventSystem,
        outFactory = outFactory,
      )

    val resolvedPendingVisitEventProcessor: ResolvedPendingVisitEventProcessor =
      SequencedResolvedPendingVisitEventProcessor(
        singleIterationProcessor = singleIterationProcessor,
        writeEventsChannel = visitWriteChannel,
        outFactory = outFactory,
        coroutineScope = topCoroutineScope.namedChildScope("visit-event-processor"),
      )

    val unresolvedVisitEventScheduler =
      UnresolvedPendingVisitEventProcessorImpl(
        topCoroutineScope,
        fileReloadEventEnqueuer,
        ensureNoteIndexedLogic,
        resolvedPendingVisitEventProcessor,
        pathToNoteMap,
        visitationHistoryConfig,
        recentlyCreatedNoteTracker,
        outFactory,
      )

    val visitHistoryService =
      VisitHistoryServiceImpl(
        topCoroutineScope,
        visitHistoryFileLocator,
        visitationHistoryConfig,
        unresolvedVisitEventScheduler,
        visitWriteChannel,
        resolvedPendingVisitEventProcessor,
        outFactory,
        timeProvider,
        noteIdIndex,
        eventEmitter = eventSystem,
      )

    val deepHealthChecker: DeepHealthChecker =
      DeepHealthCheckerImpl(
        fileWatcherFactory = fileWatcherFactory,
        tmpDirectory = directoryWorkspace.thorg.tmp,
        uuidFactory = uuidFactory(),
        outFactory = outFactory,
        dispatcherProvider = dispatcherProvider,
        appRuntime = appRuntime,
      )

    val noteSupportProvidersWithoutNameIndex =
      NoteSupportProvidersWithoutNameIndex(
        contextResolver = contextResolver,
        linkIndex = linkIndex,
        visitHistoryCacheReader = visitHistoryService,
      )
    val noteNameIndex =
      NoteNameIndex.standard(
        outFactory,
        noteSupportProvidersWithoutNameIndex,
      )
    val noteSupportProviders =
      NoteSupportProviders.create(
        noteNameIndex,
        noteSupportProvidersWithoutNameIndex,
      )
    val newNoteFactory: NewNoteFactory =
      NewNoteFactory.standard(
        outFactory,
        yamlMapper,
        noteFileWriter,
        noteSupportProviders,
        recentlyCreatedNoteTracker,
      )
    val manualFileChangesEventEmitter = ManualFileChangesEventEmitter(eventSystem)
    val noteMutator =
      NoteMutatorImpl(
        newNoteFactory,
        noteFileWriter,
        manualFileChangesEventEmitter,
        outFactory
      )
    val vaultAwareNoteNameIndex =
      VaultAwareNoteNameIndexImpl(
        noteNameIndex,
      )
    val traverserL1 =
      TraverserL1Impl(
        outFactory,
        noteIdIndex,
      )
    val relationshipBundler = RelationshipBundlerImpl()
    val traverserL2 =
      TraverserL2Impl(
        traverserL1,
        relationshipBundler,
      )

    val noteEligibilityLogic = IsNoteEligibleForCreationLogic(noteNameIndex)

    val newNoteInSearchEligibilityChecker =
      NewNoteInSearchEligibilityChecker(
        noteEligibilityLogic,
      )

    val searchIndex =
      SearchIndexImpl(
        directoryWorkspace.thorg.tmp.luceneIndexDir,
        IndexWriterFactory.getInstance(),
        IndexDocumentFactory(thorgConfigManager, noteNameIndex, outFactory),
        IndexSearcherFactoryImpl(outFactory),
        QueryFactoryImpl(
          AnalyzerFactory
            .getInstance(),
          thorgConfigManager.indexConfig().searchBoostConfig,
        ),
        noteIdIndex,
        newNoteInSearchEligibilityChecker,
        outFactory,
      )

    val searchRequestProcessor = SearchRequestProcessorImpl(searchIndex, outFactory)
    val searchRequestConverter = SearchRequestConverterImpl(outFactory)
    val autoCompletionSearcher = AutoCompletionSearcherImpl(
      searchIndex = searchIndex,
      searchRequestConverter = searchRequestConverter,
      searchBoostConfig = thorgConfigManager.indexConfig().searchBoostConfig,
      defaultVisitedDateSortThreshold = SearchQueryExecutorImpl.DEFAULT_VISIT_DATE_SIMILARITY_THRESHOLD,
      outFactory = outFactory,
    )

    val workspace =
      WorkspaceImpl(
        directoryWorkspace,
        searchIndex,
        searchRequestProcessor,
        WorkspaceStateCalculatorImpl.create(WorkspaceStateMarker.NoNotesAreParsed, eventSystem, outFactory),
        vaultManager,
        noteNameIndex,
        noteMutator,
        outFactory,
        noteIdIndex = noteIdIndex,
        traverserL1 = traverserL1,
        traverserL2 = traverserL2,
        supporters =
          WorkspaceSupporters(
            noteNameIndex = noteNameIndex,
            contextResolver = contextResolver,
            pathToNoteMap = pathToNoteMap,
            linkIndex = linkIndex,
            markdownResolutionProcessor(
              linkIndexBundle,
              vaultAwareNoteNameIndex,
              noteNameIndex,
            ),
            noteIdIndex = noteIdIndex,
            vaultIdProvider = vaultIdProvider,
          ),
        scope = topCoroutineScope,
      )

    val recentVaultsProvider =
      RecentVaultsProviderImpl(
        searchIndex = searchIndex,
        visitHistoryService = visitHistoryService,
        noteIdIndex = noteIdIndex,
        vaultGetter = VaultFromWorkspaceProvider(workspace),
      )

    out.info(
      "Instantiated unparsed workspace",
      Val(initialVaults.size, ValType.NUMBER_OF_VAULTS),
      Val(directoryWorkspace, ValType.DIRECTORY, "Workspace directory"),
    )
    val instantionUnparsedResult =
      InstantiatedUnparsedWorkspaceResult(
        workspace,
        noteSupportProviders,
        manualFileChangesEventEmitter,
      )

    val fileChangeOutstandingEventsCounter: FileChangeOutstandingEventsCounter = FileChangeOutstandingEventsCounterImpl()

    val noteShallowParser =
      noteShallowParserL2Factory.getNoteShallowParserL2(
        outFactory,
        instantionUnparsedResult.noteSupportProviders,
        NoteShallowParserL1.standard(yamlMapper),
      )

    val search =
      InternalSearchObjects(
        newNoteInSearchEligibilityChecker,
      )

    val mutation =
      InternalMutationObjects(
        noteMutator,
        manualFileChangesEventEmitter
      )

    val internalByPathFindObjects =
      InternalByPathFindObjects(
        vaultFinder =
          VaultFinderImpl(
            vaultGetter = vaultManager,
          ),
      )

    val vaultRegistrationValidator = VaultRegistrationValidator(yamlMapper)

    val vaultInternalApi = VaultInternalAPIImpl(
      vaultManager = vaultManager,
      validator = vaultRegistrationValidator,
      noteIdGenerator = NoteIDGeneratorImpl(),
      nowProvider = nowProvider,
      yamlMapper = yamlMapper,
      recentVaultsProvider = recentVaultsProvider,
      directoryWorkspace = directoryWorkspace,
      eventEmitter = eventSystem,
      pathToNoteMap = pathToNoteMap,
      visitHistoryService = visitHistoryService,
      outFactory = outFactory,
    )

    val syncInternalApi = SyncInternalAPIImpl(eventSystem)

    val markdownEchoCache = MarkdownEchoCacheImpl(MarkdownEchoDuration.DEFAULT)
    val thorgMarkdownEditorModel = ThorgMarkdownEditorModelImpl(
      echoCache = markdownEchoCache,
      vaultRegistry = vaultRegistry,
      eventEmitter = eventSystem,
      manualFileChangesEventEmitter = manualFileChangesEventEmitter,
      outFactory = outFactory,
      config = markdownEditorConfig,
    )
    val wikiLinkAutoCompleteModel = WikiLinkAutoCompleteModelImpl(
      autoCompletionSearcher = autoCompletionSearcher,
    )
    val wikiLinkResolverModel = WikiLinkResolverModelImpl(
      noteNameIndex = noteNameIndex,
    )
    val vscInternalApi = VSCInternalAPIImpl(
      activeMarkdownEditor = thorgMarkdownEditorModel,
      wikiLinkAutoComplete = wikiLinkAutoCompleteModel,
      wikiLinkResolver = wikiLinkResolverModel,
    )

    val kernelInternalApi: KernelInternalAPI =
      KernelInternalAPIImpl(
        NoteInternalAPIImpl(
          NoteCreationAPIImpl(
            mutation,
            internalByPathFindObjects,
            recentVaultsProvider,
            noteNameIndex,
            noteEligibilityLogic,
          ),
        ),
        vaultInternalApi,
        syncInternalApi,
        vscInternalApi,
      )

    /**
     * Creation of [InternalObjects](thorg://notes/pdmc2bruql002a8yp6jwab9)
     * @AnchorPoint("anchor_point.9wJ0WOhEH6IokJ6V4v8ILBZa.E")
     * */
    val internalObjects =
      InternalObjects(
        thorgUsername,
        search,
        InternalIndexObjects(
          noteIdIndex,
          pathToNoteMap
        ),
        mutation,
        internalByPathFindObjects,
        machineName,
        topCoroutineScope,
        instantionUnparsedResult.manualFileChangesEventEmitter,
        noteNameIndex = noteNameIndex,
        incomingBacklinksIndex = linkIndexBundle.incomingBacklinksIndex,
        outgoingLinksIndex = linkIndexBundle.outgoingLinksIndex,
        unresolvedLinksIndex = linkIndexBundle.unresolvedLinksIndex,
        fileChangeOutstandingEventsCounter = fileChangeOutstandingEventsCounter,
        chaosSnail = chaosSnail,
        stagingArea =
          FileChangeStagingArea.standard(
            outFactory,
            fileChangeOutstandingEventsCounter,
          ),
        eventSystem = eventSystem,
        noteShallowParserL2 = noteShallowParser,
        visitHistoryFileLocator = visitHistoryFileLocator,
        vaultIdProvider = vaultIdProvider,
        ensureNoteIndexedLogic = ensureNoteIndexedLogic,
        dir =
          InternalDirectories(
            luceneIndex = directoryWorkspace.thorg.tmp.luceneIndexDir,
          ),
        singleProcessPerWorkspaceVerifier = this.singleProcessPerWorkspaceVerifier,
      )

    val kernel =
      ThorgKernelImpl(
        mainStartTimeMark = mainStartTimeMark,
        searchIndex,
        api = kernelInternalApi,
        outFactory = outFactory,
        thorgConfigManager = thorgConfigManager,
        vaultManager = vaultManager,
        noteShallowParserL2 = noteShallowParser,
        eventSystem = eventSystem,
        fileWatcher = fileWatcherFactory.newFileWatcher(outFactory, dispatcherProvider, appRuntime),
        initializationTracker = InitializationTracker.create(outFactory),
        processorCoroutineScope = topCoroutineScope,
        workspace = instantionUnparsedResult.workspace,
        chaosSnail = chaosSnail,
        internalObjects = internalObjects,
        visitHistoryService = visitHistoryService,
        deepHealthChecker = deepHealthChecker,
        homeThorgDirectory = homeThorgDirectory,
        ensureNoteIndexedLogic = ensureNoteIndexedLogic,
      )

    // Register the event listeners BEFORE starting the kernel.
    eventListeners.forEach { kernel.registerEventListener(it) }

    startKernelAtRequestedWorkspace(
      kernel,
      directoryWorkspace,
      waitForInitialization,
    )

    return kernel
  }

  /**
   * Note: Will create the provided `indexDir` if it does not exist.
   */
  private suspend fun startKernelAtRequestedWorkspace(
    kernel: ThorgKernelImpl,
    workspaceDir: DirectoryWorkspace,
    waitForInitialization: Boolean,
  ) {
    try {
      out.info(
        "Starting kernel for workspace",
        Val(workspaceDir, ValType.DIRECTORY),
      )

      startKernelForWorkspace(
        kernel,
        waitForInitialization,
      )
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      if (appRuntime == AppRuntime.JVM_NON_MOBILE) {
        // Make sure we log the error for visibility.
        // Not sure yet whether all the co-routine failures will be caught.
        out.error("startKernelAtRequestedWorkspace co-routine failed", Val(e))

        // If we aren't running on the mobile we aren't expecting to allow
        // swallow of exception at initialization.
        throw e
      }

      // TODO For demo, React Native passes an invalid workspace path to the startupKernel api.
      // Once we have a real workspace path, we don't expect to hit this exception path.
      out.error("CATCHING EXCEPTION TO AVOID APP CRASH", Val(e))
    }
  }

  /**
   * Start the kernel for a given workspace.
   *
   * @package waitForInitialization if true, will wait for initialization to complete.
   * */
  @AnchorPoint("anchor_point.0bTjBx7g1XZKuCNjnew0DGSU")
  suspend fun startKernelForWorkspace(
    kernel: ThorgKernelImpl,
    waitForInitialization: Boolean,
  ): Workspace {
    kernel.registerTimerUntilSearchEvent()

    Initializer(
      outFactory,
      mainStartTimeMark,
      kernel,
      kernel.thorgConfigManager,
      kernel.workspace,
      kernel.eventSystem,
      kernel.noteShallowParserL2,
      kernel.fileWatcher,
      kernel.initializationTracker,
      kernel.processorCoroutineScope,
      kernel.chaosSnail,
      singleProcessPerWorkspaceVerifier,
    ).kickOffInitialBackgroundParsing()

    if (waitForInitialization) {
      out.info("Wait for initialization flag is set to true.")

      kernel.waitForInitializationToComplete()
    }

    return kernel.workspace
  }

  private fun markdownResolutionProcessor(
    linkIndexBundle: LinkIndexBundle,
    vaultAwareNoteNameIndex: VaultAwareNoteNameIndex,
    noteNameIndex: NoteNameIndex,
  ): MarkdownResolutionProcessor {
    val markdownASTParser =
      createMarkdownASTParserProvider(outFactory).getMarkdownASTParser(
        wikiLinkStyle = thorgConfigManager.markdownConfig().wikiLinkStyle,
      )

    return MarkdownResolutionProcessor.standard(
      markdownASTParser,
      thorgConfigManager,
      linkIndexBundle,
      vaultAwareNoteNameIndex,
      noteNameIndex,
      chaosSnail,
      outFactory,
    )
  }
}

data class InstantiatedUnparsedWorkspaceResult(
  val workspace: Workspace,
  val noteSupportProviders: NoteSupportProviders,
  val manualFileChangesEventEmitter: ManualFileChangesEventEmitter,
)
