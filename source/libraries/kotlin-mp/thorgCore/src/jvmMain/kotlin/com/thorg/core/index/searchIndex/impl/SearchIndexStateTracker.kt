package com.thorg.core.index.searchIndex.impl

import com.asgard.core.out.LogLevel
import com.asgard.core.threading.atomic.AsgardAtomicReference
import com.thorg.core.exception.SearchIndexClosedException
import com.thorg.core.exception.SearchNotInitializedException

/**
 * Encapsulates the lifecycle state tracking for thread-safe coordination
 * of the SearchIndex, including initialization and close states.
 */
class SearchIndexStateTracker {
  private val isClosed = AsgardAtomicReference(false)
  private val isClosing = AsgardAtomicReference(false)
  private val hasInitiated = AsgardAtomicReference(false)

  /**
   * Indicates if the index is closed.
   */
  val closed: Boolean
    get() = isClosed.value

  /**
   * Indicates if the index is currently closing.
   */
  val closing: Boolean
    get() = isClosing.value

  /**
   * Indicates if the index is either closed or currently closing.
   */
  val closedOrClosing: Boolean
    get() = isClosed.value || isClosing.value

  /**
   * Indicates if the index has been initialized.
   */
  val initiated: Boolean
    get() = hasInitiated.value

  /**
   * Sets the initiated flag to true.
   */
  fun markAsInitiated() {
    hasInitiated.value = true
  }

  /**
   * Sets the closing flag to true.
   */
  fun markAsClosing() {
    isClosing.value = true
  }

  /**
   * Sets the closed flag to true.
   */
  fun markAsClosed() {
    isClosed.value = true
  }

  /**
   * Throws [SearchIndexClosedException] if the index is closed or closing.
   * Does NOT check initialization state - use for operations that can occur before initialization.
   *
   * @param operationName Description of the operation being attempted
   * @throws SearchIndexClosedException if closed or closing
   */
  fun throwIfClosedOrClosingOnUpdate(operationName: String) {
    // We should turn off file processor prior to turning off search index.
    //
    // So that if we get updates while closing we should have
    // error logging level for this.
    val logLevel = LogLevel.ERROR

    // Fail fast if closed - better than waiting or cryptic Lucene errors
    if (isClosed.value) {
      throw SearchIndexClosedException(
        logLevel,
        "Cannot perform updating=[$operationName]: SearchIndex is closed",
      )
    }
    if (isClosing.value) {
      throw SearchIndexClosedException(
        logLevel,
        "Cannot perform updating=[$operationName]: SearchIndex is closing",
      )
    }
  }

  /**
   * Ensures the index is ready for operations by checking initialization and lifecycle state.
   * Throws [SearchIndexClosedException] if the index is not initialized, closed, or closing.
   * Use for read operations that require a fully initialized index.
   *
   * @param operationName Description of the operation being attempted
   * @throws SearchIndexClosedException if not initialized, closed, or closing
   */
  fun ensureReadyForGETOperation(operationName: String) {
    // Fail fast if not initialized - operations require initialized state
    if (!hasInitiated.value) {
      throw SearchNotInitializedException(
        "Cannot [$operationName]: SearchIndex is not yet initialized",
      )
    }

    /**
     * OK so if we receive some straggler GET request on search index calls while
     * we are closing up from the client we shouldn't raise the alarm on this.
     * */
    val logLevelOnClosed = LogLevel.INFO
    // Fail fast if closed - better than waiting or cryptic Lucene errors
    if (isClosed.value) {
      throw SearchIndexClosedException(
        logLevelOnClosed,
        "Cannot [$operationName]: SearchIndex is closed",
      )
    }
    if (isClosing.value) {
      throw SearchIndexClosedException(
        logLevelOnClosed,
        "Cannot [$operationName]: SearchIndex is closing",
      )
    }
  }
}
