# Plan Reviewer Private Notes

## Investigation Summary

### Files Examined
1. `/usr/local/workplace/mirror/thorg-root-mirror-5/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/orchestration/config/SearchBoostConfig.kt` - 13 boost fields, data class with `standard()` and `legacy()` factory methods
2. `/usr/local/workplace/mirror/thorg-root-mirror-5/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/search/autocomplete/AutoCompletionSearcherImpl.kt` - 14 parallel queries (7 time filters x 2 tiers), complex merging logic
3. `/usr/local/workplace/mirror/thorg-root-mirror-5/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/data/request/SimpleSearchRequestUI.kt` - UI request with visitedDateSortThreshold already present
4. `/usr/local/workplace/mirror/thorg-root-mirror-5/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/index/searchIndex/SimpleSearchRequest.kt` - interface
5. `/usr/local/workplace/mirror/thorg-root-mirror-5/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/index/searchIndex/impl/SimpleSearchRequestImpl.kt` - implementation
6. `/usr/local/workplace/mirror/thorg-root-mirror-5/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/index/searchIndex/impl/SearchRequestConverterImpl.kt` - converts UI to internal request
7. `/usr/local/workplace/mirror/thorg-root-mirror-5/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/index/searchIndex/impl/queryExecutor/QueryFactory.kt` - QueryFactoryImpl holds searchBoostConfig as constructor param, passes to SearchQueryBuilder
8. `/usr/local/workplace/mirror/thorg-root-mirror-5/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/index/searchIndex/impl/queryExecutor/SearchBoostConfigExtensions.kt` - getBoostFor extension
9. `/usr/local/workplace/mirror/thorg-root-mirror-5/source/libraries/kotlin-mp/thorgCore/src/jvmTest/kotlin/com/thorg/core/search/autocomplete/AutoCompletionSearcherIntegTest.kt` - existing integration tests

### Key Finding: Critical Architecture Issue

The plan's Phase 6 description says:
> "The merge happens in `SearchQueryBuilder` constructor"

But examining the actual code:

```kotlin
class QueryFactoryImpl(
  private val analyzerFactory: AnalyzerFactory,
  private val searchBoostConfig: SearchBoostConfig,  // <-- CLASS-LEVEL, not per-request
) : QueryFactory {
  override fun buildSearchQuery(simpleSearchRequest: SimpleSearchRequest): QueryWithMetadata =
    SearchQueryBuilder(simpleSearchRequest, analyzerFactory, searchBoostConfig).build()  // <-- passes class-level config
```

The `searchBoostConfig` is a constructor parameter of `QueryFactoryImpl`, not derived from the request. So the merge CANNOT happen in `SearchQueryBuilder` - it must happen in `QueryFactoryImpl.buildSearchQuery()` BEFORE passing to `SearchQueryBuilder`.

This is actually a simpler fix than the plan suggests - no changes needed to `SearchQueryBuilder` at all.

### Alternative Approaches Considered

1. **Pass override as separate param to SearchQueryBuilder** - More invasive, changes SearchQueryBuilder signature
2. **Make SearchQueryBuilder accept override in build()** - Still changes SearchQueryBuilder
3. **Merge in QueryFactoryImpl.buildSearchQuery()** - BEST: Minimal change, contained to one method

### Verification Notes

- The existing integration tests will validate behavior
- The plan's testing strategy is adequate
- Empty query handling via `handleEmptyQuery()` is correct - uses `searchIndex.recentlyUsedNotes()` which is separate from the boost config path

### Risk Assessment

- **Low risk:** Changes are additive (new fields with defaults)
- **Backward compatible:** All existing callers continue to work
- **Well-tested path:** Search infrastructure is heavily tested

### Implementation Notes for Implementer

1. The `copyWithOverrides()` should use Elvis operator (`?:`) for each field - this is idiomatic and clear
2. The `@Serializable` annotation on `SearchBoostConfigOverride` is needed for JSON serialization in API calls
3. Consider adding a unit test that directly verifies `searchBoostConfig.getBoostFor(NOTE_NAME_LOWERCASE_FOR_SEARCH)` returns 2.4f when override is applied - this tests the mechanism, not just behavior
