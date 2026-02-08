# REPRODUCER PRIVATE STATE

## Investigation Summary

**Date**: 2025-11-13
**Status**: ROOT CAUSE IDENTIFIED

## Code Locations Explored

1. **BackgroundFileChangeProcessorCoroutine**
   - File: `thorgCore/src/commonMain/kotlin/com/thorg/core/index/fileChangeProcessor/BackgroundFileChangeProcessorCoroutine.kt`
   - Lines 58-78: Infinite loop that processes file changes
   - Line 91: Calls `fileChangeEventProcessorL1.process(result)`

2. **FileChangeEventProcessorL1**
   - File: `thorgCore/src/commonMain/kotlin/com/thorg/core/index/fileChangeProcessor/FileChangeEventProcessorL1.kt`
   - Line 18-24: `process()` method calls L0 processor

3. **FileChangeEventProcessorL0**
   - File: `thorgCore/src/commonMain/kotlin/com/thorg/core/index/fileChangeProcessor/FileChangeEventProcessorL0.kt`
   - Line 40-74: `process()` method
   - Line 55: Calls `searchIndex.updateIndexThreadSafe(indexUpdateRequest)`

4. **SearchIndexImpl**
   - File: `thorgCore/src/jvmMain/kotlin/com/thorg/core/index/searchIndex/impl/SearchIndexImpl.kt`
   - Line 128-143: `updateIndexThreadSafe()` method
   - Line 96-126: `close()` method
   - Line 252-261: `executeWriteOperationWithLock()` - **THE BUG IS HERE**
   - Line 227-250: `updateIndexInternal()` - checks isClosed but too late
   - Line 283-326: `processNotesIntoIndex()` - calls `indexWriter.updateDocument()` at line 304

5. **ThorgKernelImpl**
   - File: `thorgCore/src/commonMain/kotlin/com/thorg/core/orchestration/impl/ThorgKernelImpl.kt`
   - Line 131-148: `close()` method - shutdown sequence

6. **WorkspaceImpl**
   - File: `thorgCore/src/commonMain/kotlin/com/thorg/core/data/impl/WorkspaceImpl.kt`
   - Line 109-113: `close()` method - calls searchIndex.close()

## Hypotheses Tested

### Hypothesis 1: Simple race between close() and updateDocument()
**Result**: CONFIRMED, but more nuanced

### Hypothesis 2: Lock ordering issue
**Result**: PARTIALLY CORRECT - the issue is that close() happens before scope cancellation

### Hypothesis 3: runBlocking ignores cancellation
**Result**: CONFIRMED - This is the critical bug

## Reproduction Attempts

### Why This is Hard to Reproduce Deterministically

The bug is a **timing-dependent race condition** that requires:

1. A background file change processing loop to be active
2. Shutdown to be initiated (`ThorgKernelImpl.close()`)
3. Perfect timing where:
   - `searchIndex.close()` completes (IndexWriter closed, writeLock released)
   - BUT the background coroutine hasn't noticed it's cancelled yet
   - The background coroutine acquires writeLock
   - It proceeds to call `indexWriter.updateDocument()` on closed IndexWriter

### Conditions that Make It More Likely

1. **High file change activity**: More iterations in the background loop = higher chance
2. **Slow shutdown**: If workspace close takes time, gives background loop more chances
3. **Thread scheduling**: Depends on OS thread scheduler
4. **Load on system**: High CPU/IO load can delay cancellation propagation

### Potential Reproduction Strategy

```kotlin
// In a test:
// 1. Start kernel with active file monitoring
// 2. Trigger many file changes (keep background loop busy)
// 3. Call kernel.close() while changes are being processed
// 4. The race may occur, especially under load
```

However, this is NOT guaranteed to reproduce every time.

## Key Insights

1. **runBlocking is the culprit**: It creates a new coroutine context that doesn't check for cancellation of the parent scope
2. **Wrong shutdown order**: Should cancel processorCoroutineScope BEFORE closing searchIndex
3. **No early exit check**: Even if we fix the order, we need to check `isClosed` BEFORE acquiring writeLock

## Next Steps for ROOT_CAUSE_INVESTIGATOR

Focus on:
1. The `executeWriteOperationWithLock()` implementation using `runBlocking`
2. The shutdown sequence in `ThorgKernelImpl.close()`
3. The lack of pre-lock checking for `isClosed` in `updateIndexThreadSafe()`
