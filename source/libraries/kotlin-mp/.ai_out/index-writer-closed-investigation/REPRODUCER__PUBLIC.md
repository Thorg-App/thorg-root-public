# IndexWriter Closed Investigation - Reproduction Analysis

## Summary

**ROOT CAUSE IDENTIFIED**: Race condition between shutdown sequence and background file change processor.

The error `"this IndexWriter is closed"` occurs when `BackgroundFileChangeProcessorCoroutine` attempts to update the Lucene index after the IndexWriter has been closed during shutdown.

## Error from Production Logs

```
{"level":"error","clazz":"BackgroundFileChangeProcessorCoroutine","message":"this IndexWriter is closed"...
at org.apache.lucene.index.IndexWriter.updateDocument(IndexWriter.java:1729)
thread: DefaultDispatcher-worker-28 @coroutine#16622
```

## Key Code Locations

### 1. Background File Change Processor Loop
**File**: `thorgCore/src/commonMain/kotlin/com/thorg/core/index/fileChangeProcessor/BackgroundFileChangeProcessorCoroutine.kt`
- **Lines 58-78**: Infinite loop processing file changes
- **Line 91**: `fileChangeEventProcessorL1.process(result)` - triggers index update

### 2. Index Update Entry Point
**File**: `thorgCore/src/jvmMain/kotlin/com/thorg/core/index/searchIndex/impl/SearchIndexImpl.kt`
- **Lines 128-143**: `updateIndexThreadSafe()` - public entry point
- **Line 132**: Calls `updateIndexInternalWithLock()`

### 3. THE CRITICAL BUG
**File**: `thorgCore/src/jvmMain/kotlin/com/thorg/core/index/searchIndex/impl/SearchIndexImpl.kt`
- **Lines 252-261**: `executeWriteOperationWithLock()`

```kotlin
private fun executeWriteOperationWithLock(block: suspend () -> Unit) {
  runBlocking {  // ⚠️ BUG: runBlocking ignores parent coroutine cancellation
    try {
      writeLock.lock()
      block()  // Can execute even after IndexWriter is closed
    } finally {
      writeLock.unlock()
    }
  }
}
```

### 4. Where IndexWriter.updateDocument() is Called
**File**: `thorgCore/src/jvmMain/kotlin/com/thorg/core/index/searchIndex/impl/SearchIndexImpl.kt`
- **Lines 283-326**: `processNotesIntoIndex()`
- **Line 304**: `indexWriter.updateDocument(...)` - **THIS THROWS THE ERROR**

### 5. Index Close Method
**File**: `thorgCore/src/jvmMain/kotlin/com/thorg/core/index/searchIndex/impl/SearchIndexImpl.kt`
- **Lines 96-126**: `close()` method
- **Line 122**: `indexWriter.close()` - closes the IndexWriter

### 6. Kernel Shutdown Sequence
**File**: `thorgCore/src/commonMain/kotlin/com/thorg/core/orchestration/impl/ThorgKernelImpl.kt`
- **Lines 131-148**: `close()` method
- **Line 141**: `closeUtil.closeIfErrorLogDontThrow(this.workspace)` - closes SearchIndex
- **Line 146**: `processorCoroutineScope.cancel()` - **TOO LATE**

## The Race Condition Explained

### Normal Operation Flow
1. Background coroutine runs in infinite loop
2. Calls `updateIndexThreadSafe()`
3. Acquires `writeLock` via `executeWriteOperationWithLock()`
4. Updates index via `indexWriter.updateDocument()`
5. Releases lock and continues loop

### Shutdown Flow (Where Bug Occurs)
1. `ThorgKernelImpl.close()` is called
2. **Step 1**: `workspace.close()` → `searchIndex.close()`
   - Acquires `writeLock`
   - Closes `indexWriter`
   - Sets `isClosed = true`
   - Releases `writeLock`
3. **Step 2**: `processorCoroutineScope.cancel()`
   - Attempts to cancel background coroutine
   - **BUT**: If background coroutine is in `runBlocking`, it WON'T stop

### The Race (Bug Manifestation)
Between Step 1 and Step 2, if the background coroutine:
1. Has already passed the cancellation check in its while loop (line 63)
2. Is about to call or is calling `updateIndexThreadSafe()`
3. Enters `executeWriteOperationWithLock()` which uses `runBlocking`

Then:
- The `runBlocking` creates a new coroutine context that **ignores** parent scope cancellation
- After `searchIndex.close()` releases `writeLock`, the background coroutine acquires it
- It proceeds to call `indexWriter.updateDocument()` on a **CLOSED** IndexWriter
- **CRASH**: `"this IndexWriter is closed"`

## Why This is Hard to Reproduce

This is a **timing-dependent race condition** requiring:

1. Active file change processing (background loop running)
2. Shutdown initiated at precise moment
3. Thread scheduling allows background coroutine to acquire lock after close

**Factors increasing likelihood**:
- High file change activity
- Slow shutdown operations
- System under load
- Multiple concurrent file changes

## Root Causes

### Primary Issue: `runBlocking` Ignores Cancellation
```kotlin
// In executeWriteOperationWithLock():
runBlocking {  // Creates new coroutine context, ignores parent cancellation
  writeLock.lock()
  block()  // Executes even if parent scope is cancelled
}
```

### Secondary Issue: Wrong Shutdown Order
```kotlin
// In ThorgKernelImpl.close():
closeUtil.closeIfErrorLogDontThrow(this.workspace)  // Closes IndexWriter FIRST
// ... then ...
processorCoroutineScope.cancel()  // Cancels background loop SECOND
```

Should be reversed: cancel scope FIRST, then close resources.

### Tertiary Issue: No Pre-Lock Check
`updateIndexThreadSafe()` doesn't check `isClosed` BEFORE attempting to acquire lock.

## Initial Hypothesis for Fix

1. **Replace `runBlocking` with proper suspending function** that respects cancellation
2. **Reverse shutdown order**: Cancel `processorCoroutineScope` BEFORE closing workspace
3. **Add early exit check**: Check `isClosed` in `updateIndexThreadSafe()` BEFORE acquiring lock

## Suggested Focus Areas for ROOT_CAUSE_INVESTIGATOR

1. **Critical**: The `executeWriteOperationWithLock()` implementation (line 252-261)
2. **Important**: Shutdown sequence in `ThorgKernelImpl.close()` (line 131-148)
3. **Supporting**: Early exit checking in `updateIndexThreadSafe()` (line 128-143)
4. **Context**: How `writeLock` (a `Mutex`) is used throughout SearchIndexImpl

## Related Code Patterns

Search for similar patterns where `runBlocking` might be used in the context of coroutine-managed resources, as this same bug could exist elsewhere.
