# REVISED IMPLEMENTATION PLAN: AsgardProcessFileLock

## Revision Summary

| Feedback | Decision | Resolution |
|----------|----------|------------|
| #1 Log-and-throw violation | **ACCEPTED** | Only log on SUCCESS |
| #2 Missing parent directory | **ACCEPTED** | Create parent dirs if missing |
| #3 kotlin -e test strategy | **ACCEPTED** | Use compiled helper class |
| #4 Resource leak risk | **ACCEPTED** | Try-catch ensures cleanup |
| #5 Inconsistent release() logging | **ACCEPTED** | Single log after release |
| #6 Missing cleanup test | **ACCEPTED** | Added test case |
| #7 tryAcquire() method | **REJECTED** | KISS - callers can wrap in try-catch |
| #8 Document persistence | **ACCEPTED** | Brief KDoc note |

## Overview

This feature introduces an OS-level file locking mechanism that allows processes to coordinate access to shared resources using file-based locks. The implementation uses Java's `FileChannel.tryLock()` for acquiring exclusive locks.

## Module Location

**Module:** `asgardCore`

The implementation is split between:
- **Interface (commonMain):** `asgardCore/src/commonMain/kotlin/com/asgard/core/file/lock/`
- **JVM Implementation (jvmMain):** `asgardCore/src/jvmMain/kotlin/com/asgard/core/file/lock/`
- **Integration Tests (jvmTest):** `asgardCore/src/jvmTest/kotlin/com/asgard/core/file/lock/`

## File Structure

```
asgardCore/
  src/
    commonMain/kotlin/com/asgard/core/
      file/lock/
        AsgardProcessFileLock.kt              # Interface
      exception/surface/
        AsgardFileLockAlreadyHeldException.kt # Exception
    jvmMain/kotlin/com/asgard/core/
      file/lock/
        AsgardProcessFileLockImpl.kt          # JVM Implementation
    jvmTest/kotlin/com/asgard/core/
      file/lock/
        AsgardProcessFileLockIntegTest.kt     # Integration tests
        ProcessFileLockTestHelper.kt          # Helper for subprocess tests
```

## Detailed Implementation

### 1. Interface: AsgardProcessFileLock.kt

**Location:** `asgardCore/src/commonMain/kotlin/com/asgard/core/file/lock/AsgardProcessFileLock.kt`

```kotlin
package com.asgard.core.file.lock

import com.asgard.core.file.FilePath
import com.asgard.core.lifecycle.AsgardCloseable

/**
 * OS-level file lock abstraction for inter-process coordination.
 *
 * This lock is acquired at the process level using the underlying OS file locking
 * mechanism. It prevents multiple processes from holding the same lock simultaneously.
 *
 * **Note:** The lock file persists on disk after release. This is standard behavior
 * for file-based locks and allows lock reacquisition without file recreation overhead.
 *
 * Implements [AsgardCloseable] for automatic release on close.
 *
 * Usage pattern:
 * ```kotlin
 * val lock = AsgardProcessFileLockImpl(filePath, outFactory)
 * lock.use {
 *   lock.acquire()
 *   // Do exclusive work
 * }
 * ```
 */
interface AsgardProcessFileLock : AsgardCloseable {
  /** The file path used for the lock file. */
  val lockFilePath: FilePath

  /**
   * Attempts to acquire an exclusive lock on the lock file.
   *
   * @throws AsgardFileLockAlreadyHeldException if another process holds the lock
   */
  suspend fun acquire()

  /**
   * Releases the lock if held. Idempotent - safe to call multiple times.
   */
  suspend fun release()

  /**
   * Returns true if this instance currently holds the lock.
   */
  val isHeld: Boolean
}
```

### 2. Exception: AsgardFileLockAlreadyHeldException.kt

**Location:** `asgardCore/src/commonMain/kotlin/com/asgard/core/exception/surface/AsgardFileLockAlreadyHeldException.kt`

