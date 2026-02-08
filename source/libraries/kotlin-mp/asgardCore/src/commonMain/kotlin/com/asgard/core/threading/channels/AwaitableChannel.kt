package com.asgard.core.threading.channels

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.data.value.Val
import com.asgard.core.out.OutFactory
import com.asgard.core.threading.atomic.AsgardAtomicLong
import com.asgard.core.threading.awaitable.Awaitable
import com.asgard.core.threading.coordination.CountingLatch
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel

/**
 * [AwaitableChannel](thorg://notes/occnvj9gjw3inlgszjlbn38)
 *
 * Channel that can be awaited to have processed all the events that were enqueued.
 *
 * Processed means either the event successfully processed by the consumer or
 * the event failed to process (but the event was still consumed).
 *
 * NOTE: even though when the channel is EMPTY the event might not have been
 * processed yet. This implementation will wait for processing of event to FINISH
 * prior to counting down the latch the determines whether event is still in flight.
 * */
@AnchorPoint("anchor_point.U4wVdGSh69h9vz27zS6QYnet")
interface AwaitableChannel<E> : Awaitable {
  suspend fun enqueueEventOntoChannel(event: E)

  /**
   *  Consumes events from the end of the channel. This operation is BLOCKING.
   *
   *  This operation can only be called ONCE as the Channels can only have one
   *  consumer (without ending up with competing consumers).
   *
   *  @process process the element. Is allowed to throw an exception.
   *  @onProcessFailure will be called if the [process] function throws an exception.
   *                    NOT allowed to throw an exception.
   *  */
  suspend fun startConsumingEventsBlocking(
    process: suspend (E) -> Unit,
    onProcessFailure: suspend (E, Exception) -> Unit,
  )

  suspend fun getOutstandingEventCount(): Long

  fun getSuccessCount(): Long

  fun getFailureCount(): Long
}

fun <E> AwaitableChannel(outFactory: OutFactory): AwaitableChannel<E> = AwaitableChannelImpl(outFactory)

open class AwaitableChannelImpl<E>(
  outFactory: OutFactory,
) : AwaitableChannel<E> {
  private val channel = Channel<E>(Channel.UNLIMITED)

  /**
   * This is latch that keeps track of how many events are in the channel.
   * This latch makes channel awaitable, as in we can wait until the events
   * we have enqueued onto the channel have been processed.
   *
   * We increment the count of this latch BEFORE we add event into the channel,
   * We decrement this latch after the item has been processed (successfully or exceptionally).
   *  */
  private val countingLatch = CountingLatch(0)

  private val successCount = AsgardAtomicLong(0L)
  private val failureCount = AsgardAtomicLong(0L)
  private val cancelledCount = AsgardAtomicLong(0L)

  private val out = outFactory.getOutForClass(AwaitableChannelImpl::class)
  private var someoneStartedConsuming = false

  override suspend fun startConsumingEventsBlocking(
    process: suspend (E) -> Unit,
    onProcessFailure: suspend (E, Exception) -> Unit,
  ) {
    if (someoneStartedConsuming) {
      throw IllegalStateException("This channel is already being consumed by another consumer.")
    }
    someoneStartedConsuming = true

    for (event in channel) {
      try {
        process(event)

        successCount.getAndIncrement()
      } catch (e: CancellationException) {
        cancelledCount.getAndIncrement()

        throw e
      } catch (exc: Exception) {
        failureCount.getAndIncrement()

        try {
          onProcessFailure(event, exc)
        } catch (e: CancellationException) {
          throw e
        } catch (exc: Exception) {
          out.error(
            "Incorrect usage of Awaitable channel on process failure handler threw and exception which it is not suppose to.",
            Val(exc),
          )
        }
      } finally {
        countingLatch.decrement()
      }
    }
  }

  override fun getSuccessCount(): Long = successCount.get()

  override fun getFailureCount(): Long = failureCount.get()

  override suspend fun enqueueEventOntoChannel(event: E) {
    countingLatch.increment()

    channel.send(event)
  }

  override suspend fun _protectedAwait() {
    countingLatch.awaitZeroedOut()
  }

  override suspend fun getOutstandingEventCount(): Long = countingLatch.getPendingCount()

  override suspend fun protectedAwaitWhatDidWeFailToWaitForString(): (suspend () -> String)? =
    {
      "AwaitableChannel with ${getOutstandingEventCount()} outstanding events. Already processed counts: successCount=[${getSuccessCount()}] failureCount=[${getFailureCount()}], cancelledCount=[${cancelledCount.get()}]"
    }
}
