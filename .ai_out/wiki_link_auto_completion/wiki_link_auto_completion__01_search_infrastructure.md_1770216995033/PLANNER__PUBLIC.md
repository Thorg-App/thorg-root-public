# Phase 01: Search Infrastructure for Wiki-Link Auto-Completion

## Changes from Iteration 1

### Accepted Feedback

| Feedback | Reason for Acceptance |
|----------|----------------------|
| **Tier 2 should use `search()` not `lookup()`** | Verified in spec: Tier 2 = "Full Search - matches content too". The existing `search()` method searches multiple fields including CONTENT, TITLE, etc. This is exactly what Tier 2 needs. Updated plan accordingly. |
| **Empty query behavior is defined, not an open question** | Spec explicitly states: "GIVEN user types `[[` and presses CTRL+space (empty query) THEN auto-completion dropdown shows recently visited notes". Moved from Open Questions to explicit implementation requirement. |
| **Simplify query priority data structures** | Sealed class hierarchy is over-engineered. A simple ordered list of query configurations is clearer and follows KISS. |
| **Eliminate `LOOKUP_NOTE_NAME_ONLY` MatchType** | Existing `LOOKUP_WILDCARD` can be reused. Adding a new MatchType for internal tracking is unnecessary complexity. |
| **Add negative test cases** | Tests should cover failure scenarios (all queries fail, timeout handling, etc.) |
| **Use 5s timeout instead of 10s** | Auto-completion UX degrades significantly beyond ~500ms. Starting with 5s is more appropriate. |

### Rejected Feedback

| Feedback | Reason for Rejection |
|----------|---------------------|
| **Reuse `WildcardLookupRequest` instead of creating `NoteNameLookupRequest`** | After code verification, `WildcardLookupRequest` requires `originalLookupRequest: LookupRequestUI` which couples it to the UI layer. The `AutoCompletionSearcher` lives in thorgCore and should not depend on UI types. Additionally, `WildcardLookupRequest` uses `List<String>` for multiple wildcards while we need a single string. The spec explicitly requests a new `NoteNameLookupRequest` - this is the correct design for separation of concerns and SRP. |
| **Reuse existing `lookup()` method for Tier 1** | The spec explicitly requests a new `lookupNoteNameOnly()` method. While `lookup()` does search only note names, creating a distinct method: (1) provides a clearer API contract, (2) avoids requiring `LookupRequestUI` construction, (3) supports the simpler `NoteNameLookupRequest` type. The implementation can share the underlying query building logic via `LookupQueryBuilder`. |

### Code Verification Results

**Verified: `LookupQueryBuilder` searches ONLY `NOTE_NAME_LOWERCASE_FOR_LOOKUP`** (QueryFactory.kt lines 211-251):
```kotlin
private class LookupQueryBuilder(...) {
    private fun addStringPartOfLookupToQuery(...) {
        lookupRequest.wildLookupStrings.forEach { wildcardQueryString ->
            queryBuilder.add(
                queryStrategy.buildQuery(
                    wildcardQueryString,
                    IndexDocumentFieldName.NOTE_NAME_LOWERCASE_FOR_LOOKUP,  // <-- ONLY this field
                ),
                BooleanClause.Occur.MUST,
            )
        }
    }
}
```

**Verified: `SearchQueryBuilder` searches MULTIPLE fields** (QueryFactory.kt lines 93-106):
```kotlin
companion object {
    private val FIELD_NAMES_THAT_WE_SEARCH_AGAINST = listOf(
        IndexDocumentFieldName.CONTENT,
        IndexDocumentFieldName.TITLE,
        IndexDocumentFieldName.NOTE_NAME_LOWERCASE_FOR_SEARCH,
        // ... multiple other fields
    )
}
```

---

## 1. Problem Understanding

### Goal
Add foundational search capabilities to power wiki-link auto-completion. The system needs to:
1. Provide a specialized lookup that searches **only** against note names with a simpler API (no UI dependency)
2. Execute multiple prioritized queries in parallel and merge results with deduplication

### Requirements
- New `lookupNoteNameOnly` method on `SearchIndex` that provides a simpler API for name-only lookup (decoupled from UI types)
- New `AutoCompletionSearcher` that orchestrates 14 parallel queries:
  - **Tier 1 (queries 1-7)**: Name-only lookup via `lookupNoteNameOnly()`
  - **Tier 2 (queries 8-14)**: Full content search via existing `search()` method
