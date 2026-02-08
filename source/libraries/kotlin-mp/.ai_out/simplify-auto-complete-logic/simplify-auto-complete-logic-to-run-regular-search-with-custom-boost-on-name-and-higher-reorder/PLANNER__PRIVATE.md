# Private Planning Notes: AutoCompletionSearcher Simplification

## Architecture Analysis

### Current State Deep Dive

**AutoCompletionSearcherImpl** runs 14 queries:
- 7 NAME_ONLY (via `lookupNoteNameOnly`)
- 7 FULL_SEARCH (via regular `search`)

Each tier has time filter progression:
1. VISITED SINCE_TODAY
2. VISITED SINCE_YESTERDAY
3. VISITED SINCE_1_WEEK_AGO
4. VISITED SINCE_1_MONTH_AGO
5. UPDATED SINCE_1_MONTH_AGO
6. VISITED SINCE_1_YEAR_AGO
7. VISITED null (no filter)

The results are merged in priority order with deduplication by note name.

**Why this exists**: Hypothesis is that recent notes are more relevant, so searching with narrower time windows first gives them priority. But this adds significant complexity.

**Why simplification works**: The `visitedDateSortThreshold` already handles the "recent notes rank higher" requirement by grouping similar scores and sorting by visit date within each group. We don't need time filters to achieve this.

### Boost Config Flow Analysis

```
ThorgKernel
  -> SearchIndexFactoryImpl (injects SearchBoostConfig.standard())
    -> SearchIndexImpl
      -> QueryFactoryImpl(analyzerFactory, searchBoostConfig)
        -> SearchQueryBuilder(request, analyzerFactory, searchBoostConfig)
          -> searchBoostConfig.getBoostFor(fieldName)
```

**Key insight**: `SearchBoostConfig` is injected at `QueryFactoryImpl` construction time (during kernel initialization), not per-request. This is why we need an override mechanism rather than just passing a different config.

### Alternative Approaches Considered

**A. Inject SearchBoostConfig Provider**
- Replace `SearchBoostConfig` with `() -> SearchBoostConfig` in `QueryFactoryImpl`
- Pros: Could pull different configs for different scenarios
- Cons: Still doesn't solve per-request override, more complex

**B. Add override to QueryFactory methods**
- `buildSearchQuery(request, override: SearchBoostConfigOverride?)`
- Pros: Localized to query building
- Cons: Changes interface signature, breaks existing callers

**C. Add override to request chain (CHOSEN)**
- Flow override through `SimpleSearchRequestUI` -> `SimpleSearchRequest` -> `SearchQueryBuilder`
- Pros: Clean, follows existing patterns, backward compatible
- Cons: Touches more files

**D. Create separate AutoCompleteQueryFactory**
- Dedicated query factory with different boost defaults
- Pros: Complete isolation
- Cons: Duplicates significant code, harder to maintain

Chose **C** because:
1. Follows existing request flow patterns
2. Backward compatible (all new fields nullable with defaults)
3. Reusable for future scenarios needing per-request boost adjustment
4. Clean separation - request specifies what it wants, factory fulfills it

### Constants Analysis

**Default boost values from SearchBoostConfig**:
- `noteNameForSearchBoost: Float = 1.6f` 

**Default threshold from SearchQueryExecutorImpl**:
- `DEFAULT_VISIT_DATE_SIMILARITY_THRESHOLD = 0.3`

**Target values for auto-complete**:
- `noteNameForSearchBoost = 2.4f` (1.6f * 1.5)
- `visitedDateSortThreshold = 0.45` (0.3 * 1.5)

The 1.5x multiplier makes note name matches significantly more prominent while widening the threshold for visit date reordering, which makes sense for auto-complete where name matches are primary relevance signal.

### Risk Assessment

**Low Risk**:
- New data classes - no existing code affected
- Nullable fields with defaults - backward compatible

**Medium Risk**:
- Modifying `SearchQueryBuilder` to merge configs - well-contained, single merge point
- Simplifying `AutoCompletionSearcherImpl` - removes significant complexity