```kotlin
package com.asgard.core.exception.surface

import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.exception.base.NonRetryableException
import com.asgard.core.file.FilePath

/**
 * Thrown when attempting to acquire a file lock that is already held by another process.
 *
 * This is a [NonRetryableException] because the lock holder must explicitly release
 * the lock - retrying immediately will not help.
 */
class AsgardFileLockAlreadyHeldException(
  lockFilePath: FilePath,
) : NonRetryableException(
  "File lock is already held by another process",
  Val(lockFilePath, ValType.FILE_PATH_TYPED, "lockFilePath"),
) {
  override val shouldOmitStackTraceFromLogging: Boolean = true
}
```

### 3. JVM Implementation: AsgardProcessFileLockImpl.kt

**Location:** `asgardCore/src/jvmMain/kotlin/com/asgard/core/file/lock/AsgardProcessFileLockImpl.kt`

```kotlin
package com.asgard.core.file.lock

import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.exception.surface.AsgardFileLockAlreadyHeldException
import com.asgard.core.file.FilePath
import com.asgard.core.out.OutFactory
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.nio.channels.FileChannel
import java.nio.channels.FileLock
import java.nio.file.Files
import java.nio.file.StandardOpenOption

/**
 * JVM implementation of [AsgardProcessFileLock] using Java's FileChannel locking.
 *
 * Uses [FileChannel.tryLock] which provides OS-level exclusive file locks.
 * These locks are visible across processes (not just threads).
 *
 * @param lockFilePath The file to use for locking. Will be created if it doesn't exist.
 * @param outFactory For structured logging.
 */
class AsgardProcessFileLockImpl(
  override val lockFilePath: FilePath,
  outFactory: OutFactory,
) : AsgardProcessFileLock {

  private val out = outFactory.getOutForClass(AsgardProcessFileLockImpl::class)

  /** Mutex to protect internal state from concurrent access within this process. */
  private val mutex = Mutex()

  /** The file channel used for locking. Null when not acquired. */
  private var fileChannel: FileChannel? = null

  /** The acquired lock. Null when not held. */
  private var fileLock: FileLock? = null

  override val isHeld: Boolean
    get() = fileLock != null && fileLock?.isValid == true

  override suspend fun acquire() {
    mutex.withLock {
      if (isHeld) {
        out.debug(
          "lock_already_held_by_this_instance",
          Val(lockFilePath, ValType.FILE_PATH_TYPED),
        )
        return
      }

      val javaPath = java.nio.file.Path.of(lockFilePath.absoluteNormalizedPathStr)

      // Ensure parent directory exists (FileChannel.open with CREATE doesn't create parents)
      val parentDir = javaPath.parent
      if (parentDir != null && !Files.exists(parentDir)) {
        Files.createDirectories(parentDir)
      }

      var channel: FileChannel? = null
      try {
        // Open the channel with CREATE and WRITE options
        channel = FileChannel.open(
          javaPath,
          StandardOpenOption.WRITE,
          StandardOpenOption.CREATE,
        )

        // Attempt non-blocking lock acquisition
        val lock = channel.tryLock()
        if (lock == null) {
          // Lock could not be acquired - another process holds it
          channel.close()
          throw AsgardFileLockAlreadyHeldException(lockFilePath)
        }

        // Success - store the channel and lock
        fileChannel = channel
        fileLock = lock

        // Only log on SUCCESS (don't log before operation - "don't log and throw" principle)
        out.info(
          "file_lock_acquired",
          Val(lockFilePath, ValType.FILE_PATH_TYPED),
        )
      } catch (e: AsgardFileLockAlreadyHeldException) {
        // Re-throw our custom exception without double-closing
        throw e
      } catch (e: Exception) {
        // Clean up on any unexpected exception
        channel?.close()
        throw e
      }
    }
  }

  override suspend fun release() {
    mutex.withLock {
      if (!isHeld) {
        out.debug(
          "release_called_but_lock_not_held",
          Val(lockFilePath, ValType.FILE_PATH_TYPED),
        )
        return
      }

      fileLock?.release()
      fileLock = null

      fileChannel?.close()
      fileChannel = null

      // Single log on release (cleanup cannot fail meaningfully)
      out.info(
        "file_lock_released",
        Val(lockFilePath, ValType.FILE_PATH_TYPED),
      )
    }
  }

  override suspend fun close() {
    release()
  }
}
```

### 4. Test Helper: ProcessFileLockTestHelper.kt

