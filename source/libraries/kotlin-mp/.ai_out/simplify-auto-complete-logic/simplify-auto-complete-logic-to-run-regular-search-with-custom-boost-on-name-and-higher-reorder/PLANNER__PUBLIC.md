# Implementation Plan: Simplify AutoCompletionSearcher to Single Query with Boost Overrides

## 1. Problem Understanding

### Goal
Simplify `AutoCompletionSearcherImpl` from issuing 14 parallel queries to issuing a single search query with:
- Note name boost = **2.4f** (1.6f default * 1.5)
- visitDateSortThreshold = **0.45** (0.3 default * 1.5)

### Key Constraints
1. Backward compatibility - existing callers without override must work unchanged
2. Immutability - no mutable state
3. KISS - simplest solution that achieves the goal
4. Compile-time safety - use exhaustive `when` for field mapping

### Assumptions
1. The boost override mechanism should be request-scoped (per-search)
2. Only fields that need overriding should be specified (nullable fields in override class)
3. Empty query behavior (return recently visited notes) must be preserved

## 2. High-Level Architecture

### Current Flow
```
SimpleSearchRequestUI --> SearchRequestConverter --> SimpleSearchRequest
                                                           |
                                                           v
                       QueryFactoryImpl(searchBoostConfig) --> SearchQueryBuilder
                                                                      |
                                                                      v
                                                           searchBoostConfig.getBoostFor(field)
```

### Target Flow
```
SimpleSearchRequestUI --> SearchRequestConverter --> SimpleSearchRequest
      |                        |                           |
      |                        |                           |
      v                        v                           v
searchBoostConfigOverride --> merged into --> QueryFactory.buildSearchQuery()
                              SimpleSearchRequest          |
                                                           v
                                                  mergedConfig.getBoostFor(field)
```

### Key Design Decision
**Option A (Chosen)**: Add `searchBoostConfigOverride` to `SimpleSearchRequestUI` and flow it through
- Pros: Clean API, allows UI/caller to specify overrides
- Cons: Slightly more parameters in request chain

**Option B (Rejected)**: Add override parameter to `QueryFactory.buildSearchQuery()`
- Pros: Localized change
- Cons: Would require changes to `SearchIndex.search()` signature, more invasive

## 3. Implementation Phases

### Phase 1: Create SearchBoostConfigOverride Data Class

**Goal**: Define a data class with all nullable fields for partial boost configuration

**Components Affected**: 
- New file: `thorgCore/src/jvmMain/kotlin/com/thorg/core/orchestration/config/SearchBoostConfigOverride.kt`

**Key Steps**:
1. Create `SearchBoostConfigOverride` data class with same fields as `SearchBoostConfig`, all nullable
2. Make it `@Serializable`
3. Add `isEmpty()` helper to check if any field is set

**File**: `/thorgCore/src/jvmMain/kotlin/com/thorg/core/orchestration/config/SearchBoostConfigOverride.kt`

```kotlin
@Serializable
data class SearchBoostConfigOverride(
  val noteIdBoost: Float? = null,
  val titleBoost: Float? = null,
  val titleExactBoost: Float? = null,
  val contentBoost: Float? = null,
  val contentExactBoost: Float? = null,
  val noteNameForSearchBoost: Float? = null,
  val noteNameForLookupBoost: Float? = null,
  val vaultNameForSearchBoost: Float? = null,
  val descriptionBoost: Float? = null,
  val descriptionExactBoost: Float? = null,
  val updatedMillisBoost: Float? = null,
  val osUpdatedMillisBoost: Float? = null,
  val visitedMillisBoost: Float? = null,
) {
  fun isEmpty(): Boolean = listOf(
    noteIdBoost, titleBoost, titleExactBoost, contentBoost, contentExactBoost,
    noteNameForSearchBoost, noteNameForLookupBoost, vaultNameForSearchBoost,
    descriptionBoost, descriptionExactBoost, updatedMillisBoost, osUpdatedMillisBoost,
    visitedMillisBoost
  ).all { it == null }
}
```

**Dependencies**: None
**Verification**: Unit test that `isEmpty()` works correctly

---

### Phase 2: Add copyWithOverrides() to SearchBoostConfig

**Goal**: Enable merging override values into base config

**Components Affected**: 
- `thorgCore/src/jvmMain/kotlin/com/thorg/core/orchestration/config/SearchBoostConfig.kt`

**Key Steps**:
1. Add `copyWithOverrides(override: SearchBoostConfigOverride): SearchBoostConfig` method
2. Use Elvis operator (`?:`) to prefer override values when present

