# Plan Review: AsgardProcessFileLock

## Executive Summary
The plan is **technically sound** and follows project standards well. The FileChannel.tryLock() approach is correct for OS-level locking. However, there are **3 BLOCKING ISSUES** that must be addressed before implementation: (1) violates "don't log and throw" principle with multiple logging statements before throwing, (2) missing parent directory creation logic could cause cryptic failures, and (3) test approach with `kotlin -e` is impractical and won't work in CI/CD. The plan also contains minor resource leak risks that should be addressed.

**Verdict: NEEDS REVISION** - Address blocking issues before implementation.

---

## BLOCKING ISSUES (MUST FIX)

### 1. VIOLATION: "Don't Log and Throw" Principle
**Location:** `AsgardProcessFileLockImpl.acquire()` lines 170-191

**Problem:** The code logs `acquiring_file_lock` and then potentially throws `AsgardFileLockAlreadyHeldException`. This violates the project's core principle documented in `/usr/local/workplace/mirror/thorg-root-mirror-2/ai_input/memory/deep/dont_log_and_throw.md`:

> "Do NOT log and throw. The only exception is top most layer."

**Current code:**
```kotlin
out.info(
  "acquiring_file_lock",
  Val(lockFilePath, ValType.FILE_PATH_TYPED),
)

val javaPath = java.nio.file.Path.of(lockFilePath.absoluteNormalizedPathStr)

// Open the channel with CREATE and WRITE options
val channel = FileChannel.open(...)
fileChannel = channel

// Attempt non-blocking lock acquisition
val lock = channel.tryLock()
if (lock == null) {
  // Lock could not be acquired - another process holds it
  channel.close()
  fileChannel = null
  throw AsgardFileLockAlreadyHeldException(lockFilePath)  // ❌ THROWS after logging
}
```

**Impact:** Results in duplicate logging when exceptions bubble up to higher layers. Clutters logs and violates fundamental project principle.