- Results deduplicated by note name, preserving priority order
- Maximum result count limiting (default: 20)
- Empty query returns recently visited notes

### Constraints
- Must integrate with existing `SearchIndex` infrastructure
- Must use existing `ParallelExecutor` for parallel query execution
- Must follow existing patterns for request/response data classes
- `AutoCompletionSearcher` must not depend on UI-layer types

### Assumptions
- The `NOTE_NAME_LOWERCASE_FOR_LOOKUP` field is already indexed and suitable for wildcard queries
- Time filters will use existing `PredefinedTimeFilter` enum values
- Deduplication is by note name (case-insensitive), not note ID

---

## 2. High-Level Architecture

### Component Overview

```
                     +------------------------+
                     | AutoCompletionSearcher |
                     +------------------------+
                               |
              +----------------+----------------+
              |                                 |
    +---------v----------+          +----------v---------+
    | Tier 1: Name-Only  |          | Tier 2: Full Search|
    | lookupNoteNameOnly |          | search()           |
    +---------+----------+          +----------+---------+
              |                                 |
              +----------------+----------------+
                               |
                      +--------v--------+
                      | ParallelExecutor |
                      +-----------------+
                               |
                      +--------v--------+
                      |   SearchIndex   |
                      +-----------------+
```

### Data Flow
1. User types partial wiki-link text
2. `AutoCompletionSearcher.search(lookupString)` is called
3. **If query is blank**: Return recently visited notes via single `search()` call with empty string
4. **If query is not blank**: 14 queries are prepared with different time filters:
   - 7 `lookupNoteNameOnly` queries (Tier 1: name-field-only, various date filters)
   - 7 `search` queries (Tier 2: full content search, various date filters)
5. All queries execute in parallel via `ParallelExecutor`
6. Results merged in priority order, deduplicated by note name
7. Top N results returned (default: 20)

### Key Interfaces

**NoteNameLookupRequest** - Simplified request for name-only lookup (no UI dependency)
```kotlin
data class NoteNameLookupRequest(
    val lookupString: String,
    val maxResultCount: Int,
    val visitedDateFilter: DateFilter? = null,
    val updateDateFilter: DateFilter? = null,
) : CommonRetrieveRequest {
    override val inSubtreeNameFilter: String? = null
    override fun isEmptyOfQueryStrings(): Boolean = lookupString.isBlank()
}
```

**AutoCompletionSearcher** - Orchestrates parallel search with prioritization
```kotlin
interface AutoCompletionSearcher {
    suspend fun search(
        query: String,
        maxResults: Int = DEFAULT_MAX_RESULTS,
    ): AutoCompletionResult

    companion object {
        const val DEFAULT_MAX_RESULTS = 20
    }
}
```

---

## 3. Implementation Phases

### Phase 3.1: Create NoteNameLookupRequest Data Class

**Goal**: Define a simplified request type for name-only lookups that decouples from UI layer

**Components Affected**:
- New file: `thorgCore/src/jvmMain/kotlin/com/thorg/core/index/searchIndex/NoteNameLookupRequest.kt`

**Key Steps**:
1. Create `NoteNameLookupRequest` data class implementing `CommonRetrieveRequest`
2. Include fields: `lookupString: String`, `maxResultCount: Int`, `visitedDateFilter: DateFilter?`, `updateDateFilter: DateFilter?`
3. Set `inSubtreeNameFilter = null` (not needed for auto-completion)
4. Implement `isEmptyOfQueryStrings()` based on `lookupString.isBlank()`

**Why not reuse WildcardLookupRequest**:
- `WildcardLookupRequest` requires `originalLookupRequest: LookupRequestUI` (UI dependency)
- `WildcardLookupRequest` uses `List<String>` vs our single `String`
- Simpler, focused API for auto-completion use case

**Dependencies**: None

**Verification**: Compiles successfully, implements `CommonRetrieveRequest` correctly

---

### Phase 3.2: Add buildNoteNameLookupQuery to QueryFactory

**Goal**: Create query builder for the new request type

**Components Affected**:
- Modify: `thorgCore/src/jvmMain/kotlin/com/thorg/core/index/searchIndex/impl/queryExecutor/QueryFactory.kt`