**Code Addition**:
```kotlin
fun copyWithOverrides(override: SearchBoostConfigOverride?): SearchBoostConfig {
  if (override == null || override.isEmpty()) return this
  
  return copy(
    noteIdBoost = override.noteIdBoost ?: noteIdBoost,
    titleBoost = override.titleBoost ?: titleBoost,
    titleExactBoost = override.titleExactBoost ?: titleExactBoost,
    contentBoost = override.contentBoost ?: contentBoost,
    contentExactBoost = override.contentExactBoost ?: contentExactBoost,
    noteNameForSearchBoost = override.noteNameForSearchBoost ?: noteNameForSearchBoost,
    noteNameForLookupBoost = override.noteNameForLookupBoost ?: noteNameForLookupBoost,
    vaultNameForSearchBoost = override.vaultNameForSearchBoost ?: vaultNameForSearchBoost,
    descriptionBoost = override.descriptionBoost ?: descriptionBoost,
    descriptionExactBoost = override.descriptionExactBoost ?: descriptionExactBoost,
    updatedMillisBoost = override.updatedMillisBoost ?: updatedMillisBoost,
    osUpdatedMillisBoost = override.osUpdatedMillisBoost ?: osUpdatedMillisBoost,
    visitedMillisBoost = override.visitedMillisBoost ?: visitedMillisBoost,
  )
}
```

**Dependencies**: Phase 1
**Verification**: Unit test that override values take precedence, null values preserve original

---

### Phase 3: Extend SimpleSearchRequestUI with Override

**Goal**: Allow callers to pass boost overrides through the request chain

**Components Affected**:
- `thorgCore/src/jvmMain/kotlin/com/thorg/core/data/request/SimpleSearchRequestUI.kt`

**Key Steps**:
1. Add `searchBoostConfigOverride: SearchBoostConfigOverride? = null` parameter

**Code Change**:
```kotlin
data class SimpleSearchRequestUI(
  val searchString: String = "",
  val fuzzinessLevel: Int = 0,
  val maxResultCount: Int? = null,
  val updateDateFilter: DateFilter? = null,
  val visitedDateFilter: DateFilter? = null,
  val inSubtreeNameFilter: String? = null,
  val visitedDateSortThreshold: Double? = null,
  val searchBoostConfigOverride: SearchBoostConfigOverride? = null,  // NEW
) : AsgardSerializable
```

**Dependencies**: Phase 1
**Verification**: Existing tests pass (default null should not affect behavior)

---

### Phase 4: Extend SimpleSearchRequest Interface and Implementation

**Goal**: Flow the override through the internal request representation

**Components Affected**:
- `thorgCore/src/jvmMain/kotlin/com/thorg/core/index/searchIndex/SimpleSearchRequest.kt`
- `thorgCore/src/jvmMain/kotlin/com/thorg/core/index/searchIndex/impl/SimpleSearchRequestImpl.kt`

**Key Steps**:
1. Add `searchBoostConfigOverride: SearchBoostConfigOverride?` to interface
2. Add to implementation class constructor

**Interface Addition**:
```kotlin
val searchBoostConfigOverride: SearchBoostConfigOverride?
```

**Implementation Addition** (in constructor):
```kotlin
override val searchBoostConfigOverride: SearchBoostConfigOverride? = null,
```

**Dependencies**: Phase 3
**Verification**: Existing tests pass

---

### Phase 5: Update SearchRequestConverter

**Goal**: Pass override from UI request to internal request

**Components Affected**:
- `thorgCore/src/jvmMain/kotlin/com/thorg/core/index/searchIndex/impl/SearchRequestConverterImpl.kt`

**Key Steps**:
1. Add `searchBoostConfigOverride = searchRequest.searchBoostConfigOverride` to `SimpleSearchRequestImpl` construction

**Code Change** in `convertToSimpleSearchRequest`:
```kotlin
return SimpleSearchRequestImpl(
  valuesToMatch = valuesToMatch,
  secondaryQueryWildcardValues = WildcardMassager.massageForSecondarySearchQuery(valuesToMatch),
  fuzzinessLevel = searchRequest.fuzzinessLevel,
  maxResultCount = searchRequest.maxResultCount,
  updateDateFilter = searchRequest.updateDateFilter,
  visitedDateFilter = searchRequest.visitedDateFilter,
  visitedDateSortThreshold = searchRequest.visitedDateSortThreshold,
  inSubtreeNameFilter = searchRequest.inSubtreeNameFilter,
  originalSearchRequest = searchRequest,
  searchBoostConfigOverride = searchRequest.searchBoostConfigOverride,  // NEW
)
```

