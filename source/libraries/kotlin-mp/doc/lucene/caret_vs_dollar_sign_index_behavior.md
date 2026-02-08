# Caret (`^`) and Dollar (`$`) Anchor Behavior in Lucene Search

> **Date**: 2026-01-26
> **Status**: Investigation Complete - Awaiting Decision
> **Branch**: `investigate_partial_regex_usage`

## Summary

Users expect `^` (start anchor) and `$` (end anchor) to work like grep/regex, but the current implementation has inconsistent behavior:
- **Lookup requests**: `^`/`$` handled correctly via `WildcardMassager`
- **Primary search requests**: `^`/`$` stripped by analyzer (bug)

Additionally, `^` and `$` have **asymmetric performance characteristics** in Lucene.

---

## Current Implementation

### Code Flow

```
┌─────────────────────────────────────────────────────────────────────────────┐
│                           LOOKUP REQUEST                                     │
│  (WildcardMassager applied - works correctly)                               │
├─────────────────────────────────────────────────────────────────────────────┤
│  User: "^foo"                                                               │
│     ↓                                                                       │
│  WildcardMassager.massageLookupString("^foo")                               │
│     ↓                                                                       │
│  Result: "foo*" → WildcardQuery (matches from start)                        │
└─────────────────────────────────────────────────────────────────────────────┘

┌─────────────────────────────────────────────────────────────────────────────┐
│                         PRIMARY SEARCH REQUEST                               │
│  (WildcardMassager NOT applied - ^/$ stripped by analyzer)                  │
├─────────────────────────────────────────────────────────────────────────────┤
│  User: "^foo"                                                               │
│     ↓                                                                       │
│  SearchRequestConverterImpl.splitBySearchTermRules("^foo")                  │
│     ↓                                                                       │
│  valuesToMatch = ["^foo"]  (raw, NOT massaged)                              │
│     ↓                                                                       │
│  PhraseQueryStrategy.buildQuery("^foo", fieldName)                          │
│     ↓                                                                       │
│  NoteContentTextAnalyzer tokenizes "^foo"                                   │
│     ↓                                                                       │
│  WordDelimiterGraphFilter treats "^" as delimiter → STRIPS IT               │
│     ↓                                                                       │
│  Result: PhraseQuery for "foo" (anchor meaning lost!)                       │
└─────────────────────────────────────────────────────────────────────────────┘

┌─────────────────────────────────────────────────────────────────────────────┐
│                        SECONDARY SEARCH QUERY                                │
│  (WildcardMassager applied - works correctly)                               │
├─────────────────────────────────────────────────────────────────────────────┤
│  Triggered when primary returns < secondaryQueryResultThreshold             │
│     ↓                                                                       │
│  WildcardMassager.massageForSecondarySearchQuery(valuesToMatch)             │
│     ↓                                                                       │
│  "^foo" → "foo*" → WildcardQuery (matches from start)                       │
└─────────────────────────────────────────────────────────────────────────────┘
```

### WildcardMassager Transformation Rules

| Input | Output | Behavior |
|-------|--------|----------|
| `^foo` | `foo*` | Match from start (no leading wildcard) |
| `foo$` | `*foo` | Match to end (no trailing wildcard) |
| `^foo$` | `foo` | Exact match (no wildcards) |
| `foo` | `*foo*` | Grep-like (match anywhere) |
| `*foo` | `*foo` | Preserved as-is |
| `foo*` | `foo*` | Preserved as-is |

**Location**: `thorgCore/.../impl/WildcardMassager.kt`

---

## Performance Analysis

### Asymmetric Performance: `^` vs `$`

| Symbol | Lucene Equivalent | Performance | Reason |
|--------|-------------------|-------------|--------|
| `^foo` | `PrefixQuery` or `foo*` | **O(log n) + matches** | Term dictionary is sorted alphabetically; prefix lookup uses binary search |
| `foo$` | `*foo` (WildcardQuery) | **O(n)** | Must enumerate ALL terms to find suffix matches; no reverse index |

### Why `^` Is Fast

Lucene's term dictionary is stored in sorted order (like a B-tree). For prefix matching:
1. Binary search to find the first term starting with the prefix
2. Sequential scan until terms no longer match the prefix
3. This is what `PrefixQuery` does internally

### Why `$` Is Slow

There is no reverse index by default. To find terms ending with a suffix:
1. Must scan ALL terms in the index
2. Check each term for suffix match
3. Same performance as leading wildcard (`*term`)

