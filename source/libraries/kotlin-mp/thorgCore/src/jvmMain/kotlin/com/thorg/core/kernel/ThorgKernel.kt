package com.thorg.core.kernel

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.lifecycle.AsgardCloseable
import com.asgard.core.out.OutFactory
import com.asgard.core.serialization.AsgardDebugStateDumpable
import com.thorg.core.data.InternalObjects
import com.thorg.core.data.Workspace
import com.thorg.core.data.core.Note
import com.thorg.core.data.core.Vault
import com.thorg.core.data.environment.directories.HomeThorgDirectory
import com.thorg.core.data.workspaceState.AchievedWorkspaceStates
import com.thorg.core.data.workspaceState.WorkspaceStateMarker
import com.thorg.core.health.DeepHealthChecker
import com.thorg.core.kernel.internalApi.KernelInternalAPI
import com.thorg.core.kernel.lifecycle.init.init_tracking.InitializationTracker
import com.thorg.core.mutate.NoteMutator
import com.thorg.core.orchestration.config.ThorgConfigManager
import com.thorg.core.orchestration.events.EventListener
import com.thorg.core.orchestration.events.data.Event
import com.thorg.core.visitHistory.VisitHistoryService
import kotlin.time.Duration

/** Top level kotlin interface.
 *
 * [ThorgKernel Note](thorg://notes/htpt7vi392n95mki1z4gz7l)
 *
 * For startup diagram refer to:
 * [[tm.diagram.open-app-data-flow-sequence]]/v5ul5xsjirppn1ck0vtdbek
 *
 * */
@AnchorPoint("anchor_point.IvsYiVVSp2dbBcnYrytfjVuS")
interface ThorgKernel :
  AsgardCloseable,
  AsgardDebugStateDumpable {
  val api: KernelInternalAPI

  /** Waits for initialization to complete for core functionality of ThorgKernel.
   *
   *  Note some of the functionality will be available prior to this method finishing. Hence,
   *  we don't have to wait for full initialization completion prior to providing partial
   *  functionality to the user.
   *
   *  Here is potential sequence of events [Open App Data Flow Sequence](thorg://notes/v5ul5xsjirppn1ck0vtdbek)
   *  (Note this diagram could very well be out of date, but it gives an idea of how events can be sequenced).
   *  Look at [[com.thorg.core.orchestration.events.EventSystem]] for more details on events.
   *  */
  suspend fun waitForInitializationToComplete()

  /**
   * Current workspace of the application.
   * */
  fun workspace(): Workspace

  fun configManager(): ThorgConfigManager

  suspend fun doesWorkspaceStateEncompass(workspaceStateMarker: WorkspaceStateMarker): Boolean

  /** Register event listener to be notified for the corresponding event type.
   *
   *  Is expected to deduplicate registration of the same EventListener intance. */
  suspend fun registerEventListener(eventListener: EventListener)

  suspend fun unregisterEventListener(eventListener: EventListener)

  /**
   * Generate an event within the event system for this app. The app instance is responsible for notifying
   * listeners of the event.
   */
  suspend fun emitEvent(event: Event)

  /**
   * Await when all the events have settled.
   *
   * NOTE: Be careful of this method, as it does NOT add any minimum delays for file modification
   * propagation prior to awaiting for settlement. See
   * [Modify Events take time to reach EventSystem](thorg://notes/oupaxlyt0va98romyo9vfcf)
   *  */
  suspend fun awaitZeroOutstandingEventsNoMinDelay(timeout: Duration)

  suspend fun achievedStates(): AchievedWorkspaceStates = workspace().achievedStates()

  suspend fun notes(): List<Note> = this.workspace().notes()

  suspend fun vaults(): List<Vault> = this.workspace().getVaults()

  /**
   * See [com.thorg.core.index.EnsureNoteIndexedLogic.getOrIndex] for details.
   */
  suspend fun getOrIndexNote(filePath: String): Note

  /**
   * Main use case is to allow calling some of the internals during testing,
   *
   *  This is not meant to be called in production pathways.
   *  */
  fun internalObjects(): InternalObjects

  val noteMutator: NoteMutator

  /** [Visit History](thorg://notes/8ibs0piy6rnlh33tewcgoby) */
  val visitHistoryService: VisitHistoryService

  /**
   * Deep health checker for infrastructure validation.
   *
   * Provides diagnostic health checks that exercise actual infrastructure
   * components (file watchers, indexes, etc.) to verify they're functioning.
   *
   * [Deep Health Checks](thorg://notes/TODO)
   */
  val deepHealthChecker: DeepHealthChecker

  val outFactory: OutFactory

  val homeThorgDirectory: HomeThorgDirectory

  /** The initialization tracker for checking initialization status/errors. */
  val initializationTracker: InitializationTracker
}