**Dependencies**: Phase 4
**Verification**: Unit test that override flows through conversion

---

### Phase 6: Modify QueryFactory to Use Override

**Goal**: Apply merged config when building queries

**Components Affected**:
- `thorgCore/src/jvmMain/kotlin/com/thorg/core/index/searchIndex/impl/queryExecutor/QueryFactory.kt`

**Key Steps**:
1. Modify `SearchQueryBuilder` to accept override and merge with base config
2. Update `QueryFactoryImpl.buildSearchQuery()` to pass override

**Design Decision**: The merge happens in `SearchQueryBuilder` constructor:
```kotlin
private class SearchQueryBuilder(
  private val searchRequest: SimpleSearchRequest,
  private val analyzerFactory: AnalyzerFactory,
  baseSearchBoostConfig: SearchBoostConfig,
) {
  // Merge override with base config once at construction
  private val searchBoostConfig: SearchBoostConfig = 
    baseSearchBoostConfig.copyWithOverrides(searchRequest.searchBoostConfigOverride)
  
  // ... rest unchanged, uses searchBoostConfig.getBoostFor(fieldName)
}
```

**Dependencies**: Phase 2, Phase 4
**Verification**: Integration test that override values affect query boost

---

### Phase 7: Simplify AutoCompletionSearcherImpl

**Goal**: Replace 14 parallel queries with 1 single search call

**Components Affected**:
- `thorgCore/src/jvmMain/kotlin/com/thorg/core/search/autocomplete/AutoCompletionSearcherImpl.kt`

**Key Steps**:
1. Remove `QueryConfig`, `QueryTier`, `FilterType`, `TimeFilterConfig` private classes
2. Remove `timeFilterProgression` and `queryConfigs` properties
3. Remove `executeParallelQueries`, `executeQuery`, `executeNameOnlyLookup`, `executeFullSearch`, `mergeAndDeduplicateResults` methods
4. Simplify `search()` method to use single search call with overrides
5. Keep `handleEmptyQuery()` for empty query behavior

**Simplified Implementation**:
```kotlin
class AutoCompletionSearcherImpl(
  private val searchIndex: SearchIndex,
  private val searchRequestConverter: SearchRequestConverter,
  private val outFactory: OutFactory,
) : AutoCompletionSearcher {

  private val out: Out = outFactory.getOutForClass(AutoCompletionSearcherImpl::class)

  companion object {
    /** 1.5x the default noteNameForSearchBoost (1.6f) */
    private const val AUTO_COMPLETE_NOTE_NAME_BOOST = 2.4f
    
    /** 1.5x the default visitedDateSortThreshold (0.3) */
    private const val AUTO_COMPLETE_VISITED_DATE_SORT_THRESHOLD = 0.45
  }

  override suspend fun search(query: String, maxResults: Int): AutoCompletionResult {
    out.info(
      "auto_completion_search_started",
      Val(query, ValType.SEARCH_QUERY),
      Val(maxResults, ValType.COUNT, name = "max_results"),
    )

    if (query.isBlank()) {
      return handleEmptyQuery(maxResults)
    }

    return executeSingleSearch(query, maxResults)
  }

  private suspend fun handleEmptyQuery(maxResults: Int): AutoCompletionResult {
    out.info("auto_completion_empty_query_returning_recent_notes")

    val recentNotes = searchIndex.recentlyUsedNotes(maxResults)
    val items = recentNotes.map { it.toAutoCompletionItem() }

    out.info(
      "auto_completion_empty_query_completed",
      Val(items.size, ValType.COUNT, name = "result_count"),
    )

    return AutoCompletionResult(items)
  }

  private suspend fun executeSingleSearch(query: String, maxResults: Int): AutoCompletionResult {
    val uiRequest = SimpleSearchRequestUI(
      searchString = query,
      maxResultCount = maxResults,
      visitedDateSortThreshold = AUTO_COMPLETE_VISITED_DATE_SORT_THRESHOLD,
      searchBoostConfigOverride = SearchBoostConfigOverride(
        noteNameForSearchBoost = AUTO_COMPLETE_NOTE_NAME_BOOST,
      ),
    )

    val request = searchRequestConverter.convertToSimpleSearchRequest(uiRequest)
    val reply = searchIndex.search(request)

    val items = reply.noteBundle.asNotes().map { it.toAutoCompletionItem() }

    out.info(
      "auto_completion_search_completed",
      Val(query, ValType.SEARCH_QUERY),
      Val(items.size, ValType.COUNT, name = "result_count"),
    )

    return AutoCompletionResult(items)
  }

  private fun Note.toAutoCompletionItem(): AutoCompletionItem = AutoCompletionItem(
    noteName = this.noteNameOriginalCase,
    noteId = this.id,
    noteTitle = this.title,
    vaultName = this.vault.name,
    vaultPath = this.vault.directory.absoluteNormalizedPathStr,
  )
}
```

