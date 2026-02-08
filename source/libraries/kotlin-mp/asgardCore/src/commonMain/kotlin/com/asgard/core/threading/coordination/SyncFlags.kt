package com.asgard.core.threading.coordination

import com.asgard.core.annotation.ThreadSafe
import com.asgard.core.data.value.MessageWithValues
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.exception.surface.AsgardIllegalStateException
import com.asgard.core.exception.surface.AsgardTimeoutException
import com.asgard.core.out.OutFactory
import com.asgard.core.util.system
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.min
import kotlin.time.Duration

private data class FlagState(
  val name: String,
  val isComplete: Boolean,
)

/**
 * SyncFlags is a synchronization utility primitive for tracking multiple named flags.
 * Flags represent states or conditions that must be completed before proceeding.
 *
 * Initial use case is to add initialization waiting for ThorgKernel for use in tests
 * to include waiting for DirectoryWatcher to have started watching directories.
 *
 * Note: this class uses `Strings` as flag names to allow for flexible usage.
 * However, per use case the advice is to wrap this class in more specific
 * class that will use enumerations for flag names.
 */
@ThreadSafe
class SyncFlags(
  outFactory: OutFactory,
  private val loggingMessagePrefix: String = "",
) {
  private val out = outFactory.getOutForClass(SyncFlags::class)
  private val flags = mutableMapOf<String, CompletableDeferred<Unit>>()
  private val mutex = Mutex() // Ensure thread-safe access to flags

  class Messages {
    companion object {
      const val REQUESTED_FLAGS_COMPLETED = "Requested Flags have completed."
      const val WAITING_FOR_FLAGS = "Waiting for flags to complete..."
      const val FLAG_NOT_REGISTERED = "Flag name is not registered."
      const val TIMEOUT_WAITING_FOR_FLAGS = "Timed out waiting for flags to complete."
    }
  }

  /**
   * Registers a new flag with the given name.
   * If the flag already exists it is complete it's state will be reset to incomplete.
   */
  suspend fun registerIncompleteFlag(name: String) {
    mutex.withLock {
      // If the flag does not exist or is already completed, create a new flag.
      //
      // The important part here is how we handle scenario when there is already a flag
      // in the map. If the flag was not yet completed then we should not replace it
      // as some job could be waiting for it, and we were to replace it, then that old
      // flag would never be completed.
      if (
        !flags.containsKey(name) ||
        (flags.containsKey(name) && flags[name]?.isCompleted == true)
      ) {
        flags[name] = CompletableDeferred()
      }
    }
  }

  /**
   * Marks the flag with the given name as completed.
   * Throws an exception if the flag does not exist.
   */
  suspend fun completeFlag(name: String) {
    mutex.withLock {
      val flag = flags[name]

      if (flag == null) {
        ThrowUtil.throwFlagNotRegistered(name)
      }

      flag!!.complete(Unit)
    }
  }

  /**
   * Waits for the specified flags to complete.
   * Throws an exception if any flag is not registered.
   */
  suspend fun waitForFlags(flagNames: List<String>) {
    verifyFlagNamesAreRegistered(flagNames)

    flagNames.forEach { name ->
      val flag =
        mutex.withLock {
          flags[name]!!
        }

      flag.await()
    }
  }

  fun isFlagRegistered(flagName: String) = flags.containsKey(flagName)

  private suspend fun verifyFlagNamesAreRegistered(flagNames: List<String>) {
    flagNames.forEach { name ->
      // Very important not to hold the mutex while awaiting the flag
      // as that is a sure way to deadlock and not allow some other thread to complete the flag.
      mutex.withLock {
        flags[name] ?: ThrowUtil.throwFlagNotRegistered(name)
      }
    }
  }

  /**
   * Checks if a flag has been completed.
   */
  suspend fun isFlagComplete(name: String): Boolean =
    mutex.withLock {
      flags[name]?.isCompleted ?: false
    }

  /**
   * Waits for the specified flags to complete with a total timeout.
   * Logs the state of the flags periodically based on the logging interval.
   * If the total timeout expires before all flags are complete, throws an exception.
   */
  suspend fun waitForFlagsWithTimeout(
    flagNames: List<String>,
    totalTimeout: Duration,
    loggingInterval: Duration,
  ) {
    // Ensure all flags are registered.
    verifyFlagNamesAreRegistered(flagNames)

    val startTimeMs = system().currentTimeMillis()
    val totalTimeoutMs = totalTimeout.inWholeMilliseconds
    val loggingIntervalMs = loggingInterval.inWholeMilliseconds

    // We will exit out of loop either with success or exception throw.
    while (true) {
      // First let's check whether we have exceeded the total timeout, and throw an exception if so.
      val elapsedMillis = system().currentTimeMillis() - startTimeMs
      val remainingMillis = totalTimeoutMs - elapsedMillis
      if (remainingMillis <= 0) {
        ThrowUtil.throwTimeoutWaitingForFlags(flagNames)
      }

      // We'll attempt to wait for all flags within a smaller interval.
      // If they don't all complete within that interval, we log and try again.
      val logInterval = min(remainingMillis, loggingIntervalMs)

      val allCompleted =
        withTimeoutOrNull(logInterval) {
          // Await all flags *without* holding the mutex
          for (name in flagNames) {
            val flag =
              mutex.withLock {
                flags[name]!!
              }

            flag.await()
          }

          true
        }

      if (allCompleted == true) {
        // All flags are complete, log and exit the loop
        logFlagsCompleted(flagNames, startTimeMs)
        return
      } else {
        // The interval elapsed, log current states and continue waiting
        logCurrentFlagStates(flagNames)
      }
    }
  }

  private suspend fun logFlagsCompleted(
    flagNames: List<String>,
    startTimeMs: Long,
  ) {
    outInfo(
      Messages.REQUESTED_FLAGS_COMPLETED,
      listOf(
        Val(
          system().currentTimeMillis() - startTimeMs,
          ValType.METRIC_MILLIS,
          "time_taken_to_wait_for_sync_flags",
        ),
        Val(
          flagNames,
          ValType.FLAG_NAMES,
        ),
      ),
    )
  }

  /**
   * Logs the current completion state of the given flags.
   */
  private suspend fun logCurrentFlagStates(flagNames: List<String>) {
    val flagStates =
      mutex.withLock {
        // Create a list of Val objects to represent each flag's state.
        flagNames.map { name ->
          FlagState(name, flags[name]?.isCompleted ?: false)
        }
      }

    val values =
      flagStates
        .filter { !it.isComplete }
        .map { Val(it, ValType.FLAG_STATE) }

    outInfo(Messages.WAITING_FOR_FLAGS, values)
  }

  suspend fun outInfo(
    message: String,
    values: List<Val>,
  ) {
    out.info(
      loggingMessagePrefix + message,
    ) { values }
  }

  suspend fun getAllFlags(): List<String> =
    mutex.withLock {
      flags.keys.toList()
    }
}

/**
 *  Private utility class for throwing exceptions.
 *
 *  Motivation to separate the non-core logic code that takes up alot
 *  of space out of the primary class.  */
private class ThrowUtil {
  companion object {
    fun throwFlagNotRegistered(flagName: String) {
      throwIllegalStateForFlagValue(SyncFlags.Messages.FLAG_NOT_REGISTERED, flagName)
    }

    fun throwIllegalStateForFlagValue(
      msg: String,
      flagName: String,
    ): Nothing =
      throw AsgardIllegalStateException(
        MessageWithValues(
          msg,
          Val(flagName, ValType.FLAG_NAME),
        ),
      )

    fun throwTimeoutWaitingForFlags(flagNames: List<String>): Nothing =
      throw AsgardTimeoutException(
        MessageWithValues(
          SyncFlags.Messages.TIMEOUT_WAITING_FOR_FLAGS,
          Val(flagNames, ValType.FLAG_NAMES),
        ),
      )
  }
}