**Key Steps**:
1. Add `buildNoteNameLookupQuery(request: NoteNameLookupRequest): QueryWithMetadata` to `QueryFactory` interface
2. Implement in `QueryFactoryImpl` by creating inline builder logic (or private helper)
3. Query logic mirrors existing `LookupQueryBuilder` but uses `NoteNameLookupRequest`:
   - Convert `lookupString` to wildcard pattern: `*${lookupString.lowercase()}*`
   - Search against `NOTE_NAME_LOWERCASE_FOR_LOOKUP` field only
   - Apply date filters using existing extension functions

**Note**: Can share wildcard building logic with existing `LookupQueryBuilder` - DRY opportunity.

**Dependencies**: Phase 3.1

**Verification**: Unit test for query building with various inputs

---

### Phase 3.3: Add lookupNoteNameOnly to SearchQueryExecutor

**Goal**: Execute name-only lookup queries

**Components Affected**:
- Modify: `thorgCore/src/jvmMain/kotlin/com/thorg/core/index/searchIndex/impl/queryExecutor/SearchQueryExecutor.kt`
- Modify: `thorgCore/src/jvmMain/kotlin/com/thorg/core/index/searchIndex/impl/queryExecutor/SearchQueryExecutorImpl.kt`

**Key Steps**:
1. Add `lookupNoteNameOnlyInternal(request: NoteNameLookupRequest): LookupReply` to `SearchQueryExecutor` interface
2. Implement in `SearchQueryExecutorImpl` following the pattern of `lookupInternal`:
   - Build query via `queryFactory.buildNoteNameLookupQuery()`
   - Execute via `performSearch()` with existing `MatchType.LOOKUP_WILDCARD` (reuse, don't create new enum)
   - Return `LookupReply`

**Dependencies**: Phase 3.2

**Verification**: Integration test verifying name-only lookup returns results matching note name but not content

---

### Phase 3.4: Add lookupNoteNameOnly to SearchIndex Interface

**Goal**: Expose name-only lookup at the SearchIndex level

**Components Affected**:
- Modify: `thorgCore/src/jvmMain/kotlin/com/thorg/core/index/searchIndex/SearchIndex.kt`
- Modify: `thorgCore/src/jvmMain/kotlin/com/thorg/core/index/searchIndex/impl/SearchIndexImpl.kt`

**Key Steps**:
1. Add `suspend fun lookupNoteNameOnly(request: NoteNameLookupRequest): LookupReply` to `SearchIndex` interface
2. Implement in `SearchIndexImpl`:
   - Check state via `stateTracker.ensureReadyForGETOperation()`
   - Delegate to `searchQueryExecutor.lookupNoteNameOnlyInternal()`

**Dependencies**: Phase 3.3

**Verification**: Can call `searchIndex.lookupNoteNameOnly()` and get results

---

### Phase 3.5: Create AutoCompletionResult and AutoCompletionItem Data Classes

**Goal**: Define the result types for auto-completion

**Components Affected**:
- New file: `thorgCore/src/jvmMain/kotlin/com/thorg/core/search/autocomplete/AutoCompletionResult.kt`

**Key Steps**:
1. Create data classes as specified:
   ```kotlin
   data class AutoCompletionResult(
       val items: List<AutoCompletionItem>
   ) {
       val size: Int get() = items.size
       fun isEmpty(): Boolean = items.isEmpty()
   }

   data class AutoCompletionItem(
       val noteName: String,
       val noteId: String,
       val noteTitle: String,
       val vaultName: String,
       val vaultPath: String,
   )
   ```

**Dependencies**: None

**Verification**: Compiles successfully

---

### Phase 3.6: Create AutoCompletionSearcher Interface and Implementation

**Goal**: Implement the parallel search orchestration with deduplication

**Components Affected**:
- New file: `thorgCore/src/jvmMain/kotlin/com/thorg/core/search/autocomplete/AutoCompletionSearcher.kt`
- New file: `thorgCore/src/jvmMain/kotlin/com/thorg/core/search/autocomplete/AutoCompletionSearcherImpl.kt`

**Key Steps**:

1. Create interface:
   ```kotlin
   interface AutoCompletionSearcher {
       suspend fun search(
           query: String,
           maxResults: Int = DEFAULT_MAX_RESULTS,
       ): AutoCompletionResult

       companion object {
           const val DEFAULT_MAX_RESULTS = 20
       }
   }
   ```

2. Create implementation with constructor dependencies:
   - `searchIndex: SearchIndex`
   - `parallelExecutor: ParallelExecutor`
   - `outFactory: OutFactory`

3. Define query configuration as simple ordered list (priority = list order):
   ```kotlin
   // Simplified query config - no sealed class needed
   private data class QueryConfig(
       val tier: QueryTier,
       val filterType: FilterType,
       val timeFilter: PredefinedTimeFilter?,
   )

   private enum class QueryTier { NAME_ONLY, FULL_SEARCH }
   private enum class FilterType { VISITED, UPDATED }

   private val QUERY_CONFIGS = listOf(
       // Tier 1: Name-only lookup
       QueryConfig(NAME_ONLY, VISITED, SINCE_TODAY),
       QueryConfig(NAME_ONLY, VISITED, SINCE_YESTERDAY),
       QueryConfig(NAME_ONLY, VISITED, SINCE_1_WEEK_AGO),
       QueryConfig(NAME_ONLY, VISITED, SINCE_1_MONTH_AGO),
       QueryConfig(NAME_ONLY, UPDATED, SINCE_1_MONTH_AGO),  // Modified, not visited
       QueryConfig(NAME_ONLY, VISITED, SINCE_1_YEAR_AGO),
       QueryConfig(NAME_ONLY, VISITED, null),  // No filter
       // Tier 2: Full search
       QueryConfig(FULL_SEARCH, VISITED, SINCE_TODAY),
       QueryConfig(FULL_SEARCH, VISITED, SINCE_YESTERDAY),
       QueryConfig(FULL_SEARCH, VISITED, SINCE_1_WEEK_AGO),
       QueryConfig(FULL_SEARCH, VISITED, SINCE_1_MONTH_AGO),
       QueryConfig(FULL_SEARCH, UPDATED, SINCE_1_MONTH_AGO),  // Modified, not visited
       QueryConfig(FULL_SEARCH, VISITED, SINCE_1_YEAR_AGO),
       QueryConfig(FULL_SEARCH, VISITED, null),  // No filter
   )
   ```

4. Implement `search()`:
   a. **Empty query handling** (explicit requirement):
      ```kotlin
      if (query.isBlank()) {
          // Return recently visited notes - existing search() with empty string does this
          val result = searchIndex.search(buildSearchRequest("", maxResults))
          return result.toAutoCompletionResult()
      }
      ```
   b. Build list of 14 query tasks (suspend lambdas) from `QUERY_CONFIGS`
   c. Execute all in parallel via `parallelExecutor.runInParallel()` with 5 second timeout
   d. Process results in priority order (list order = priority order)
   e. Deduplicate by note name (lowercase), keeping first occurrence
   f. Truncate to `maxResults`
   g. Return `AutoCompletionResult`

5. Query execution helper methods:
   ```kotlin
   private suspend fun executeQuery(config: QueryConfig, query: String, maxPerQuery: Int): List<Note> {
       return when (config.tier) {
           NAME_ONLY -> executeNameOnlyLookup(query, config, maxPerQuery)
           FULL_SEARCH -> executeFullSearch(query, config, maxPerQuery)
       }
   }

   private suspend fun executeNameOnlyLookup(...): List<Note> {
       val request = NoteNameLookupRequest(
           lookupString = query,
           maxResultCount = maxPerQuery,
           visitedDateFilter = if (config.filterType == VISITED) config.timeFilter?.toDateFilter() else null,
           updateDateFilter = if (config.filterType == UPDATED) config.timeFilter?.toDateFilter() else null,
       )
       return searchIndex.lookupNoteNameOnly(request).noteBundle.getAllNotes()
   }

   private suspend fun executeFullSearch(...): List<Note> {
       // Use existing search() method - searches content + name
       val request = buildSearchRequest(query, maxPerQuery, config)
       return searchIndex.search(request).noteBundle.getAllNotes()
   }
   ```

**Dependencies**: Phases 3.1-3.5

**Verification**: Integration test with mock data verifying:
- Results are deduplicated by note name
- Priority order is respected
- Max results is honored
- Empty query returns recently visited notes

---

## 4. Technical Considerations

### Query Construction for Name-Only Lookup

The name-only lookup should use the existing `WildCardQueryStrategy` pattern:

```kotlin
// Pseudocode for query building in QueryFactoryImpl
fun buildNoteNameLookupQuery(request: NoteNameLookupRequest): QueryWithMetadata {
    val queryBuilder = BooleanQuery.Builder()

    if (request.lookupString.isNotBlank()) {
        val wildcardPattern = "*${request.lookupString.lowercase()}*"
        queryBuilder.add(
            WildCardQueryStrategy().buildQuery(wildcardPattern, NOTE_NAME_LOWERCASE_FOR_LOOKUP),
            BooleanClause.Occur.MUST
        )
    }

    queryBuilder.addUpdateDateFilterIfExists(request)
    queryBuilder.addVisitedDateFilterIfExists(request)

    return QueryWithMetadata(
        queryBuilder.build(),
        shouldKeepZeroScoreDocs = request.isEmptyOfQueryStrings(),
    )
}
```

### Parallel Execution Strategy

Use the non-fail-fast `runInParallel()` extension function:

```kotlin
// Pseudocode
val tasks: List<suspend () -> List<Note>> = QUERY_CONFIGS.map { config ->
    { executeQuery(config, query, maxPerQuery) }
}

val results: List<Result<List<Note>>> = tasks.runInParallel(
    timeout = Duration.seconds(5),  // 5 seconds, not 10
)
```

### Deduplication by Note Name

```kotlin
// Pseudocode
fun deduplicateAndMerge(orderedResults: List<Result<List<Note>>>, maxResults: Int): List<Note> {
    val seen = mutableSetOf<String>()  // LinkedHashSet maintains insertion order (for clarity)
    return orderedResults
        .asSequence()
        .flatMap { result -> result.getOrElse { emptyList() } }
        .filter { note -> seen.add(note.name.lowercase()) }  // Keeps first occurrence
        .take(maxResults)
        .toList()
}
```

### Error Handling

- Individual query failures should not fail the entire operation
- Log failures via structured logging (`Out`)
- Return partial results from successful queries
- If ALL queries fail, return empty result (not exception)

---

## 5. Testing Strategy

### Unit Tests

**NoteNameLookupRequest Test**
- Verify `isEmptyOfQueryStrings()` returns true for blank/empty lookup string
- Verify `isEmptyOfQueryStrings()` returns false for non-blank string
- Verify `inSubtreeNameFilter` is always null

**QueryFactory Test**
- Verify `buildNoteNameLookupQuery()` creates query against `NOTE_NAME_LOWERCASE_FOR_LOOKUP` field only
- Verify date filters are applied correctly
- Verify wildcard pattern is correctly formed (`*query*`)

### Integration Tests

**lookupNoteNameOnly Integration Test**
Location: `thorgCore/src/jvmTest/kotlin/com/thorg/core/index/searchIndex/impl/focusedTests/LookupNoteNameOnlyIntegTest.kt`

Test cases:
1. **GIVEN** note with name "kotlin.coroutines.guide" and content containing "java"
   **WHEN** lookupNoteNameOnly("kotlin")
   **THEN** returns the note

2. **GIVEN** note with name "java.basics" and content containing "kotlin"
   **WHEN** lookupNoteNameOnly("kotlin")
   **THEN** does NOT return the note (name-only, not content)

3. **GIVEN** multiple notes visited at different times
   **WHEN** lookupNoteNameOnly with visitedDateFilter = SINCE_TODAY
   **THEN** returns only notes visited today

**AutoCompletionSearcher Integration Test**
Location: `thorgCore/src/jvmTest/kotlin/com/thorg/core/search/autocomplete/AutoCompletionSearcherIntegTest.kt`

Test cases:
1. **GIVEN** notes with overlapping matches
   **WHEN** search("test")
   **THEN** results are deduplicated by note name

2. **GIVEN** note visited today matching name, note from yesterday matching content
   **WHEN** search("query")
   **THEN** name-match-today appears before content-match-yesterday (priority ordering)

3. **GIVEN** more than 20 matching notes
   **WHEN** search("common") with default maxResults
   **THEN** returns exactly 20 results

4. **GIVEN** empty query
   **WHEN** search("")
   **THEN** returns recently visited notes (not empty)

5. **GIVEN** all queries fail (mock failures)
   **WHEN** search("anything")
   **THEN** returns empty result (not exception)

6. **GIVEN** some queries timeout
   **WHEN** search("partial")
   **THEN** returns results from successful queries (graceful degradation)

### Edge Cases to Consider

- Empty lookup string: Returns recently visited notes (defined behavior)
- Special characters in lookup string: Escape wildcards (treat as literal)
- Very long lookup string: Should still work (Lucene handles this)
- No matching notes: Empty result (not error)
- All queries timeout: Return empty, log errors

---

## 6. File Locations Summary

### New Files

| File | Purpose |
|------|---------|
| `thorgCore/.../searchIndex/NoteNameLookupRequest.kt` | Simplified request data class for name-only lookup |
| `thorgCore/.../search/autocomplete/AutoCompletionResult.kt` | Result and item data classes |
| `thorgCore/.../search/autocomplete/AutoCompletionSearcher.kt` | Interface for auto-completion search |
| `thorgCore/.../search/autocomplete/AutoCompletionSearcherImpl.kt` | Implementation with parallel execution |

### Modified Files

| File | Changes |
|------|---------|
| `thorgCore/.../searchIndex/SearchIndex.kt` | Add `lookupNoteNameOnly()` method |
| `thorgCore/.../searchIndex/impl/SearchIndexImpl.kt` | Implement `lookupNoteNameOnly()` |
| `thorgCore/.../searchIndex/impl/queryExecutor/QueryFactory.kt` | Add `buildNoteNameLookupQuery()` |
| `thorgCore/.../searchIndex/impl/queryExecutor/SearchQueryExecutor.kt` | Add `lookupNoteNameOnlyInternal()` |
| `thorgCore/.../searchIndex/impl/queryExecutor/SearchQueryExecutorImpl.kt` | Implement `lookupNoteNameOnlyInternal()` |

### Test Files

| File | Purpose |
|------|---------|
| `thorgCore/.../focusedTests/LookupNoteNameOnlyIntegTest.kt` | Integration tests for name-only lookup |
| `thorgCore/.../search/autocomplete/AutoCompletionSearcherIntegTest.kt` | Integration tests for auto-completion |

---

## 7. Open Questions / Decisions Needed

### Q1: Special Character Handling
**Question**: How should special characters (., *, ?) in the lookup string be handled?
**Options**:
- A) Escape them (treat as literal)
- B) Allow wildcards (user can use * for multi-char match)
- C) Strip them entirely