### Lucene Query Types Comparison

| Query Type | Example | Use Case | Performance |
|------------|---------|----------|-------------|
| `PrefixQuery` | `foo*` | Start matching | Fast |
| `WildcardQuery` | `*foo*` | Pattern matching | Slow with leading `*` |
| `RegexpQuery` | `^foo`, `foo$` | Full regex | Depends on pattern |
| `TermQuery` | `foo` | Exact match | Fastest |

**Note**: `RegexpQuery` compiles to a deterministic finite automaton (DFA). Performance depends on the pattern:
- `^foo` → Optimized to prefix matching (fast)
- `foo$` → Must scan all terms (slow, same as `*foo`)

---

## Potential Solutions

### Option A: Unify with WildcardMassager

Apply `WildcardMassager` to primary query `valuesToMatch`.

**Pros**:
- Simple, consistent behavior across all query types
- Reuses existing code

**Cons**:
- Would change primary query from `PhraseQueryStrategy` to `WildCardQueryStrategy`
- May affect phrase matching behavior (multi-word queries)

**Complexity**: Low

### Option B: Detect and Use PrefixQuery for `^`

Detect `^foo` pattern in primary query and use `PrefixQuery` directly.

**Pros**:
- Optimal performance for `^` (most efficient possible)
- Can preserve `PhraseQueryStrategy` for non-anchored queries

**Cons**:
- Special case logic
- `$` still needs separate handling

**Complexity**: Medium

### Option C: Use RegexpQuery

Replace `WildcardQuery` with `RegexpQuery` for anchor patterns.

**Pros**:
- True regex semantics
- Handles edge cases correctly

**Cons**:
- No performance benefit over current approach
- More complex query construction
- `foo$` still slow

**Complexity**: Medium

### Option D: Reversed Field Index (for efficient `$`)

Store each searchable field twice: normal + reversed.

**Example**:
- Field `title`: "foobar"
- Field `title_reversed`: "raboof"
- Query `foobar$` → `PrefixQuery("raboof")` on reversed field

**Pros**:
- Both `^` and `$` become O(log n)
- Optimal performance

**Cons**:
- Doubles index size for affected fields
- Increased indexing time
- More complex query logic

**Complexity**: High

### Option E: Hybrid Approach (Recommended for 80/20)

1. For `^`: Use `PrefixQuery` (fast, simple)
2. For `$`: Keep `WildcardQuery("*foo")` (slow but acceptable if rare)
3. Apply to both primary and secondary queries consistently

**Pros**:
- Optimal performance for common case (`^`)
- No index size increase
- Consistent behavior

**Cons**:
- `$` remains slow (acceptable if usage is rare)

**Complexity**: Medium

---

## Relevant Code Locations

| File | Purpose |
|------|---------|
| `thorgCore/.../impl/WildcardMassager.kt` | `^`/`$` transformation logic |
| `thorgCore/.../impl/SearchRequestConverterImpl.kt` | Request conversion (where massage is/isn't applied) |
| `thorgCore/.../impl/query_strategy/PhraseQueryStrategy.kt` | Primary query strategy |
| `thorgCore/.../impl/query_strategy/WildCardQueryStrategy.kt` | Secondary query strategy |
| `thorgCore/.../impl/queryExecutor/QueryFactory.kt` | Query construction orchestration |
| `thorgCore/.../impl/analyzer/NoteContentTextAnalyzer.kt` | Analyzer that strips `^` |

---

## Decision Checklist

Before implementing, consider:

- [ ] Is `^` used more frequently than `$`? (If yes, optimize for `^` first)
- [ ] Should phrase matching work with anchors? (e.g., `^foo bar` = "starts with foo, followed by bar")
- [ ] Is the index size increase acceptable for Option D?
- [ ] Should lookup and search have identical `^`/`$` behavior?

---

## References

- [Lucene PrefixQuery](https://lucene.apache.org/core/9_0_0/core/org/apache/lucene/search/PrefixQuery.html)
- [Lucene WildcardQuery](https://lucene.apache.org/core/9_0_0/core/org/apache/lucene/search/WildcardQuery.html)
- [Lucene RegexpQuery](https://lucene.apache.org/core/9_0_0/core/org/apache/lucene/search/RegexpQuery.html)
- [Secondary Query](thorg://notes/89ipihnou0xz1dwmz38s7js)
