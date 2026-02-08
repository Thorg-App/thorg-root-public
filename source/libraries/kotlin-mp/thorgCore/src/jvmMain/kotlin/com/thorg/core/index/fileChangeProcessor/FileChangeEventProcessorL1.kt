package com.thorg.core.index.fileChangeProcessor

import com.asgard.core.annotation.AnchorPoint
import com.thorg.core.index.fileChangeProcessor.data.StagedResult
import com.thorg.core.orchestration.events.EventSystem
import com.thorg.core.orchestration.events.data.StagedEntryProcessedEvent
import com.thorg.core.orchestration.events.data.ProcessingType

/**
 * [FileChangeEventProcessorL1](thorg://notes/xbt2m5pm24pmsx6ybly76wb)
 *
 * Responsible for splitting events and emitting that we processed events.
 * */
@AnchorPoint("anchor_point.Bnovbj3DQjBv3fVszLFl6Pwk.E")
class FileChangeEventProcessorL1(
  private val fileChangeEventProcessorL0: FileChangeEventProcessorL0,
  private val eventSystem: EventSystem,
  private val processingDecider: ProcessingDecider,
) {
  suspend fun process(result: StagedResult) {
    val splitByWhetherToProcess = processingDecider.splitByWhetherWeWillProcessOrNot(result)

    eventSystem.enqueueEventForEmission(
      fileChangeEventProcessorL0.processThatWeCareAbout(splitByWhetherToProcess.toProcess)
    )

    sendEventThatWeIgnored(splitByWhetherToProcess.toIgnoreDueToBeingOutOfVault)
  }

  private suspend fun sendEventThatWeIgnored(toIgnoreDueToBeingOutOfVault: StagedResult) {
    val toSendEvents =
      toIgnoreDueToBeingOutOfVault.all().map { stagedEntry ->
        StagedEntryProcessedEvent(
          processed = stagedEntry,
          processingType = ProcessingType.NO_OP_DEEMED_AS_NOT_IN_A_VAULT,
        )
      }

    eventSystem.enqueueEventForEmission(toSendEvents)
  }

}
