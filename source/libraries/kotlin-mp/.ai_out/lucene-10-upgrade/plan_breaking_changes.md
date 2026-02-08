# Lucene 10.3.1 - Breaking Changes Analysis

## Changes Affecting Thorg Codebase

### 1. IndexSearcher.doc() Removal ⚠️ **ACTION REQUIRED**

**Status**: BREAKING - Code change required

**Location**: `IndexSearcherImplJVM.kt:66`

**Migration**:
```kotlin
// OLD (Lucene 9.x):
val doc = searcher.doc(scoreDoc.doc)

// NEW (Lucene 10.x):
val doc = searcher.storedFields().document(scoreDoc.doc)
```

**Reason**: `IndexSearcher.doc()` removed to improve API clarity. Stored fields now accessed through dedicated `storedFields()` instance.

**Impact**: Minimal - single line change in one file

**Testing**: Covered by `LuceneSearchExecutorImplTest`

---

### 2. Classes Converted to Java Records ℹ️ **VERIFY**

**Status**: LOW IMPACT - Likely no changes needed

**Affected Classes**:
- `BooleanClause`
- `TotalHits`
- `IOContext`
- `MergeInfo`
- `FlushInfo`
- `CollectionStatistics`
- `TermStatistics`

**Migration**: Direct field access → accessor methods

**Thorg Usage Analysis**:
```kotlin
// Current usage in QueryFactory.kt, SearchIndexImpl.kt:
BooleanClause.Occur.SHOULD  // ✅ Enum access - unchanged
BooleanClause.Occur.MUST    // ✅ Enum access - unchanged
BooleanClause.Occur.FILTER  // ✅ Enum access - unchanged

// We use enum values, not Record fields - NO CHANGES NEEDED
```

**Verification**: Compile-time check sufficient

---

### 3. IOContext API Changes ℹ️ **NO IMPACT**

**Status**: NO IMPACT - Not used in affected way

**Changes**:
- `Directory.openChecksumInput()` no longer accepts `IOContext` parameter
- Boolean flags replaced with `ReadAdvice` enum

**Thorg Usage**: None identified in codebase search

**Action**: None

---

## Changes NOT Affecting Thorg

### Query Class Removals

**Removed**:
- `DocValuesFieldExistsQuery`
- `NormsFieldExistsQuery`
- `KnnVectorFieldExistsQuery`
- `CustomScoreQuery`
- `BoostedQuery`
- `BoostingQuery`

**Thorg Usage**: NONE ✅

**Consolidated Into**: `FieldExistsQuery`, `FunctionScoreQuery`

---

### Analysis Package Renames

**Change**: `lucene-analyzers-*` → `lucene-analysis-*`

**Thorg Status**: ✅ Already using correct naming

**Current dependencies** (libs.versions.toml):
```toml
lucene-core = { module = "org.apache.lucene:lucene-core", version.ref = "lucene" }
lucene-queryparser = { module = "org.apache.lucene:lucene-queryparser", version.ref = "lucene" }
lucene-analysis-common = { module = "org.apache.lucene:lucene-analysis-common", version.ref = "lucene" }
```

**Action**: None - already compliant

---

### Deprecated APIs (Non-Breaking)

**Deprecated but Still Functional**:
1. `IndexSearcher.search(Query, Collector)` → Use `CollectorManager`
2. `CheckIndex` parameters `-slow`/`-fast` → Use `-level X`
3. RegExp `~` complement syntax → Use `[^...]`

**Thorg Usage**: Not using these patterns

**Action**: Monitor for future deprecation

---

### Taxonomy Index Changes

**Change**: Doc values instead of stored fields for ord-to-path lookup

**Thorg Usage**: NONE (no taxonomy indexing used)

**Action**: None

---

### Vector & Faceting Changes

**Changes**:
- Vector values API refactored
- Facets behavior modified
- SortedSetDocValues.NO_MORE_ORDS removed

**Thorg Usage**: NONE (no vector search or faceting)

**Action**: None

---

### Automaton & RegExp Changes

**Changes**:
- AutomatonQuery no longer auto-determinizes
- RegExp complement syntax deprecated

**Thorg Usage**: Not using these features

**Action**: None

---

## Summary Table

| Breaking Change | Impact | Files Affected | Effort |
|----------------|--------|----------------|--------|
| IndexSearcher.doc() removal | HIGH | 1 file (IndexSearcherImplJVM.kt) | 5 min |
| Record conversions | LOW | Verify only | 5 min |
| IOContext changes | NONE | 0 files | 0 min |
| Query removals | NONE | 0 files | 0 min |
| Package renames | NONE | Already compliant | 0 min |
| Deprecated APIs | LOW | Monitor only | 0 min |
| **TOTAL** | **MINIMAL** | **1 file** | **~10 min** |

---

## Migration Confidence: HIGH

- Only 1 breaking change requires code modification
- Change is straightforward and well-documented
- Comprehensive test coverage exists
- Previous upgrade experience successful

## Recommendation

Proceed with direct upgrade. Breaking changes are minimal and well-understood.