**Recommendation**: Option A - Escape special characters. Auto-completion should be predictable; advanced wildcard usage can be a future feature.

### Q2: Configurable Timeout
**Question**: Should the timeout be configurable?
**Current Approach**: Fixed 5 seconds initially.
**Future Consideration**: Could make it configurable via constructor parameter if needed.

---

## 8. Risks and Mitigations

| Risk | Impact | Mitigation |
|------|--------|------------|
| Parallel queries overwhelming system | High CPU/memory usage | Use bounded parallelism via Dispatchers.Default |
| One slow query delaying results | Poor UX | Timeout mechanism (5 seconds) via ParallelExecutor |
| Large result sets | Memory pressure | Early truncation to maxResults; each query also limited |
| Inconsistent deduplication | Duplicate results shown | Case-insensitive note name comparison |
| All queries fail | Empty results | Graceful degradation - return empty, log warnings |

---

## Appendix: Full Path References

All paths are relative to: `/usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/`

- SearchIndex: `thorgCore/src/jvmMain/kotlin/com/thorg/core/index/searchIndex/SearchIndex.kt`
- SearchIndexImpl: `thorgCore/src/jvmMain/kotlin/com/thorg/core/index/searchIndex/impl/SearchIndexImpl.kt`
- QueryFactory: `thorgCore/src/jvmMain/kotlin/com/thorg/core/index/searchIndex/impl/queryExecutor/QueryFactory.kt`
- ParallelExecutor: `asgardCore/src/commonMain/kotlin/com/asgard/core/threading/parallel/ParallelExecutor.kt`
- WildcardLookupRequest: `thorgCore/src/jvmMain/kotlin/com/thorg/core/index/searchIndex/WildcardLookupRequest.kt`
- CommonRetrieveRequest: `thorgCore/src/jvmMain/kotlin/com/thorg/core/index/searchIndex/CommonRetrieveRequest.kt`
- DateFilter: `thorgCore/src/jvmMain/kotlin/com/thorg/core/data/request/DateFilter.kt`
- PredefinedTimeFilter: `thorgCore/src/jvmMain/kotlin/com/thorg/core/data/request/PredefinedTimeFilter.kt`
- MatchType: `thorgCore/src/jvmMain/kotlin/com/thorg/core/data/response/MatchType.kt`
