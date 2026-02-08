# PLANNER Public Context - Lucene 10.3.1 Upgrade

## Executive Summary

**Upgrade Path**: Lucene 9.12.3 → 10.3.1 (Direct upgrade, single commit)

**Effort Estimate**: 1-1.5 hours
- Implementation: 30-45 minutes
- Testing: 30 minutes

**Risk Level**: LOW

**Confidence Level**: VERY HIGH

## High-Level Approach

### Strategy: Direct Single-Commit Upgrade

**Rationale**: 
- Only 2 lines of code require changes
- Clear migration path from official Lucene documentation
- Previous successful upgrade experience (7.3.0 → 9.12.3)
- Aligns with PARETO principle (simple solution, high value)
- Follows KISS principle (minimal complexity)

### Why Not Phased?
- Phased approach adds unnecessary complexity
- Changes are atomic and well-understood
- Comprehensive test coverage catches regressions
- Easy revert if needed (single commit)

## Key Decisions

### 1. Breaking Changes Impact

**CRITICAL - Requires Code Changes (2 locations)**:
- `IndexSearcher.doc()` removed → use `storedFields().document()`
  - Production code: `IndexSearcherImplJVM.kt:66`
  - Test code: `LuceneSearchExecutorImplTest.kt:74`

**VERIFIED - No Changes Needed**:
- ✅ IndexSearcher.search() API (using non-deprecated overloads)
- ✅ Record conversions (already using accessor methods)
- ✅ Analysis packages (already using correct names)
- ✅ Query classes (not using removed classes)
- ✅ IOContext (not using affected methods)

### 2. Prerequisites Status

**All Prerequisites Met**:
- ✅ Java 21 upgrade complete (libs.versions.toml:17)
- ✅ Multi-Release JAR manifest configured (thorgServer/build.gradle.kts)
- ✅ Previous Lucene upgrade successful (9.12.3 working)
- ✅ Comprehensive test coverage exists

### 3. Implementation Scope

**Version Update**: 1 file, 1 line
- `gradle/libs.versions.toml:45`: `lucene = "9.12.3"` → `"10.3.1"`

**API Migration**: 2 files, 2 locations
- Production: `IndexSearcherImplJVM.kt:66`
- Test: `LuceneSearchExecutorImplTest.kt:74`

**Documentation**: Update commit message, plan docs

## Benefits

### Performance Improvements (from Lucene 10.3.x)
- Disjunctions of term queries: 77% to 4x faster
- Conjunctions of term queries: 38% to 5x faster
- Filtered disjunctions: 2.5x to 4x faster
- Java 21 Vector API (SIMD) automatic optimizations
- Improved memory management via FFM API

### Maintenance Benefits
- Latest security patches
- Active development and community support
- Clear upgrade path for future versions
- Unblocks future Lucene 11.x upgrades

## Testing Strategy

### Layered Testing Approach

**Phase 1: Compilation Verification**
```bash
./gradlew thorgCore:compileKotlinJvm thorgCore:compileTestKotlinJvm
```

**Phase 2: Targeted Unit Tests**
```bash
./gradlew singleJvmTestAuto -PtestClass="com.thorg.core.index.searchIndex.impl.LuceneSearchExecutorImplTest"
```

**Phase 3: Full Test Suite**
```bash
export ASGARD_RUN_INTEG_TESTS=true
./gradlew jvmTest 2>&1 | tee .tmp/lucene-10-test-output.txt
```

**Phase 4: Full Build Verification**
```bash
./gradlew buildLibs
```

### Test Coverage

**Unit Tests** (verify API changes):
- `LuceneSearchExecutorImplTest` - directly tests affected code
- `FileNameAnalyzerTest` - analyzer behavior
- `NoteContentTextAnalyzerBehaviorTest` - tokenization
- `WhitespaceExactAnalyzerBehaviorTest` - tokenization

**Integration Tests** (verify end-to-end):
- Search index integration tests
- Full kernel tests with search functionality
- Note indexing and retrieval

**Confidence**: HIGH - Previous upgrade (9.12.3) passed all tests successfully

## Risk Assessment

### Identified Risks

**1. Subtle Tokenization Changes**
- **Probability**: LOW
- **Impact**: MEDIUM (search results might differ)
- **Mitigation**: Comprehensive analyzer tests will catch differences
- **Note**: No index compatibility needed (rebuilt on startup)

**2. Unexpected API Behavioral Changes**
- **Probability**: VERY LOW
- **Impact**: MEDIUM
- **Mitigation**: Integration tests exercise realistic workloads

**3. Performance Regressions**
- **Probability**: VERY LOW (Lucene 10.3.x has improvements)
- **Impact**: LOW
- **Mitigation**: Integration tests include realistic data

### Risk Mitigation Factors

**Strong Mitigations**:
- ✅ Official Apache Lucene migration guide followed
- ✅ All breaking changes documented and verified
- ✅ Previous successful upgrade experience
- ✅ Comprehensive test coverage (unit + integration)
- ✅ Clean revert path (single commit)
- ✅ Index rebuilt on startup (no compatibility concerns)

## Timeline

**Implementation**: 30-45 minutes
1. Update version number (1 min)
2. Fix storedFields() calls (5 min)
3. Update mock setup in tests (5 min)
4. Local compilation check (2 min)
5. Initial test run (5 min)
6. Review/refinement (10-20 min)

**Testing**: 30 minutes
1. Targeted unit tests (5 min)
2. Full test suite (20 min)
3. Review output (5 min)

**Documentation**: 5 minutes
1. Commit message
2. Update planning docs

**Total**: 1-1.5 hours

## Open Questions

**NONE** - All prerequisites verified, clear migration path identified.

## Recommendation

**PROCEED WITH IMPLEMENTATION**

This upgrade is:
- **Low-risk**: Minimal code changes, well-tested path
- **High-value**: Performance improvements, security patches, maintenance benefits
- **Well-prepared**: All prerequisites met, comprehensive plan ready
- **PARETO-aligned**: Simple approach, maximum value
- **KISS-compliant**: Direct upgrade, no unnecessary complexity

**Next Step**: Begin implementation following the detailed plan in supporting documents.