**Dependencies**: Phase 6
**Verification**: Integration tests verify:
- Empty query returns recently visited notes
- Non-empty query uses boosted search
- Results are properly sorted by visit date within threshold

---

## 4. Technical Considerations

### Thread Safety
- All data classes are immutable
- No shared mutable state introduced
- `copyWithOverrides()` creates new instance

### Performance
- Single query vs 14 parallel queries = significant reduction in Lucene query overhead
- Merge operation is O(1) - just field assignments
- No additional memory allocation beyond what's needed

### Error Handling
- Null override values safely default to base config values
- Empty override (`isEmpty() == true`) short-circuits to return base config directly

### Backward Compatibility
- All new parameters have default values (null)
- Existing callers without overrides work unchanged
- Existing behavior preserved when no override specified

## 5. Testing Strategy

### Unit Tests

**SearchBoostConfigOverride Tests** (`SearchBoostConfigOverrideTest.kt`):
- `isEmpty()` returns true for default instance
- `isEmpty()` returns false when any field is set

**SearchBoostConfig Tests** (`SearchBoostConfigTest.kt`):
- `copyWithOverrides(null)` returns same instance
- `copyWithOverrides(emptyOverride)` returns same instance  
- `copyWithOverrides(partialOverride)` merges correctly
- Only non-null override values are applied

**SearchRequestConverter Tests**:
- Override flows from `SimpleSearchRequestUI` to `SimpleSearchRequest`

### Integration Tests

**AutoCompletionSearcherImpl Tests**:
- GIVEN empty query WHEN search THEN returns recently visited notes
- GIVEN non-empty query WHEN search THEN uses boosted note name search
- GIVEN query matching note by name WHEN search THEN note appears higher in results (vs default boost)

### Key Scenarios to Test
1. Empty query - verify recently visited notes returned
2. Query matching note name - verify higher ranking than content match
3. Similar scores - verify visit date sorting within threshold works

### Edge Cases
- Very long query strings
- Special characters in query
- Unicode characters
- Queries that match no documents

## 6. Open Questions / Decisions Needed

### Resolved
1. **Where to place override in request chain?** - In `SimpleSearchRequestUI` for clean API
2. **When to merge config?** - At `SearchQueryBuilder` construction for efficiency

### For Stakeholder Review
1. **Boost values**: Are 1.5x multipliers (2.4f for name, 0.45 for threshold) appropriate?
2. **Max results**: Should auto-completion have a different default max than regular search?

## 7. File Change Summary

| File | Change Type | Description |
|------|-------------|-------------|
| `SearchBoostConfigOverride.kt` | NEW | Nullable override data class |
| `SearchBoostConfig.kt` | MODIFY | Add `copyWithOverrides()` method |
| `SimpleSearchRequestUI.kt` | MODIFY | Add `searchBoostConfigOverride` field |
| `SimpleSearchRequest.kt` | MODIFY | Add `searchBoostConfigOverride` property |
| `SimpleSearchRequestImpl.kt` | MODIFY | Add `searchBoostConfigOverride` constructor param |
| `SearchRequestConverterImpl.kt` | MODIFY | Pass override through conversion |
| `QueryFactory.kt` | MODIFY | Merge config in `SearchQueryBuilder` |
| `AutoCompletionSearcherImpl.kt` | SIMPLIFY | Replace 14 queries with 1 |

**New files**: 1
**Modified files**: 7
**Deleted files**: 0

## 8. Implementation Order

1. Phase 1: Create `SearchBoostConfigOverride` (new file, no dependencies)
2. Phase 2: Add `copyWithOverrides()` (depends on Phase 1)
3. Phase 3: Extend `SimpleSearchRequestUI` (depends on Phase 1)
4. Phase 4: Extend `SimpleSearchRequest` interface/impl (depends on Phase 3)
5. Phase 5: Update `SearchRequestConverter` (depends on Phase 4)
6. Phase 6: Modify `QueryFactory` (depends on Phase 2, Phase 4)
7. Phase 7: Simplify `AutoCompletionSearcherImpl` (depends on Phase 6)

Phases 1-6 can be committed incrementally with passing tests. Phase 7 is the final simplification.