**Mitigations**:
- Unit tests for each new method
- Integration tests for end-to-end behavior
- Incremental commits allow rollback

### Performance Implications

**Before**: 14 parallel Lucene queries
- Each query hits the Lucene index
- Results merged and deduplicated in memory
- Time filters applied at query level

**After**: 1 Lucene query
- Single index hit
- Results already sorted by score
- Visit date reordering happens in `VisitDateMatchThresholdAwareSorter`

Expected improvement: Significant reduction in query overhead. The parallel execution was needed to prioritize results from different time windows, but with the threshold-based sorting, we achieve similar prioritization with a single query.

### Serialization Considerations

Both `SearchBoostConfig` and `SearchBoostConfigOverride` are `@Serializable`:
- Used in configuration persistence
- May be sent over wire in future API scenarios
- Adding new nullable field to `SimpleSearchRequestUI` is safe for JSON deserialization (missing field = null)

### Test Strategy Details

**Unit tests to add**:
1. `SearchBoostConfigOverrideTest`
   - `isEmpty_whenAllNull_returnsTrue`
   - `isEmpty_whenAnyFieldSet_returnsFalse`

2. `SearchBoostConfigTest` (additions)
   - `copyWithOverrides_nullOverride_returnsSameValues`
   - `copyWithOverrides_emptyOverride_returnsSameValues`
   - `copyWithOverrides_partialOverride_mergesCorrectly`
   - `copyWithOverrides_fullOverride_allValuesFromOverride`

3. `SearchRequestConverterImplTest` (additions)
   - `convertToSimpleSearchRequest_withOverride_preservesOverride`

**Integration tests to verify**:
- Auto-complete with empty query returns recent notes
- Auto-complete with query uses boosted search
- Results respect visit date threshold sorting

### Future Considerations

This architecture enables:
1. Different boost profiles for different search contexts (lookup vs search vs auto-complete)
2. User-configurable boost preferences
3. A/B testing of boost values
4. Per-vault boost configuration

### Code Smell Prevention

**DRY**: Both `SearchBoostConfig` and `SearchBoostConfigOverride` have same fields. This is intentional duplication because:
- Override has nullable types (different semantics)
- Override is a partial specification, config is complete
- Attempting to share via inheritance would complicate both

**SRP**: 
- `SearchBoostConfigOverride` - represents partial boost specification
- `SearchBoostConfig` - represents complete boost configuration
- `copyWithOverrides()` - merges two different concepts

### Commit Strategy

1. **Commit 1**: Add `SearchBoostConfigOverride` + tests
2. **Commit 2**: Add `copyWithOverrides()` to `SearchBoostConfig` + tests
3. **Commit 3**: Extend request chain (`SimpleSearchRequestUI` -> `SimpleSearchRequest` -> `SimpleSearchRequestImpl`)
4. **Commit 4**: Update `SearchRequestConverterImpl` + tests
5. **Commit 5**: Modify `QueryFactory` to use override + tests
6. **Commit 6**: Simplify `AutoCompletionSearcherImpl` + tests

This allows incremental verification and easy rollback if issues found.

### Potential Issues to Watch

1. **Circular dependency**: Ensure `SearchBoostConfigOverride` doesn't create import cycles
2. **Test stability**: Auto-complete tests may be sensitive to boost value changes
3. **Performance regression**: Monitor that single query isn't slower than parallelized approach (unlikely but measure)

### Notes on Implementation Details

**copyWithOverrides optimization**:
Check `isEmpty()` before creating new instance:
```kotlin
fun copyWithOverrides(override: SearchBoostConfigOverride?): SearchBoostConfig {
  if (override == null || override.isEmpty()) return this
  // ... copy logic
}
```
This avoids unnecessary object allocation when no override is specified.

**SearchQueryBuilder merge location**:
Merge happens once in constructor, not on every `getBoostFor()` call:
```kotlin
private val searchBoostConfig: SearchBoostConfig = 
  baseSearchBoostConfig.copyWithOverrides(searchRequest.searchBoostConfigOverride)
```
This is efficient and ensures consistent behavior throughout query building.
