package com.thorg.core.kernel.impl

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.file.watcher.FileWatcher
import com.asgard.core.lifecycle.impl.CloseUtil
import com.asgard.core.out.Out
import com.asgard.core.out.OutFactory
import com.asgard.core.util.time.MainStartTimeMark
import com.thorg.core.data.InternalObjects
import com.thorg.core.data.Workspace
import com.thorg.core.data.core.Note
import com.thorg.core.data.core.vault.VaultManager
import com.thorg.core.data.environment.directories.HomeThorgDirectory
import com.thorg.core.data.workspaceState.WorkspaceStateMarker
import com.thorg.core.exception.NoteCouldNotBeIndexedException
import com.thorg.core.health.DeepHealthChecker
import com.thorg.core.index.EnsureNoteIndexedLogic
import com.thorg.core.index.FileIndexingResult

import com.thorg.core.index.searchIndex.SearchIndex
import com.thorg.core.kernel.internalApi.KernelInternalAPI
import com.thorg.core.kernel.ThorgKernel
import com.thorg.core.kernel.lifecycle.init.init_tracking.InitializationTracker
import com.thorg.core.kernel.lifecycle.init.timing.TimerUntilReceiveEventType
import com.thorg.core.markdown.shallowParse.NoteShallowParserL2
import com.thorg.core.mutate.NoteMutator
import com.thorg.core.orchestration.config.ThorgConfigManager
import com.thorg.core.orchestration.events.EventListener
import com.thorg.core.orchestration.events.EventSystem
import com.thorg.core.orchestration.events.EventType
import com.thorg.core.orchestration.events.data.Event
import com.thorg.core.testing.chaos.ChaosSnail
import com.thorg.core.util.dev.DebugDumpableCollector
import com.thorg.core.visitHistory.VisitHistoryService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancel
import kotlin.time.Duration

@AnchorPoint("anchor_point.Kr2ntV5wwJl4SKfJo8RsU5XW")
class ThorgKernelImpl(
  val mainStartTimeMark: MainStartTimeMark,
  val searchIndex: SearchIndex,
  override val api: KernelInternalAPI,
  /**
   * ### Ownership
   * Thorg Kernel is NOT responsible for shutting down OutFactory.
   * Because the process that spawned thorg kernel could very well want to
   * log some things on shutdown AFTER thorg kernel is closed.
   * */
  override val outFactory: OutFactory,
  val thorgConfigManager: ThorgConfigManager,
  val vaultManager: VaultManager,
  val noteShallowParserL2: NoteShallowParserL2,
  val eventSystem: EventSystem,
  val fileWatcher: FileWatcher,
  override val initializationTracker: InitializationTracker,
  val processorCoroutineScope: CoroutineScope,
  val workspace: Workspace,
  val chaosSnail: ChaosSnail,
  val internalObjects: InternalObjects,
  override val visitHistoryService: VisitHistoryService,
  override val deepHealthChecker: DeepHealthChecker,
  override val homeThorgDirectory: HomeThorgDirectory,
  private val ensureNoteIndexedLogic: EnsureNoteIndexedLogic,
) : ThorgKernel {
  private val out: Out = outFactory.getOutForClass(ThorgKernelImpl::class)

  suspend fun registerTimerUntilSearchEvent() {
    eventSystem.registerToListenForEvent(
      TimerUntilReceiveEventType(
        "Time passed from start of main() till search is ready.",
        EventType.SearchReady,
        eventSystem,
        mainStartTimeMark,
        outFactory,
      ),
    )
  }

  override suspend fun waitForInitializationToComplete() {
    initializationTracker.waitForInitializationFlags()
  }

  override fun workspace(): Workspace = workspace

  override fun configManager(): ThorgConfigManager = thorgConfigManager

  override suspend fun doesWorkspaceStateEncompass(workspaceStateMarker: WorkspaceStateMarker): Boolean =
    workspace.doesEncompassState(workspaceStateMarker)

  override suspend fun registerEventListener(eventListener: EventListener) {
    eventSystem.registerToListenForEvent(eventListener)
  }

  override suspend fun unregisterEventListener(eventListener: EventListener) {
    eventSystem.unregisterEventListener(eventListener)
  }

  override suspend fun emitEvent(event: Event) {
    eventSystem.enqueueEventForEmission(event)
  }

  override suspend fun awaitZeroOutstandingEventsNoMinDelay(timeout: Duration) {
    out.debugWithoutValues("BEGIN/awaitZeroOutstandingEventsNoMinDelay")

    eventSystem.awaitZeroOutstandingEventsNoMinDelay(timeout)

    out.debugWithoutValues("END/awaitZeroOutstandingEventsNoMinDelay")
  }

  override fun internalObjects(): InternalObjects = internalObjects

  override val noteMutator: NoteMutator = workspace.noteMutator

  override suspend fun getOrIndexNote(filePath: String): Note =
    when (val result = ensureNoteIndexedLogic.getOrIndex(filePath)) {
      is FileIndexingResult.Indexed -> {
        result.note
      }

      is FileIndexingResult.NotMarkdown -> {
        throw NoteCouldNotBeIndexedException(
          "File is not a markdown file",
          filePath,
        )
      }

      is FileIndexingResult.NotInVault -> {
        throw IllegalArgumentException("File is not in a vault: $filePath")
      }

      is FileIndexingResult.ParseFailed -> {
        throw NoteCouldNotBeIndexedException(
          "Note could not be parsed. Check kernel logs for specific parse errors.",
          filePath,
        )
      }

      is FileIndexingResult.FileNotFound -> {
        throw IllegalArgumentException("File not found at path: $filePath")
      }
    }

  override suspend fun close() {
    out.info("closing_thorg_kernel")

    val closeUtil = CloseUtil(outFactory, this::class)

    // EventSystem is now closed at the PreMicronautStartupData level in ShutdownCleanupListener
    // since it was created earlier and needs to be available for early components
    closeUtil.closeIfErrorLogDontThrow(fileWatcher)
    closeUtil.closeIfErrorLogDontThrow(visitHistoryService)

    // While for smaller jobs cancelling the entire scope is not idiomatic. Here we are shutting
    // down the kernel. Hence, it makes sense to cancel the entire scope.
    closeUtil.executeLogIfErrorDontThrow {
      processorCoroutineScope.cancel()
    }

    closeUtil.closeIfErrorLogDontThrow(searchIndex)
  }

  override suspend fun dumpDebugStateAsJson(): String {
    val collector = DebugDumpableCollector()

    collector.add("workspace", workspace)

    return collector.dumpDebugStateAsJson()
  }
}
