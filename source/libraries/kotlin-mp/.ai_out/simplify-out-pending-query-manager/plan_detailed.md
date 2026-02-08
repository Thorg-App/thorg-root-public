# Detailed Implementation Plan

## CRITICAL: Interface Change First

**This must be done FIRST** - it's the critical path that affects compilation.

## Step 1: Update SearchRequestProcessor Interface

**File**: `/thorgCore/src/commonMain/kotlin/com/thorg/core/index/searchIndex/SearchRequestProcessor.kt`

### Changes:

```kotlin
// OLD:
fun search(searchRequest: SimpleSearchRequestUI): SearchReply

// NEW:
suspend fun search(searchRequest: SimpleSearchRequestUI): SearchReply
```

**Reason**: 
- Remove blocking call, make it properly suspendable
- This is an IMPROVEMENT: removes unnecessary runBlocking wrapper
- All callers verified to already be in suspend contexts (see Step 2)

## Step 2: Verify All Callers Are Compatible

**Main caller**: `ThorgKernelConciseNoteQueryExtensions.search()` is ALREADY suspend

**Test callers**: All use `kernel.search()` extension which is suspend

**Verification**: All callers are already in suspend context, so this change is safe and improves the API.

## Step 3: Modify SearchRequestProcessorImpl

**File**: `/thorgCore/src/commonMain/kotlin/com/thorg/core/index/searchIndex/impl/SearchRequestProcessorImpl.kt`

### Changes:

1. **Update constructor parameters**:
   ```kotlin
   // OLD:
   class SearchRequestProcessorImpl(
     private val pendingQueryManager: PendingQueryManager,
     private val outFactory: OutFactory,
   )
   
   // NEW:
   class SearchRequestProcessorImpl(
     private val searchIndex: SearchIndex,
     private val outFactory: OutFactory,
   )
   ```

2. **Update lookupIgnoreCase method**:
   ```kotlin
   // OLD:
   override suspend fun lookupIgnoreCase(lookupRequest: LookupRequestUI): LookupReply {
     val convertedLookupRequest = searchRequestConverter.convertLookupRequestIgnoreCase(lookupRequest)
     
     return runBlocking {
       LookupReply(
         pendingQueryManager
           .holdQueryUntilReadyThenRun(
             LookupQueryRequest(
               convertedLookupRequest,
               UpdateReplacementStrategy.DO_NOT_REPLACE,
               null,
             ),
           ).responsePayload
           .await(),
       )
     }
   }
   
   // NEW:
   override suspend fun lookupIgnoreCase(lookupRequest: LookupRequestUI): LookupReply {
     val convertedLookupRequest = searchRequestConverter.convertLookupRequestIgnoreCase(lookupRequest)
     return searchIndex.lookup(convertedLookupRequest)
   }
   ```

3. **Update search method**:
   ```kotlin
   // OLD:
   override fun search(searchRequest: SimpleSearchRequestUI): SearchReply {
     val convertedSearchRequest = searchRequestConverter.convertToSimpleSearchRequest(searchRequest)
     
     return runBlocking {
       SearchReply(
         pendingQueryManager
           .holdQueryUntilReadyThenRun(
             SearchQueryRequest(
               convertedSearchRequest,
               UpdateReplacementStrategy.DO_NOT_REPLACE,
               null,
             ),
           ).responsePayload
           .await(),
         searchRequest,
       )
     }
   }
   
   // NEW:
   override suspend fun search(searchRequest: SimpleSearchRequestUI): SearchReply {
     val convertedSearchRequest = searchRequestConverter.convertToSimpleSearchRequest(searchRequest)
     return SearchReply(
       searchIndex.search(convertedSearchRequest),
       searchRequest,
     )
   }
   ```

   **Note on runBlocking removal**:
   ```kotlin
   // OLD: Used runBlocking because search() was non-suspend
   // NEW: search() is now suspend, call searchIndex.search() directly (already suspend)
   ```

4. **Update imports**:
   - Remove: `com.thorg.core.index.searchIndex.*` (PendingQueryManager, QueryRequest, etc.)
   - Remove: `kotlinx.coroutines.runBlocking`
   - Add: `com.thorg.core.index.searchIndex.SearchIndex`
   - Keep: `com.thorg.core.data.response.*`, `com.thorg.core.data.request.*`

## Step 4: Update SearchRequestProcessorFactory

**File**: `/thorgCore/src/commonMain/kotlin/com/thorg/core/index/searchIndex/impl/SearchRequestProcessorFactoryImpl.kt`

### Changes:

```kotlin
// OLD:
override suspend fun createSearchIndexProcessor(
  workspace: Workspace,
  uuidFactory: UUIDFactory,
  queryProcessingScope: CoroutineScope,
  outFactory: OutFactory,
): SearchRequestProcessor {
  val pendingQueryManager = PendingQueryManagerImpl.create(workspace, uuidFactory, queryProcessingScope, outFactory)
  return SearchRequestProcessorImpl(pendingQueryManager, outFactory)
}

// NEW:
override suspend fun createSearchIndexProcessor(
  workspace: Workspace,
  uuidFactory: UUIDFactory,
  queryProcessingScope: CoroutineScope,
  outFactory: OutFactory,
): SearchRequestProcessor {
  val searchIndex = workspace.getSearchIndex()
  return SearchRequestProcessorImpl(searchIndex, outFactory)
}
```

**Update imports**:
- Remove: PendingQueryManagerImpl
- Add: SearchIndex (if not already imported)

**Note on factory parameters**:
- Keep `uuidFactory` and `queryProcessingScope` parameters even though now unused
- Removing them requires touching WorkspaceImpl caller
- Follows PARETO: keep this refactoring focused on removing PendingQueryManager
- Can be cleaned up in separate follow-up if desired

## Step 5: Update SearchRequestConverterImplTest

**File**: `/thorgCore/src/commonTest/kotlin/com/thorg/core/index/searchIndex/impl/SearchRequestConverterImplTest.kt`

### Changes:

```kotlin
// OLD (lines 22-26):
val searchRequestConverter =
  SearchRequestProcessorImpl(
    Mocker.mock<PendingQueryManager>(true),
    UnitTestFactory.outFactory(),
  ).searchRequestConverter

// NEW:
val searchRequestConverter =
  SearchRequestProcessorImpl(
    Mocker.mock<SearchIndex>(true),
    UnitTestFactory.outFactory(),
  ).searchRequestConverter
```

**Update imports**:
- Remove: `com.thorg.core.index.searchIndex.PendingQueryManager`
- Add: `com.thorg.core.index.searchIndex.SearchIndex`

## Step 6: Delete Files

Remove the following files completely:

1. `/thorgCore/src/commonMain/kotlin/com/thorg/core/index/searchIndex/PendingQueryManager.kt`
2. `/thorgCore/src/commonMain/kotlin/com/thorg/core/index/searchIndex/impl/PendingQueryManagerImpl.kt`
3. `/thorgCore/src/commonMain/kotlin/com/thorg/core/index/searchIndex/PendingQueryManagerResponse.kt`
4. `/thorgCore/src/commonMain/kotlin/com/thorg/core/index/searchIndex/QueryRequest.kt` 
   - Contains: SearchQueryRequest, LookupQueryRequest, UpdateReplacementStrategy
   - **Note**: UpdateReplacementStrategy is ONLY used by PendingQueryManager - no other dependencies
5. `/thorgCore/src/jvmTest/kotlin/com/thorg/core/index/searchIndex/impl/PendingQueryManagerImplTest.kt`

## Step 7: Verify No Other References

Search for any remaining references to removed classes:

```bash
grep -r "PendingQueryManager\|UpdateReplacementStrategy\|SearchQueryRequest\|LookupQueryRequest\|QueryStatus\|PendingQueryManagerResponse" --include="*.kt" .
```

If any found, update or remove as appropriate.

## Step 8: Compile and Test

1. **Compile**:
   ```bash
   ./gradlew "thorgCore:compileKotlinJvm" "thorgCore:compileTestKotlinJvm"
   ```

2. **Run unit tests**:
   ```bash
   ./gradlew thorgCore:jvmTest
   ```

3. **Run integration tests**:
   ```bash
   export ASGARD_RUN_INTEG_TESTS=true
   ./gradlew thorgCore:jvmTest
   ```

## Step 9: Final Verification

1. Verify SearchRequestConverter tests pass
2. Verify no compilation errors
3. Verify integration tests pass (searches work end-to-end)
4. Check that no references to deleted files remain

## Notes

### Events Are Kept (Not Removed)

The following are preserved because they serve purposes beyond PendingQueryManager:
- **WorkspaceStateMarker.SearchIsReady / LookupIsReady**: Used by WorkspaceStateCalculator
- **EventType.SearchReady / LookupReady**: Used for metrics (TimerUntilReceiveEventType)
- **SearchReadyEvent / LookupReadyEvent**: Emitted by Initializer for observability
- Future extensibility for other listeners

### UpdateReplacementStrategy

- Part of QueryRequest.kt (being deleted)
- ONLY used in PendingQueryManager and its tests
- No other dependencies exist - safe to remove

### Incremental Testing Tips

For faster feedback during implementation:
```bash
# After each successful compile, run quick test:
./gradlew singleJvmTestAuto -PtestClass="com.thorg.core.index.searchIndex.impl.SearchRequestConverterImplTest"
```
