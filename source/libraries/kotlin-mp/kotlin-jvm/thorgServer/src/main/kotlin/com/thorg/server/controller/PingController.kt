package com.thorg.server.controller

import com.asgard.core.out.OutFactory
import com.asgard.core.platform.pidGetter
import com.thorg.core.data.Workspace
import com.thorg.core.data.workspaceState.WorkspaceStateMarker
import com.thorg.core.kernel.ThorgKernel
import com.thorg.core.kernel.lifecycle.init.init_tracking.InitializationTracker
import com.thorg.server.context.withRequestContext
import com.thorg.server.controller.PingResponse.Companion.forWorkspace
import com.thorg.server.util.version.ThorgServerVersionGetter
import io.micronaut.http.MediaType
import io.micronaut.http.annotation.Controller
import io.micronaut.http.annotation.Get
import io.micronaut.serde.annotation.Serdeable

@Controller("/ping")
class PingController(
  private val thorgKernel: ThorgKernel,
  private val versionGetter: ThorgServerVersionGetter,
  outFactory: OutFactory,
) {
  private val out = outFactory.getOutForClass(PingController::class)
  private val pidGetter = pidGetter()

  @Get(produces = [MediaType.APPLICATION_JSON])
  suspend fun index(): PingResponse =
    withRequestContext(out) {
      forWorkspace(
        this.thorgKernel.workspace(),
        this.thorgKernel.initializationTracker,
        versionGetter.getVersion(),
        pidGetter.getPID(),
      )
    }
}

@Serdeable
data class PingResponse(
  val status: String,
  val workspacePath: String,
  val achievedStates: List<WorkspaceStateMarker>,
  /** Is ready for visual studio code plugin. */
  val isReadyForVSC: Boolean,
  val serverVersion: String,
  val pid: Long,
) {
  companion object {
    suspend fun forWorkspace(
      workspace: Workspace,
      initializationTracker: InitializationTracker,
      serverVersion: String,
      pid: Long,
    ): PingResponse {
      val achievedStates =
        workspace
          .achievedStates()
          .markers
          .toList()
      val initError = initializationTracker.getInitializationError()

      return PingResponse(
        status = if (initError != null) "error" else "healthy",
        workspacePath = workspace.directoryWorkspace.path.absoluteNormalizedPathStr,
        achievedStates = achievedStates,
        isReadyForVSC =
          initError == null &&
            achievedStates.contains(WorkspaceStateMarker.SearchIsReady) &&
            achievedStates.contains(WorkspaceStateMarker.DirectoriesAreBeingMonitored),
        serverVersion = serverVersion,
        pid = pid,
      )
    }
  }
}
