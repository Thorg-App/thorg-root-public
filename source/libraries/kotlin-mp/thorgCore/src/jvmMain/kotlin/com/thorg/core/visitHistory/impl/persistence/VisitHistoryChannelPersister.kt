package com.thorg.core.visitHistory.impl.persistence

import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.out.OutFactory
import com.asgard.core.retry.RetryableOperation
import com.asgard.core.util.time.TimeProvider
import com.thorg.core.Constants
import com.thorg.core.visitHistory.data.VisitPairWriteRequest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Responsible for reading from the [writeEventChannel] and persisting the
 * visit pairs to file using the [persistenceLayer] backer.
 *
 * Starts on initialization. */
class VisitHistoryChannelPersister private constructor(
  coroutineScope: CoroutineScope,
  outFactory: OutFactory,
  private val writeEventChannel: VisitWriteChannel,
  private val timeProvider: TimeProvider,
  private val persistenceLayer: VisitHistoryPersistenceLayer,
) {
  private val out = outFactory.getOutForClass(VisitHistoryChannelPersister::class)

  companion object {
    fun initAndStartChannelConsumption(
      coroutineScope: CoroutineScope,
      outFactory: OutFactory,
      writeEventChannel: VisitWriteChannel,
      timeProvider: TimeProvider,
      persistenceLayer: VisitHistoryPersistenceLayer,
    ): VisitHistoryChannelPersister =
      VisitHistoryChannelPersister(
        coroutineScope,
        outFactory,
        writeEventChannel,
        timeProvider,
        persistenceLayer,
      )
  }

  init {
    val requestValType = ValType.OBJ_USER_SPECIFIC
    val operation = constructProcessOperation(requestValType)

    coroutineScope.launch {
      writeEventChannel.startConsumingEventsBlocking(
        process = operation::execute,
        onProcessFailure = { request, exc ->
          out.error(
            "Failure to write visit pair.",
            Val(request, requestValType),
            Val(exc),
          )
        },
      )
    }
  }

  /**
   * There could be some file system hiccups that can go away within a short period of time,
   * Hence, we add a single retry if there are failures on write. Additionally, if we do
   * end up appending visit history line twice we should be able to process duplicates on
   * read during parsing. */
  private fun constructProcessOperation(requestValType: ValType): RetryableOperation<VisitPairWriteRequest> =
    RetryableOperation(
      operation = { request ->
        persistenceLayer.persistVisitPair(request)
      },
      out = out,
      operationName = "record-visit-pair",
      inputValType = requestValType,
      retryDelayMs = Constants.VisitHistory.DELAY_ON_WRITE_RETRY_MILLIS,
      timeProvider = timeProvider,
    )
}
