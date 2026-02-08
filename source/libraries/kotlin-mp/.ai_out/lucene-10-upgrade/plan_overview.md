# Lucene 10.3.1 Upgrade - Plan Overview

## Executive Summary

Upgrade Apache Lucene from **9.12.3 → 10.3.1** to leverage Java 21 features and latest improvements.

## Strategic Alignment

### PARETO Principle (80/20)
- **Effort**: Minimal (~1-2 hours)
- **Value**: High (Java 21 optimizations, latest security/bug fixes)
- **Approach**: Direct upgrade (SIMPLE solution)

### Prerequisites Met
✅ **Java 21** - Recently upgraded (unblocks Lucene 10.x)  
✅ **Multi-Release JAR** - Manifest already configured  
✅ **Previous experience** - Successful 7.3.0→9.12.3 upgrade completed  
✅ **Test coverage** - Comprehensive integration and unit tests exist

## High-Level Approach

### Phase 1: Version Update
Update `gradle/libs.versions.toml`:
```
lucene = "9.12.3"  →  lucene = "10.3.1"
```

### Phase 2: API Migration
**Single breaking change** affecting codebase:
- File: `IndexSearcherImplJVM.kt:66`
- Change: `searcher.doc(scoreDoc.doc)` → `searcher.storedFields().document(scoreDoc.doc)`
- Reason: `IndexSearcher.doc()` removed in Lucene 10

### Phase 3: Verification
1. Compile all modules
2. Run integration tests (`NoteUpdatesSanityCheckIntegTest`)
3. Run unit tests (`LuceneSearchExecutorImplTest`, analyzer tests)
4. Verify search functionality

## Key Benefits

### Performance
- **Vector API** optimizations (SIMD on x86 AVX2, ARM NEON)
- **FFM API** for efficient native calls (posix_madvise)
- Improved indexing and search performance

### Maintenance
- Latest security patches
- Active development branch
- Hundreds of bug fixes since 9.12.3

### Future-Proofing
- Aligned with Java 21 ecosystem
- Foundation for future Lucene updates

## Risk Assessment: LOW

| Risk Category | Level | Mitigation |
|--------------|-------|------------|
| **Breaking Changes** | LOW | Only 1 API change affects codebase |
| **Test Coverage** | LOW | Comprehensive tests exist |
| **Regression** | LOW | Previous upgrade successful |
| **Dependencies** | NONE | All dependencies compatible |

## Implementation Strategy

### Recommended: Direct Upgrade
- **Commits**: 1-2 focused commits
- **Time**: 1-2 hours total
- **Rollback**: Simple (version revert)

**Rationale**: KISS principle - minimal changes warrant simple approach

### Rejected: Phased Approach
- **Why rejected**: Over-engineering for scope
- **Against**: PARETO principle

## Success Criteria

1. ✅ All tests passing
2. ✅ No compilation errors
3. ✅ Search functionality verified
4. ✅ Index creation/updates work
5. ✅ Clean commit history

## Timeline Estimate

- **Planning**: Complete (this document)
- **Implementation**: 30-45 minutes
- **Testing**: 30 minutes
- **Documentation**: 15 minutes
- **Total**: 1-2 hours

## Dependencies

None - Java 21 upgrade already completed.

## Next Steps

Proceed to implementation with confidence. All prerequisites met, clear migration path identified, minimal code changes required.