**Location:** `asgardCore/src/jvmTest/kotlin/com/asgard/core/file/lock/ProcessFileLockTestHelper.kt`

This helper class is compiled as part of the test classpath and can be invoked by ProcessBuilder to test cross-process locking behavior.

```kotlin
package com.asgard.core.file.lock

import java.nio.channels.FileChannel
import java.nio.file.Path
import java.nio.file.StandardOpenOption
import kotlin.system.exitProcess

/**
 * Test helper for cross-process file lock testing.
 *
 * This is invoked as a subprocess via `java -cp classpath ProcessFileLockTestHelper <lockFilePath> <action>`
 * to verify that file locks work across process boundaries.
 *
 * Exit codes:
 * - 0: Lock acquired successfully
 * - 1: Lock acquisition failed (already held)
 * - 2: Invalid arguments
 */
object ProcessFileLockTestHelper {

  private const val ACTION_TRY_ACQUIRE = "try_acquire"
  private const val ACTION_HOLD_LOCK = "hold_lock"

  @JvmStatic
  fun main(args: Array<String>) {
    if (args.isEmpty()) {
      System.err.println("Usage: ProcessFileLockTestHelper <lockFilePath> [action]")
      exitProcess(2)
    }

    val lockFilePath = args[0]
    val action = args.getOrNull(1) ?: ACTION_TRY_ACQUIRE

    when (action) {
      ACTION_TRY_ACQUIRE -> {
        // Try to acquire and immediately exit with result
        val channel = FileChannel.open(
          Path.of(lockFilePath),
          StandardOpenOption.WRITE,
          StandardOpenOption.CREATE
        )
        val lock = channel.tryLock()
        if (lock == null) {
          // Lock was already held by another process
          channel.close()
          exitProcess(1)
        } else {
          // Lock acquired successfully
          lock.release()
          channel.close()
          exitProcess(0)
        }
      }
      ACTION_HOLD_LOCK -> {
        // Acquire lock and hold it until process is terminated
        val channel = FileChannel.open(
          Path.of(lockFilePath),
          StandardOpenOption.WRITE,
          StandardOpenOption.CREATE
        )
        val lock = channel.tryLock()
        if (lock == null) {
          println("FAILED_TO_ACQUIRE")
          exitProcess(1)
        }
        println("LOCK_ACQUIRED")
        System.out.flush()
        // Hold the lock - parent process will kill us when done
        Thread.sleep(30000)
      }
      else -> {
        System.err.println("Unknown action: $action")
        exitProcess(2)
      }
    }
  }
}
```

### 5. Integration Tests: AsgardProcessFileLockIntegTest.kt

**Location:** `asgardCore/src/jvmTest/kotlin/com/asgard/core/file/lock/AsgardProcessFileLockIntegTest.kt`

