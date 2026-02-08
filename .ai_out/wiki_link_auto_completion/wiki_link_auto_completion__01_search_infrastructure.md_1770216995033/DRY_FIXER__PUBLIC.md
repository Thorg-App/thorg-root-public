# Phase 01: Search Infrastructure - DRY Analysis

## Summary

Analyzed the implemented code for DRY (Don't Repeat Yourself) violations. Found and fixed one knowledge duplication issue in `AutoCompletionSearcherImpl`. The reviewer's concern about `LookupQueryBuilder` vs `NoteNameLookupQueryBuilder` was evaluated and determined NOT to be a DRY violation.

---

## Analysis Results

### 1. LookupQueryBuilder vs NoteNameLookupQueryBuilder - NOT A DRY VIOLATION

**File:** `/usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/index/searchIndex/impl/queryExecutor/QueryFactory.kt`

The reviewer mentioned these two classes as a potential DRY opportunity. After careful analysis:

**LookupQueryBuilder:**
- Takes `WildcardLookupRequest` with `wildLookupStrings: List<String>` (pre-wildcarded strings)
- Iterates over the list adding multiple MUST clauses

**NoteNameLookupQueryBuilder:**
- Takes `NoteNameLookupRequest` with `lookupString: String` (raw string)
- Wraps the single string with wildcards: `*${lookupString.lowercase()}*`

**Why this is NOT knowledge duplication:**

The key question: "Would they change together or separately?"

- The wildcard string processing represents **different knowledge**:
  - `LookupQueryBuilder`: "Build query from pre-processed wildcard strings list"
  - `NoteNameLookupQueryBuilder`: "Build query from a single raw string wrapped with wildcards"
- The common filter application logic IS already DRY via shared extension functions: `addNamePrefixFilterIfExists`, `addUpdateDateFilterIfExists`, `addVisitedDateFilterIfExists`

**Verdict:** No change needed. The two builders have distinct responsibilities and the shared logic is already extracted.

---

### 2. Time Filter Configuration Duplication - FIXED

**File:** `/usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/search/autocomplete/AutoCompletionSearcherImpl.kt`

**Issue Found:**

The original code had 14 `QueryConfig` entries with the same time filter progression repeated for both `NAME_ONLY` and `FULL_SEARCH` tiers:

```kotlin
// BEFORE: Knowledge duplication
private val queryConfigs = listOf(
  // Tier 1: NAME_ONLY with filters
  QueryConfig(QueryTier.NAME_ONLY, FilterType.VISITED, PredefinedTimeFilter.SINCE_TODAY),
  QueryConfig(QueryTier.NAME_ONLY, FilterType.VISITED, PredefinedTimeFilter.SINCE_YESTERDAY),
  // ... 5 more NAME_ONLY entries

  // Tier 2: FULL_SEARCH with SAME filters (duplicated knowledge!)
  QueryConfig(QueryTier.FULL_SEARCH, FilterType.VISITED, PredefinedTimeFilter.SINCE_TODAY),
  QueryConfig(QueryTier.FULL_SEARCH, FilterType.VISITED, PredefinedTimeFilter.SINCE_YESTERDAY),
  // ... 5 more FULL_SEARCH entries
)
```

**Why this IS knowledge duplication:**

If a new time filter is added (e.g., `SINCE_2_WEEKS_AGO`), it must be added to BOTH tiers with the same pattern. The knowledge being duplicated is "the time filter progression for auto-completion queries".

**Fix Applied:**

Extracted the time filter progression into a single authoritative source:

```kotlin
// AFTER: Single source of truth for time filter progression
private data class TimeFilterConfig(
  val filterType: FilterType,
  val timeFilter: PredefinedTimeFilter?,
)

private val timeFilterProgression = listOf(
  TimeFilterConfig(FilterType.VISITED, PredefinedTimeFilter.SINCE_TODAY),
  TimeFilterConfig(FilterType.VISITED, PredefinedTimeFilter.SINCE_YESTERDAY),
  TimeFilterConfig(FilterType.VISITED, PredefinedTimeFilter.SINCE_1_WEEK_AGO),
  TimeFilterConfig(FilterType.VISITED, PredefinedTimeFilter.SINCE_1_MONTH_AGO),
  TimeFilterConfig(FilterType.UPDATED, PredefinedTimeFilter.SINCE_1_MONTH_AGO),
  TimeFilterConfig(FilterType.VISITED, PredefinedTimeFilter.SINCE_1_YEAR_AGO),
  TimeFilterConfig(FilterType.VISITED, null),
)

private val queryConfigs: List<QueryConfig> = buildList {
  // Tier 1: Name-only lookup
  timeFilterProgression.forEach { filterConfig ->
    add(QueryConfig(QueryTier.NAME_ONLY, filterConfig.filterType, filterConfig.timeFilter))
  }
  // Tier 2: Full search
  timeFilterProgression.forEach { filterConfig ->
    add(QueryConfig(QueryTier.FULL_SEARCH, filterConfig.filterType, filterConfig.timeFilter))
  }
}
```

**Benefits:**
- Adding a new time filter now requires only ONE change in `timeFilterProgression`
- Both tiers automatically get the new filter
- Clear documentation: "DRY: Adding a new filter here automatically applies it to both NAME_ONLY and FULL_SEARCH"

---

### 3. Other Files Analyzed - No DRY Issues

**NoteNameLookupRequest.kt:**
- Clean data class with no duplication
- Properly implements `CommonRetrieveRequest` interface

**QueryFactory.kt:**
- Filter application logic already extracted into shared extension functions
- Query builders have distinct responsibilities

---

## Build Verification

```
cd source/libraries/kotlin-mp && ./gradlew buildLibs
# Exit code: 0 (SUCCESS)

./gradlew singleJvmTestAuto -PtestClass="com.thorg.core.search.autocomplete.AutoCompletionSearcherIntegTest"
# Exit code: 0 (SUCCESS)
```

---

## Files Changed

| File | Change |
|------|--------|
| `source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/search/autocomplete/AutoCompletionSearcherImpl.kt` | Extracted `timeFilterProgression` to eliminate knowledge duplication |

---

## Verdict

**DRY Review Complete**

- 1 knowledge duplication issue found and fixed
- 1 potential issue analyzed and determined to NOT be a violation
- All tests pass
