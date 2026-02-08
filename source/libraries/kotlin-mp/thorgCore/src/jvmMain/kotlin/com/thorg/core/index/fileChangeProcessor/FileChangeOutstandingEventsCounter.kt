package com.thorg.core.index.fileChangeProcessor

import com.asgard.core.threading.coordination.CountingLatch

/**
 * Since our file change processing system is made up of multiple components
 * (see [FileChangeEventListener](thorg://notes/s3g5ywpjjmvogvv2j8k7pe8)) that
 * means tracking whether we have outstanding events or not requires some coordination.
 *
 * The tracking of whether we have outstanding file change events is the responsibility
 * of this component.
 */
interface FileChangeOutstandingEventsCounter {
  /** Call this method when event was added to staging area. This will increment the count
   *  of outstanding events. */
  suspend fun eventAddedToStagingArea()

  /**
   * Call this method when an event got de-duplicated in the staging area this will decrement
   * the count of outstanding events.*/
  suspend fun eventDeduplicatedInStagingArea()

  /** Call this method when events have finished processing
   * (not when they were flushed from staging area) */
  suspend fun eventsProcessed(howManyProcessed: Long)

  fun areThereOutstandingEvents(): Boolean

  fun getOutstandingEventsCount(): Long

  suspend fun awaitZeroOutstandingEvents()
}

class FileChangeOutstandingEventsCounterImpl : FileChangeOutstandingEventsCounter {
  private val latch = CountingLatch()

  override suspend fun eventAddedToStagingArea() {
    latch.increment()
  }

  override suspend fun eventDeduplicatedInStagingArea() {
    latch.decrement()
  }

  override suspend fun eventsProcessed(howManyProcessed: Long) {
    latch.decrement(howManyProcessed)
  }

  override fun areThereOutstandingEvents(): Boolean = latch.isNotZeroedOut()

  override fun getOutstandingEventsCount(): Long = latch.getPendingCount()

  override suspend fun awaitZeroOutstandingEvents() = latch.awaitZeroedOut()
}
