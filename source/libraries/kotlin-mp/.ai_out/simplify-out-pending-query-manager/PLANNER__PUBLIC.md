# Simplify SearchRequestProcessor - Remove PendingQueryManager

## Overview

Remove PendingQueryManager completely and have SearchRequestProcessorImpl call SearchIndex directly. The queueing mechanism was designed to handle cases where SearchIndex might not be ready, but analysis shows this never happens in production due to initialization order.

## Status

✅ **READY FOR IMPLEMENTATION**

Plan approved by PLAN_REVIEWER with minor revisions incorporated.

## Key Decision: PendingQueryManager is Dead Code

**Critical Finding**: The queueing mechanism in PendingQueryManager is never used in production.

**Why**:
1. SearchIndex is created and initialized synchronously in Initializer.initSearchIndex()
2. workspace.setSearchIndex(searchIndex) is called, which internally creates SearchRequestProcessor
3. announceSearchIndexReady() emits events AFTER both are created
4. By the time SearchRequestProcessor exists, SearchIndex is ALWAYS ready
5. All queries go through PROCESSING_IMMEDIATELY path; WAITING path is dead code

## Simplification Approach

Follow PARETO principle: Simple solution that removes unnecessary complexity.

1. **SearchRequestProcessorImpl** will:
   - Store SearchIndex reference directly (passed in constructor)
   - Call searchIndex.search() and searchIndex.lookup() directly
   - Remove runBlocking wrappers (methods are already suspend)
   - Change search() from `fun` to `suspend fun` (IMPROVEMENT - all callers already in suspend context)

2. **Factory Parameters**:
   - Keep uuidFactory and queryProcessingScope parameters even though unused
   - Follows PARETO: focus on removing PendingQueryManager
   - Can be cleaned up in separate follow-up if desired

3. **State Markers & Events**:
   - Keep WorkspaceStateMarker.SearchIsReady and LookupIsReady (used elsewhere)
   - Keep EventType.SearchReady and LookupReady (used for metrics/observability)
   - Keep SearchReadyEvent and LookupReadyEvent (emitted by Initializer)

## Changes Summary

### Files to REMOVE (~695 lines)
- `/thorgCore/src/commonMain/kotlin/com/thorg/core/index/searchIndex/PendingQueryManager.kt`
- `/thorgCore/src/commonMain/kotlin/com/thorg/core/index/searchIndex/impl/PendingQueryManagerImpl.kt`
- `/thorgCore/src/commonMain/kotlin/com/thorg/core/index/searchIndex/PendingQueryManagerResponse.kt`
- `/thorgCore/src/commonMain/kotlin/com/thorg/core/index/searchIndex/QueryRequest.kt`
- `/thorgCore/src/jvmTest/kotlin/com/thorg/core/index/searchIndex/impl/PendingQueryManagerImplTest.kt`

### Files to MODIFY (4 files)
- `/thorgCore/src/commonMain/kotlin/com/thorg/core/index/searchIndex/SearchRequestProcessor.kt`
  - Change search() from `fun` to `suspend fun` (CRITICAL PATH - done first)
  
- `/thorgCore/src/commonMain/kotlin/com/thorg/core/index/searchIndex/impl/SearchRequestProcessorImpl.kt`
  - Remove PendingQueryManager dependency
  - Add SearchIndex dependency
  - Remove runBlocking wrappers
  - Call SearchIndex methods directly
  
- `/thorgCore/src/commonMain/kotlin/com/thorg/core/index/searchIndex/impl/SearchRequestProcessorFactoryImpl.kt`
  - Remove PendingQueryManager creation
  - Pass SearchIndex to SearchRequestProcessorImpl
  
- `/thorgCore/src/commonTest/kotlin/com/thorg/core/index/searchIndex/impl/SearchRequestConverterImplTest.kt`
  - Update mock to use SearchIndex instead of PendingQueryManager

## Testing Strategy

1. **Remove PendingQueryManagerImplTest** entirely
   - Tests queueing logic that no longer exists
   - Tests replacement logic that was never used in production
   
2. **Update SearchRequestConverterImplTest**
   - Change mock from PendingQueryManager to SearchIndex
   - Test still validates converter logic
   
3. **Rely on existing integration tests**
   - ThorgKernel integration tests will verify search/lookup still work
   - These tests use real SearchIndex and SearchRequestProcessor

## Risk Assessment

**LOW RISK** because:
- PendingQueryManager queueing logic was never executed in production
- All production code paths already used PROCESSING_IMMEDIATELY
- Initialization order guarantees SearchIndex is ready
- Integration tests will catch any issues
- Interface change (suspend fun) verified safe - all callers already in suspend context

## Implementation Complexity

**SIMPLE** - straightforward refactoring:
- Remove unused abstraction layer
- Make direct calls to SearchIndex
- No complex logic changes
- Follows KISS principle

## Principles Alignment

- ✅ **PARETO**: Removes ~665 lines of complexity, retains 100% functionality
- ✅ **KISS**: Direct calls replace abstraction layer + queueing + events
- ✅ **DRY**: Eliminates duplication of readiness checking
- ✅ **SRP**: Simplifies responsibilities
- ✅ **NO HACKS**: Clean removal, no shortcuts
- ✅ **Be Explicit**: Direct calls more obvious than abstraction
