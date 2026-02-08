# Plan Review: Simplify AutoCompletionSearcher to Single Query with Boost Overrides

## Executive Summary

The plan correctly identifies the goal of simplifying AutoCompletionSearcher from 14 parallel queries to 1 single search. The overall approach of using boost overrides is sound and aligns with KISS principles. However, there is a **critical architectural issue**: the plan assumes `SearchQueryBuilder` can merge the override at construction time, but `SearchQueryBuilder` receives `searchBoostConfig` from `QueryFactoryImpl`, which holds it as a class-level dependency (not per-request). The plan needs a minor adjustment to flow the override correctly through `QueryFactoryImpl.buildSearchQuery()`.

## Critical Issues (BLOCKERS)

### Issue 1: Config Override Merge Location is Incorrect

- **Issue:** The plan states "The merge happens in `SearchQueryBuilder` constructor" but `SearchQueryBuilder` is instantiated by `QueryFactoryImpl`, which passes its `searchBoostConfig` field (set at construction time). The `SimpleSearchRequest` is passed to `SearchQueryBuilder`, but the boost config is passed separately from `QueryFactoryImpl`.

- **Impact:** As designed, the override in `SimpleSearchRequest` would be ignored because `SearchQueryBuilder` would receive the base config from `QueryFactoryImpl`, not the merged config.

- **Current code (QueryFactory.kt:290-291):**
  ```kotlin
  override fun buildSearchQuery(simpleSearchRequest: SimpleSearchRequest): QueryWithMetadata =
    SearchQueryBuilder(simpleSearchRequest, analyzerFactory, searchBoostConfig).build()
  ```

- **Recommendation:** The merge must happen in `QueryFactoryImpl.buildSearchQuery()` BEFORE passing to `SearchQueryBuilder`:
  ```kotlin
  override fun buildSearchQuery(simpleSearchRequest: SimpleSearchRequest): QueryWithMetadata {
    val effectiveConfig = searchBoostConfig.copyWithOverrides(simpleSearchRequest.searchBoostConfigOverride)
    return SearchQueryBuilder(simpleSearchRequest, analyzerFactory, effectiveConfig).build()
  }
  ```

  This is actually simpler than the plan suggests - no changes to `SearchQueryBuilder` are needed.

## Major Concerns

### Concern 1: Field Duplication in SearchBoostConfigOverride

- **Concern:** Creating `SearchBoostConfigOverride` as a separate data class with identical fields (but nullable) creates a maintenance burden. When new fields are added to `SearchBoostConfig`, developers must remember to add them to `SearchBoostConfigOverride` as well.

- **Why:** Violates DRY principle - knowledge of boost fields exists in two places.

- **Suggestion:** The plan already acknowledges this trade-off and the `copyWithOverrides()` method will fail to compile if fields don't match. This is acceptable as a compile-time safety measure. **APPROVED as-is** since compile-time exhaustive mapping provides safety net.

### Concern 2: Secondary Query Not Addressed

- **Concern:** The plan only addresses `buildSearchQuery()` but `buildSecondarySearchQuery()` also uses `SearchQueryBuilder`. Should secondary queries also support boost overrides?

- **Why:** Inconsistent behavior if callers expect overrides to apply to secondary queries too.

- **Suggestion:** For now, apply override to `buildSecondarySearchQuery()` as well (same pattern). The AutoCompletionSearcher simplified implementation does not use secondary queries, but having consistency is cleaner:
  ```kotlin
  override fun buildSecondarySearchQuery(simpleSearchRequest: SimpleSearchRequest): QueryWithMetadata {
    val effectiveConfig = searchBoostConfig.copyWithOverrides(simpleSearchRequest.searchBoostConfigOverride)
    return SearchQueryBuilder(simpleSearchRequest, analyzerFactory, effectiveConfig).buildSecondaryQuery()
  }
  ```

## Simplification Opportunities (PARETO)

### Opportunity 1: isEmpty() Helper Unnecessary

- **Current:** Plan includes `isEmpty()` helper that checks all 13 fields.
- **Simpler:** The `copyWithOverrides()` method already handles null override gracefully with early return `if (override == null) return this`. The individual field null checks via Elvis (`?:`) handle partial overrides.
- **Value:** Remove `isEmpty()` method entirely. Just check for `null` in `copyWithOverrides()`:
  ```kotlin
  fun copyWithOverrides(override: SearchBoostConfigOverride?): SearchBoostConfig {
    if (override == null) return this
    // ... Elvis-based field merging
  }
  ```
  The `isEmpty()` optimization (returning `this` when all fields are null) provides negligible benefit and adds code to maintain.

## Minor Suggestions

1. **Constants naming:** Consider moving `AUTO_COMPLETE_NOTE_NAME_BOOST` and `AUTO_COMPLETE_VISITED_DATE_SORT_THRESHOLD` to a dedicated object (e.g., `AutoCompletionSearcherDefaults`) to make them testable/overridable if needed later.

2. **Documentation:** Add KDoc to `SearchBoostConfigOverride` explaining its purpose as a partial override mechanism for per-request boost customization.

3. **Test coverage:** The testing strategy should include a test that verifies the override actually affects the Lucene query boost values. The existing integration tests test behavior but not the specific boost mechanism.

## Strengths

1. **Clear problem understanding** - Correctly identifies the 14 parallel queries as unnecessary complexity.

2. **Immutability preserved** - All data classes remain immutable, `copyWithOverrides()` creates new instances.

3. **Backward compatibility** - All new parameters default to null, existing callers unaffected.

4. **Clean separation** - `SearchBoostConfigOverride` as a separate class is cleaner than making `SearchBoostConfig` fields nullable.

5. **Correct simplification target** - The `AutoCompletionSearcherImpl` simplification is well-designed, removing all the parallel query infrastructure cleanly.

6. **Empty query behavior preserved** - Correctly keeps `handleEmptyQuery()` for recently visited notes.

7. **Phase ordering correct** - Implementation phases have correct dependency order.

## Verdict

- [ ] APPROVED
- [x] APPROVED WITH MINOR REVISIONS
- [ ] NEEDS REVISION
- [ ] REJECTED

### Required Revisions (must fix before implementation)

1. **Phase 6:** Update the plan to merge config in `QueryFactoryImpl.buildSearchQuery()` method, NOT in `SearchQueryBuilder` constructor. Update code snippet to:
   ```kotlin
   // In QueryFactoryImpl:
   override fun buildSearchQuery(simpleSearchRequest: SimpleSearchRequest): QueryWithMetadata {
     val effectiveConfig = searchBoostConfig.copyWithOverrides(simpleSearchRequest.searchBoostConfigOverride)
     return SearchQueryBuilder(simpleSearchRequest, analyzerFactory, effectiveConfig).build()
   }
   ```

2. **Phase 6:** Also update `buildSecondarySearchQuery()` with same pattern for consistency.

3. **Phase 1:** Consider removing `isEmpty()` method from `SearchBoostConfigOverride` - it adds complexity without proportional value.

### Implementation can proceed after these adjustments.