**Recommendation:**
1. Remove the `out.info("acquiring_file_lock", ...)` log statement before the operation
2. Only log on **successful** acquisition: `out.info("file_lock_acquired", ...)`
3. Let the exception bubble up without logging - higher layers will log if needed
4. Keep the debug log for idempotent case (it doesn't throw)

**Corrected flow:**
```kotlin
mutex.withLock {
  if (isHeld) {
    out.debug("lock_already_held_by_this_instance", Val(lockFilePath, ValType.FILE_PATH_TYPED))
    return
  }

  // NO LOG HERE - just attempt the operation
  val javaPath = java.nio.file.Path.of(lockFilePath.absoluteNormalizedPathStr)
  val channel = FileChannel.open(...)
  fileChannel = channel

  val lock = channel.tryLock()
  if (lock == null) {
    channel.close()
    fileChannel = null
    throw AsgardFileLockAlreadyHeldException(lockFilePath)  // Let caller log this
  }

  fileLock = lock

  // ✅ Only log on SUCCESS
  out.info("file_lock_acquired", Val(lockFilePath, ValType.FILE_PATH_TYPED))
}
```

---

### 2. Missing Parent Directory Creation Logic
**Location:** `AsgardProcessFileLockImpl.acquire()` line 175

**Problem:** `FileChannel.open()` with `StandardOpenOption.CREATE` will create the file, BUT it will **fail with NoSuchFileException if the parent directory doesn't exist**. This is a common edge case that the plan doesn't handle.

**Current code:**
```kotlin
val javaPath = java.nio.file.Path.of(lockFilePath.absoluteNormalizedPathStr)

// Will fail if parent directory doesn't exist! ❌
val channel = FileChannel.open(
  javaPath,
  StandardOpenOption.WRITE,
  StandardOpenOption.CREATE,
)
```

**Impact:**
- Cryptic `NoSuchFileException` instead of clear error
- Lock cannot be created in new directories without manual pre-creation
- Common use case (first-time lock in new directory) will fail

**Recommendation:** Follow the pattern from `FileImplJVM.createThisFileIfDoesNotExist()`:

```kotlin
val javaPath = java.nio.file.Path.of(lockFilePath.absoluteNormalizedPathStr)

// Ensure parent directory exists
val parentDir = javaPath.parent
if (parentDir != null && !Files.exists(parentDir)) {
  Files.createDirectories(parentDir)
}

val channel = FileChannel.open(
  javaPath,
  StandardOpenOption.WRITE,
  StandardOpenOption.CREATE,
)
```

**Alternative (simpler but less explicit):** Just wrap in try-catch and provide better error:
```kotlin
try {
  val channel = FileChannel.open(javaPath, StandardOpenOption.WRITE, StandardOpenOption.CREATE)
  fileChannel = channel
} catch (e: NoSuchFileException) {
  throw AsgardFileException(
    "Failed to create lock file - parent directory does not exist",
    Val(lockFilePath, ValType.FILE_PATH_TYPED),
    Val(e),
  )
}
```

**Preferred:** First approach (proactive directory creation) - more user-friendly.

---

### 3. Test Strategy is Impractical and Won't Work
**Location:** Integration tests using `kotlin -e` (lines 307-383)

**Problem:** The test approach using `ProcessBuilder("kotlin", "-e", script)` has multiple fatal flaws:

1. **No `kotlin` command available in standard environments** - `kotlin` CLI requires separate installation
2. **Won't work in CI/CD** - GitHub Actions, Jenkins, etc. don't have `kotlin` command
3. **Performance** - Each test would spawn a new Kotlin compiler process (extremely slow)
4. **Fragility** - Relies on PATH configuration, shell escaping, etc.

**Current approach:**
```kotlin
val script = """
  import java.nio.channels.FileChannel
  import java.nio.file.Path
  import java.nio.file.StandardOpenOption
  import kotlin.system.exitProcess

  val channel = FileChannel.open(...)
  val lock = channel.tryLock()
  exitProcess(if (lock == null) 1 else 0)
""".trimIndent()

val process = ProcessBuilder("kotlin", "-e", script)  // ❌ Won't work
  .redirectErrorStream(true)
  .start()
```

**Impact:**
- Tests will fail in CI/CD with "kotlin: command not found"
- Extremely slow test execution (30+ seconds per test)
- Makes the feature untestable in standard environments

**Recommendation:** Use a **compiled helper program approach** instead:

**Option A (PREFERRED): Create a test helper JVM class**
```kotlin
// In test sources: asgardCore/src/jvmTest/kotlin/com/asgard/core/file/lock/ProcessFileLockTestHelper.kt
object ProcessFileLockTestHelper {
  @JvmStatic
  fun main(args: Array<String>) {
    val lockFilePath = args[0]
    val action = args.getOrNull(1) ?: "try_acquire"

    when (action) {
      "try_acquire" -> {
        val channel = FileChannel.open(
          Path.of(lockFilePath),
          StandardOpenOption.WRITE,
          StandardOpenOption.CREATE
        )
        val lock = channel.tryLock()
        System.exit(if (lock == null) 1 else 0)
      }
      "hold_lock" -> {
        val channel = FileChannel.open(
          Path.of(lockFilePath),
          StandardOpenOption.WRITE,
          StandardOpenOption.CREATE
        )
        val lock = channel.tryLock()
        if (lock == null) {
          println("FAILED_TO_ACQUIRE")
          System.exit(1)
        }
        println("LOCK_ACQUIRED")
        Thread.sleep(30000) // Hold for 30s
      }
    }
  }
}
```

**In tests, invoke with:**
```kotlin
val javaHome = System.getProperty("java.home")
val javaBin = "$javaHome/bin/java"
val classpath = System.getProperty("java.class.path")

val process = ProcessBuilder(
  javaBin,
  "-cp", classpath,
  "com.asgard.core.file.lock.ProcessFileLockTestHelper",
  lockFilePath.absoluteNormalizedPathStr,
  "try_acquire"
).redirectErrorStream(true).start()

val exitedInTime = process.waitFor(10, TimeUnit.SECONDS)
exitedInTime shouldBe true
process.exitValue() shouldBe 1 // Lock was held
```

**Benefits:**
- ✅ Works in any environment (only needs JVM)
- ✅ Fast (no compilation overhead)
- ✅ Reliable (no PATH dependencies)
- ✅ Matches existing Thorg patterns for process testing

---

## IMPORTANT FEEDBACK (Strongly Recommended)

### 4. Resource Leak Risk in acquire()
**Location:** Lines 175-192

**Problem:** If `channel.tryLock()` throws an exception (not just returns null), the channel will leak because it's not closed.

**Current code:**
```kotlin
val channel = FileChannel.open(...)
fileChannel = channel  // ❌ Assigned before tryLock - could leak

val lock = channel.tryLock()  // If this throws, channel is never closed
if (lock == null) {
  channel.close()  // Only handles null case
  fileChannel = null
  throw AsgardFileLockAlreadyHeldException(lockFilePath)
}
```

**Impact:** Resource leak on unexpected exceptions (e.g., `OverlappingFileLockException`, `IOException`)

**Recommendation:** Use try-catch to ensure cleanup:

```kotlin
val javaPath = java.nio.file.Path.of(lockFilePath.absoluteNormalizedPathStr)

// Ensure parent exists (see blocking issue #2)
val parentDir = javaPath.parent
if (parentDir != null && !Files.exists(parentDir)) {
  Files.createDirectories(parentDir)
}

var channel: FileChannel? = null
try {
  channel = FileChannel.open(javaPath, StandardOpenOption.WRITE, StandardOpenOption.CREATE)

  val lock = channel.tryLock()
  if (lock == null) {
    channel.close()
    throw AsgardFileLockAlreadyHeldException(lockFilePath)
  }

  // Success - store the channel and lock
  fileChannel = channel
  fileLock = lock
  out.info("file_lock_acquired", Val(lockFilePath, ValType.FILE_PATH_TYPED))
} catch (e: Exception) {
  // Clean up on any exception
  channel?.close()
  fileChannel = null
  throw e  // Re-throw original exception
}
```

---

### 5. Inconsistent Logging in release()
**Location:** Lines 203-228

**Problem:** The `release()` method has symmetrical logging (`releasing_file_lock` before operation, `file_lock_released` after), but this creates noise. The operation cannot fail (it's cleanup), so only log the outcome.

**Current code:**
```kotlin
out.info("releasing_file_lock", Val(lockFilePath, ValType.FILE_PATH_TYPED))

fileLock?.release()
fileLock = null

fileChannel?.close()
fileChannel = null

out.info("file_lock_released", Val(lockFilePath, ValType.FILE_PATH_TYPED))
```

**Recommendation:** Simplify to single log:
```kotlin
fileLock?.release()
fileLock = null

fileChannel?.close()
fileChannel = null

out.info("file_lock_released", Val(lockFilePath, ValType.FILE_PATH_TYPED))
```

**Rationale:** Release cannot fail meaningfully - it's cleanup. One log is sufficient.

---

### 6. Missing Test Coverage: Resource Cleanup on Failure
**Location:** Test file (lines 240-383)

**Problem:** Tests don't verify that resources are properly cleaned up when acquire() fails or throws.

**Recommendation:** Add test case:
```kotlin
describe("WHEN lock acquisition fails") {
  it("THEN should clean up FileChannel resources") {
    val ourLock = AsgardProcessFileLockImpl(lockFilePath, outFactory)
    ourLock.use {
      ourLock.acquire()

      val secondLock = AsgardProcessFileLockImpl(lockFilePath, outFactory)
      // Don't use 'use' here - we want to verify cleanup happens in acquire()

      shouldThrow<AsgardFileLockAlreadyHeldException> {
        secondLock.acquire()
      }

      // Verify the failed lock instance doesn't hold resources
      secondLock.isHeld shouldBe false
    }
  }
}
```

---

## MINOR SUGGESTIONS (Optional Improvements)

### 7. Consider Adding `tryAcquire(): Boolean` Method
**Rationale:** Some callers might want non-throwing behavior to check lock availability.

**Suggestion:**
```kotlin
/**
 * Attempts to acquire the lock without throwing on failure.
 * @return true if acquired, false if already held by another process
 */
suspend fun tryAcquire(): Boolean {
  return try {
    acquire()
    true
  } catch (e: AsgardFileLockAlreadyHeldException) {
    false
  }
}
```

**Why optional:** Can easily be implemented by callers. Not essential for initial version.

---

### 8. Document Lock File Persistence Behavior
**Location:** Interface KDoc (line 46)

**Current KDoc:**
```kotlin
/**
 * OS-level file lock abstraction for inter-process coordination.
 *
 * This lock is acquired at the process level using the underlying OS file locking
 * mechanism. It prevents multiple processes from holding the same lock simultaneously.
 */
```

**Suggestion:** Add note about file persistence:
```kotlin
/**
 * OS-level file lock abstraction for inter-process coordination.
 *
 * This lock is acquired at the process level using the underlying OS file locking
 * mechanism. It prevents multiple processes from holding the same lock simultaneously.
 *
 * **Note:** The lock file persists on disk after release. This is standard behavior
 * for file-based locks and allows for lock reacquisition without file recreation overhead.
 */
```

---

## APPROVED ASPECTS (Strengths)

### 1. Correct Use of FileChannel.tryLock()
✅ The plan correctly identifies and uses `FileChannel.tryLock()` for non-blocking, OS-level locking. This is the right approach.

### 2. Thread-Safety with Mutex
✅ Proper use of `Mutex` to protect internal state from concurrent access within a single process. Correctly combines process-level locking (FileChannel) with thread-level synchronization (Mutex).

### 3. Idempotent Operations
✅ Both `acquire()` and `release()` are correctly made idempotent, preventing errors from repeated calls. This follows good defensive programming practices.

### 4. Exception Hierarchy is Correct
✅ `AsgardFileLockAlreadyHeldException` extending `NonRetryableException` is semantically correct - lock contention is not recoverable by immediate retry.

### 5. Proper AsgardCloseable Implementation
✅ Implements `AsgardCloseable` and delegates `close()` to `release()`, allowing use with `.use {}` pattern.

### 6. Correct ValType Usage
✅ Uses `ValType.FILE_PATH_TYPED` for lock file path logging, which is the appropriate specific type (not generic `STRING`).

### 7. Clear Module Organization
✅ Interface in `commonMain`, implementation in `jvmMain`, tests in `jvmTest` follows project structure perfectly.

### 8. Good isHeld Implementation
✅ Checks both `fileLock != null` AND `fileLock?.isValid` to correctly detect lock state.

---

## VERDICT

- [ ] APPROVED - Ready for implementation
- [ ] APPROVED WITH MINOR REVISIONS - Proceed after addressing critical issues
- [X] NEEDS REVISION - Significant rework required
- [ ] REJECTED - Fundamental issues, needs complete rethink

### Required Actions Before Implementation:

1. **MUST FIX:** Remove log-and-throw violation (Blocking Issue #1)
2. **MUST FIX:** Add parent directory creation logic (Blocking Issue #2)
3. **MUST FIX:** Replace `kotlin -e` test approach with compiled helper class (Blocking Issue #3)
4. **STRONGLY RECOMMEND:** Add try-catch resource cleanup in acquire() (Important #4)
5. **STRONGLY RECOMMEND:** Simplify release() logging (Important #5)
6. **STRONGLY RECOMMEND:** Add resource cleanup test case (Important #6)

### Estimated Revision Time:
2-3 hours to address all blocking and important issues.

### Overall Assessment:
The plan demonstrates **good technical understanding** of file locking and follows most project standards. The core design is sound. However, the three blocking issues are fundamental and must be addressed - they would cause production bugs (#1, #2) or test failures in CI/CD (#3). Once these are fixed, the implementation will be solid and maintainable.
