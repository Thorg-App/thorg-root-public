# Phase 01: Search Infrastructure

## Objective
Add the foundational search capabilities needed for wiki-link auto-completion: a new `lookupNoteNameOnly` method on `SearchIndex` and a reusable `AutoCompletionSearcher` that orchestrates priority-ordered parallel searches.

## Prerequisites
- None (this is the first phase)

## Scope

### In Scope
- New `lookupNoteNameOnly` method on `SearchIndex` interface and implementation
- New `AutoCompletionSearcher` interface in `thorgCore`
- Implementation of `AutoCompletionSearcher` with:
  - Priority-ordered query list (easy to reorder)
  - Parallel execution of all queries
  - Deduplication by note name (keep first occurrence)
  - Max result limiting
- Unit tests for both components

### Out of Scope
- API types (Phase 02)
- Controller and kernel wiring (Phase 02)
- TypeScript client (Phase 03)

## Implementation Guidance

### 1. Add `lookupNoteNameOnly` to SearchIndex

**Interface location:** `thorgCore/src/jvmMain/kotlin/com/thorg/core/index/searchIndex/SearchIndex.kt`

Add method:
```kotlin
suspend fun lookupNoteNameOnly(request: NoteNameLookupRequest): LookupReply
```

Create `NoteNameLookupRequest` data class with:
- `lookupString: String`
- `maxResultCount: Int`
- `visitedDateFilter: DateFilter?`
- `updateDateFilter: DateFilter?`

Implementation should:
- Search ONLY against `NOTE_NAME_LOWERCASE_FOR_LOOKUP` field
- Use fuzzy/wildcard matching (similar to existing `lookup` but scoped to name only)
- Apply date filters as FILTER clauses

**Reference:** Existing `lookup` method in `SearchIndexImpl.kt` and `LookupQueryExecutorImpl.kt`

### 2. Create AutoCompletionSearcher

**Location:** `thorgCore/src/jvmMain/kotlin/com/thorg/core/search/autocomplete/`

**Interface:**
```kotlin
interface AutoCompletionSearcher {
    suspend fun search(query: String, maxResults: Int = 20): AutoCompletionResult
}

data class AutoCompletionResult(
    val items: List<AutoCompletionItem>
)

data class AutoCompletionItem(
    val noteName: String,
    val noteId: String,
    val noteTitle: String,
    val vaultName: String,
    val vaultPath: String,
)
```

**Implementation pattern:**
```kotlin
class AutoCompletionSearcherImpl(
    private val searchIndex: SearchIndex,
    private val parallelExecutor: ParallelExecutor,
    private val outFactory: OutFactory,
) : AutoCompletionSearcher {

    // Define queries as ordered list - order determines priority
    private fun buildQueries(query: String, maxPerQuery: Int): List<suspend () -> List<Note>> {
        // Tier 1: Name lookup queries
        val nameLookupQueries = listOf(
            { lookupByName(query, visitedToday(), maxPerQuery) },
            { lookupByName(query, visitedYesterday(), maxPerQuery) },
            { lookupByName(query, visitedWeek(), maxPerQuery) },
            { lookupByName(query, visitedMonth(), maxPerQuery) },
            { lookupByName(query, modifiedMonth(), maxPerQuery) },  // Modified, not visited
            { lookupByName(query, visitedYear(), maxPerQuery) },
            { lookupByName(query, noFilter(), maxPerQuery) },
        )

        // Tier 2: Full search queries
        val searchQueries = listOf(
            { searchFull(query, visitedToday(), maxPerQuery) },
            // ... same pattern
        )

        return nameLookupQueries + searchQueries
    }

    override suspend fun search(query: String, maxResults: Int): AutoCompletionResult {
        val queries = buildQueries(query, maxResults)

        // Run all in parallel
        val results = queries.runInParallel(timeout = 10.seconds)

        // Merge in order, deduplicate by note name
        val seen = mutableSetOf<String>()
        val merged = results
            .flatMap { it.getOrDefault(emptyList()) }
            .filter { seen.add(it.name) }  // Keeps first occurrence
            .take(maxResults)

        return AutoCompletionResult(merged.map { it.toCompletionItem() })
    }
}
```

**Empty query handling:** When `query.isBlank()`, skip name lookup tier and only run search queries (which will return recently visited notes when search string is empty due to existing `MatchAllDocsQuery` + sort by `VISITED_MILLIS` behavior).

### 3. Date Filter Helpers

Use existing `PredefinedTimeFilter` enum values:
- `SINCE_TODAY` for visited today
- `SINCE_YESTERDAY` for visited yesterday
- `SINCE_1_WEEK_AGO` for visited week
- `SINCE_1_MONTH_AGO` for visited/modified month
- `SINCE_1_YEAR_AGO` for visited year

### 4. Testing

**Unit tests for `lookupNoteNameOnly`:**
- Test fuzzy matching on note names
- Test date filter application
- Test max result limiting

**Unit tests for `AutoCompletionSearcher`:**
- Test priority ordering (name lookup results before search results)
- Test recency ordering within tiers
- Test deduplication (same note in multiple results → keep first)
- Test empty query returns recently visited
- Test max results limiting

## Acceptance Criteria
- [ ] `SearchIndex.lookupNoteNameOnly()` method exists and works
- [ ] `AutoCompletionSearcher` interface and implementation exist
- [ ] Queries run in parallel (verify via timing or mock)
- [ ] Results are deduplicated by note name
- [ ] Priority order is maintained (earlier queries win)
- [ ] Empty query returns recently visited notes
- [ ] All unit tests pass
- [ ] Build succeeds: `./gradlew buildLibs`

## Notes
- Use `ParallelExecutor.runInParallel()` for parallel execution with result capturing (non-fail-fast)
- The query list structure makes it trivial to reorder priorities later
- Consider adding `@AnchorPoint` annotations to key classes for traceability
