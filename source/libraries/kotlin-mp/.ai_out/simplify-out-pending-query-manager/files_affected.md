# Files Affected by PendingQueryManager Removal

## Files to DELETE (5 files)

### Production Code (4 files)
1. `/usr/local/workplace/thorg-root/source/libraries/kotlin-mp/thorgCore/src/commonMain/kotlin/com/thorg/core/index/searchIndex/PendingQueryManager.kt`
   - Interface defining query queuing functionality
   - 38 lines

2. `/usr/local/workplace/thorg-root/source/libraries/kotlin-mp/thorgCore/src/commonMain/kotlin/com/thorg/core/index/searchIndex/impl/PendingQueryManagerImpl.kt`
   - Implementation with queuing/replacement logic
   - EventListener for SearchReady/LookupReady events
   - 205 lines

3. `/usr/local/workplace/thorg-root/source/libraries/kotlin-mp/thorgCore/src/commonMain/kotlin/com/thorg/core/index/searchIndex/PendingQueryManagerResponse.kt`
   - Data class wrapping Deferred query response
   - QueryStatus enum
   - 16 lines

4. `/usr/local/workplace/thorg-root/source/libraries/kotlin-mp/thorgCore/src/commonMain/kotlin/com/thorg/core/index/searchIndex/QueryRequest.kt`
   - Data classes: SearchQueryRequest, LookupQueryRequest
   - UpdateReplacementStrategy enum
   - 19 lines

### Test Code (1 file)
5. `/usr/local/workplace/thorg-root/source/libraries/kotlin-mp/thorgCore/src/jvmTest/kotlin/com/thorg/core/index/searchIndex/impl/PendingQueryManagerImplTest.kt`
   - Extensive tests for queuing, replacement, cancellation
   - 417 lines

**Total lines deleted: ~695 lines**

## Files to MODIFY (4 files)

### Production Code (3 files)

1. **SearchRequestProcessorImpl.kt** (MAJOR CHANGES)
   - Path: `/usr/local/workplace/thorg-root/source/libraries/kotlin-mp/thorgCore/src/commonMain/kotlin/com/thorg/core/index/searchIndex/impl/SearchRequestProcessorImpl.kt`
   - Current: 60 lines
   - Changes:
     - Replace PendingQueryManager with SearchIndex in constructor
     - Remove runBlocking wrappers
     - Simplify lookupIgnoreCase() - direct call to searchIndex.lookup()
     - Simplify search() - direct call to searchIndex.search()
     - Change search() from `fun` to `suspend fun`
     - Update imports
   - Estimated result: ~30 lines (50% reduction)

2. **SearchRequestProcessorFactoryImpl.kt** (MODERATE CHANGES)
   - Path: `/usr/local/workplace/thorg-root/source/libraries/kotlin-mp/thorgCore/src/commonMain/kotlin/com/thorg/core/index/searchIndex/impl/SearchRequestProcessorFactoryImpl.kt`
   - Current: 23 lines
   - Changes:
     - Remove PendingQueryManagerImpl.create() call
     - Get SearchIndex from workspace
     - Pass SearchIndex to SearchRequestProcessorImpl
     - Update imports
   - Estimated result: ~20 lines

3. **SearchRequestProcessor.kt** (MINOR CHANGES)
   - Path: `/usr/local/workplace/thorg-root/source/libraries/kotlin-mp/thorgCore/src/commonMain/kotlin/com/thorg/core/index/searchIndex/SearchRequestProcessor.kt`
   - Current: 25 lines
   - Changes:
     - Change `fun search()` to `suspend fun search()`
   - Estimated result: 25 lines (1 word change)

### Test Code (1 file)

4. **SearchRequestConverterImplTest.kt** (MINOR CHANGES)
   - Path: `/usr/local/workplace/thorg-root/source/libraries/kotlin-mp/thorgCore/src/commonTest/kotlin/com/thorg/core/index/searchIndex/impl/SearchRequestConverterImplTest.kt`
   - Current: 162 lines
   - Changes:
     - Change mock from PendingQueryManager to SearchIndex (line 24)
     - Update imports
   - Estimated result: 162 lines (no size change)

## Files to CHECK for Callers (scope TBD)

Files that call `SearchRequestProcessor.search()`:
- Need to verify they can handle `suspend fun` instead of `fun`
- Will search with: `grep -r "\.search\(" --include="*.kt" thorgCore/src/`
- Update callers as needed

## Files NOT Affected (kept as-is)

These files reference SearchReady/LookupReady but are NOT changed:

1. `/usr/local/workplace/thorg-root/source/libraries/kotlin-mp/thorgCore/src/commonMain/kotlin/com/thorg/core/data/workspaceState/WorkspaceStateMarker.kt`
   - WorkspaceStateMarker.SearchIsReady
   - WorkspaceStateMarker.LookupIsReady
   - Used elsewhere in codebase

2. `/usr/local/workplace/thorg-root/source/libraries/kotlin-mp/thorgCore/src/commonMain/kotlin/com/thorg/core/orchestration/events/EventType.kt`
   - EventType.SearchReady
   - EventType.LookupReady

3. `/usr/local/workplace/thorg-root/source/libraries/kotlin-mp/thorgCore/src/commonMain/kotlin/com/thorg/core/orchestration/events/data/SearchReadyEvent.kt`
   - Event emitted by Initializer

4. `/usr/local/workplace/thorg-root/source/libraries/kotlin-mp/thorgCore/src/commonMain/kotlin/com/thorg/core/orchestration/events/data/LookupReadyEvent.kt`
   - Event emitted by Initializer

5. `/usr/local/workplace/thorg-root/source/libraries/kotlin-mp/thorgCore/src/commonMain/kotlin/com/thorg/core/orchestration/impl/Initializer.kt`
   - Emits SearchReady/LookupReady events
   - Creates SearchIndex
   - Calls workspace.setSearchIndex()

6. `/usr/local/workplace/thorg-root/source/libraries/kotlin-mp/thorgCore/src/commonMain/kotlin/com/thorg/core/data/impl/WorkspaceImpl.kt`
   - setSearchIndex() creates SearchRequestProcessor
   - getSearchIndex() returns SearchIndex

## Summary Statistics

- **Files deleted**: 5 (695 lines)
- **Files modified**: 4 (~200 lines affected)
- **Net reduction**: ~665 lines of code removed
- **Complexity reduction**: Removes entire queueing/event handling layer