```kotlin
package com.asgard.core.file.lock

import com.asgard.core.exception.surface.AsgardFileLockAlreadyHeldException
import com.asgard.core.file.impl.filePath
import com.asgard.core.lifecycle.use
import com.asgard.core.testTools.tmpTestDir
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.isIntegTestEnabled
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.shouldBe
import java.util.concurrent.TimeUnit

@OptIn(ExperimentalKotest::class)
class AsgardProcessFileLockIntegTest :
  AsgardDescribeSpec({

    describe("AsgardProcessFileLockIntegTest").config(enabledIf = { isIntegTestEnabled() }) {

      describe("GIVEN a lock file path") {
        val testDir = tmpTestDir()
        val lockFilePath = filePath(testDir.absoluteNormalizedPathStr + "/test.lock")

        describe("WHEN acquiring and releasing the lock") {
          it("THEN should acquire successfully and release cleanly") {
            val lock = AsgardProcessFileLockImpl(lockFilePath, outFactory)
            lock.use {
              lock.acquire()
              lock.isHeld shouldBe true
            }
            lock.isHeld shouldBe false
          }
        }

        describe("WHEN acquire is called twice on same instance") {
          it("THEN second call should be idempotent") {
            val lock = AsgardProcessFileLockImpl(lockFilePath, outFactory)
            lock.use {
              lock.acquire()
              lock.acquire() // Should not throw
              lock.isHeld shouldBe true
            }
          }
        }

        describe("WHEN release is called without acquire") {
          it("THEN should be idempotent and not throw") {
            val lock = AsgardProcessFileLockImpl(lockFilePath, outFactory)
            lock.use {
              lock.release() // Should not throw
              lock.isHeld shouldBe false
            }
          }
        }

        describe("WHEN lock acquisition fails") {
          it("THEN should clean up resources and isHeld should be false") {
            val ourLock = AsgardProcessFileLockImpl(lockFilePath, outFactory)
            ourLock.use {
              ourLock.acquire()

              val secondLock = AsgardProcessFileLockImpl(lockFilePath, outFactory)

              shouldThrow<AsgardFileLockAlreadyHeldException> {
                secondLock.acquire()
              }

              // Verify the failed lock instance doesn't think it holds the lock
              secondLock.isHeld shouldBe false
            }
          }
        }

        describe("WHEN another process holds the lock") {
          it("THEN subprocess trying to acquire should fail") {
            // First, acquire the lock in this process
            val ourLock = AsgardProcessFileLockImpl(lockFilePath, outFactory)
            ourLock.use {
              ourLock.acquire()

              // Spawn a subprocess that tries to acquire the same lock
              val process = createTestHelperProcess(lockFilePath.absoluteNormalizedPathStr, "try_acquire")

              val exitedInTime = process.waitFor(30, TimeUnit.SECONDS)
              exitedInTime shouldBe true

              // Exit code 1 means lock acquisition failed (already held by us)
              process.exitValue() shouldBe 1
            }
          }
        }

        describe("WHEN this process tries to acquire lock held by another process") {
          it("THEN should throw AsgardFileLockAlreadyHeldException") {
            // Spawn a subprocess that acquires and holds the lock
            val holderProcess = createTestHelperProcess(lockFilePath.absoluteNormalizedPathStr, "hold_lock")

            try {
              // Wait for the external process to acquire the lock
              val reader = holderProcess.inputStream.bufferedReader()
              val firstLine = reader.readLine()
              firstLine shouldBe "LOCK_ACQUIRED"

              // Now try to acquire from our process - should fail
              val ourLock = AsgardProcessFileLockImpl(lockFilePath, outFactory)

              shouldThrow<AsgardFileLockAlreadyHeldException> {
                ourLock.acquire()
              }
            } finally {
              holderProcess.destroyForcibly()
              holderProcess.waitFor(5, TimeUnit.SECONDS)
            }
          }
        }

        describe("WHEN lock file is in non-existent directory") {
          it("THEN should create parent directories and acquire lock") {
            val deepPath = filePath(testDir.absoluteNormalizedPathStr + "/a/b/c/deep.lock")
            val lock = AsgardProcessFileLockImpl(deepPath, outFactory)
            lock.use {
              lock.acquire()
              lock.isHeld shouldBe true
            }
          }
        }
      }
    }
  }) {
  companion object {
    /**
     * Creates a subprocess that runs ProcessFileLockTestHelper.
     * This uses the same JVM and classpath as the running test.
     */
    private fun createTestHelperProcess(lockFilePath: String, action: String): Process {
      val javaHome = System.getProperty("java.home")
      val javaBin = "$javaHome/bin/java"
      val classpath = System.getProperty("java.class.path")

      return ProcessBuilder(
        javaBin,
        "-cp", classpath,
        "com.asgard.core.file.lock.ProcessFileLockTestHelper",
        lockFilePath,
        action
      )
        .redirectErrorStream(true)
        .start()
    }
  }
}
```

## Implementation Order

1. Create exception class: `AsgardFileLockAlreadyHeldException.kt`
2. Create interface: `AsgardProcessFileLock.kt`
3. Create JVM implementation: `AsgardProcessFileLockImpl.kt`
4. Create test helper: `ProcessFileLockTestHelper.kt`
5. Create integration tests: `AsgardProcessFileLockIntegTest.kt`
6. Build and run tests

## Dependencies

- Java NIO (`java.nio.channels.FileChannel`, `java.nio.file.Path`, `java.nio.file.Files`)
- Kotlin Coroutines (`kotlinx.coroutines.sync.Mutex`)
- Existing project dependencies (AsgardCloseable, OutFactory, etc.)

No new external dependencies required.
