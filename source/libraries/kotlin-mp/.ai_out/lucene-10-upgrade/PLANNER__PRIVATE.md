# PLANNER Private Context - Lucene 10.3.1 Upgrade (UPDATED)

## Research Summary (Updated)

### Context Discovery
- **Previous upgrade**: 7.3.0 → 9.12.3 (completed, branch merged)
- **Current version**: 9.12.3 (verified in libs.versions.toml:45)
- **Target version**: 10.3.1
- **Java version**: 21 (upgraded from 17, verified in libs.versions.toml:17)
- **Blocker removed**: Java 21 upgrade unblocks Lucene 10.x

### Comprehensive Breaking Changes Analysis

#### CRITICAL - Must Fix (2 locations)
1. **IndexSearcher.doc() → storedFields().document()**
   - **File 1**: `IndexSearcherImplJVM.kt:66`
     ```kotlin
     val doc = searcher.doc(scoreDoc.doc)
     // MUST CHANGE TO:
     val doc = searcher.storedFields().document(scoreDoc.doc)
     ```
   - **File 2**: `LuceneSearchExecutorImplTest.kt:74` (mock setup)
     ```kotlin
     every { mockSearcher.doc(info.docId) } returns mockDoc
     // MUST CHANGE TO:
     every { mockSearcher.storedFields().document(info.docId) } returns mockDoc
     ```
   - **Why**: `IndexSearcher.doc()` removed in Lucene 10
   - **Impact**: Compilation failure if not fixed

#### VERIFIED - No Action Needed
1. **IndexSearcher.search() API**
   - Current usage (lines 47, 49): `searcher.search(query, maxResults [, sort])`
   - ✅ This overload is **NOT deprecated** - only `search(Query, Collector)` is
   - No changes needed

2. **Record Conversions**
   - `TotalHits` already used correctly (test file:89, 109)
   - Field access via methods already in place
   - ✅ No changes needed

3. **Removed Query Classes**
   - Grep confirmed: NO usage of DocValuesFieldExistsQuery, NormsFieldExistsQuery
   - ✅ No changes needed

4. **Analysis Packages**
   - Current imports use correct names: `org.apache.lucene.analysis.*`
   - ✅ Already compliant with Lucene 10 naming

5. **IOContext**
   - No usage of `Directory.openChecksumInput()` found in codebase
   - ✅ No changes needed

### Code Impact Assessment

**Files requiring changes**: 2
1. `thorgCore/src/jvmMain/kotlin/com/thorg/core/index/searchIndex/impl/IndexSearcherImplJVM.kt` (line 66)
2. `thorgCore/src/jvmTest/kotlin/com/thorg/core/index/searchIndex/impl/LuceneSearchExecutorImplTest.kt` (line 74)

**Files NOT requiring changes**: 20 (all other Lucene-using files)

### Multi-Release JAR Verification

Checked `thorgServer/build.gradle.kts` - confirmed manifest attribute present:
```kotlin
manifest {
    attributes("Multi-Release" to "true")
}
```
✅ Already configured for Lucene 9.12.3+, will remain for 10.3.1

### Java 21 Features in Lucene 10

**Automatic optimizations** (no code changes):
- Vector API for SIMD operations
- FFM API for native calls (posix_madvise)
- Performance improvements for vector search
- Better memory management

### Test Coverage Verification

**Existing tests that will verify upgrade**:
1. **Unit tests**:
   - `LuceneSearchExecutorImplTest` - directly tests affected code
   - `FileNameAnalyzerTest` - analyzer behavior
   - `NoteContentTextAnalyzerBehaviorTest` - tokenization
   - `WhitespaceExactAnalyzerBehaviorTest` - tokenization

2. **Integration tests** (via ASGARD_RUN_INTEG_TESTS):
   - Search index integration tests
   - Full kernel tests with search

**Test execution plan**:
```bash
# 1. Quick compilation check
./gradlew thorgCore:compileKotlinJvm thorgCore:compileTestKotlinJvm

# 2. Unit tests (fast)
./gradlew singleJvmTestAuto -PtestClass="com.thorg.core.index.searchIndex.impl.LuceneSearchExecutorImplTest"

# 3. Full JVM tests (comprehensive)
export ASGARD_RUN_INTEG_TESTS=true
./gradlew jvmTest 2>&1 | tee .tmp/lucene-10-test-output.txt
```

### Complexity Assessment - CONFIRMED SIMPLE

**PARETO: 80% value, 20% effort**:
1. Update version: 1 line (libs.versions.toml:45)
2. Fix `.doc()` calls: 2 lines (production + test)
3. Run tests: ~5 minutes
4. Documentation: ~5 minutes

**Estimated effort**: 30-45 minutes implementation + 30 minutes testing = **1-1.5 hours**

### Risk Assessment - LOW

**Risks mitigated**:
1. ✅ Previous upgrade experience (9.12.3) successful
2. ✅ Comprehensive test coverage exists
3. ✅ All breaking changes identified and understood
4. ✅ Minimal API surface area affected
5. ✅ No backward compatibility needed (index rebuilt on startup)

**Remaining risks**:
1. **Subtle tokenization changes**: LOW probability
   - Mitigation: Comprehensive analyzer tests will catch
2. **Performance regressions**: VERY LOW
   - Lucene 10.3.x has significant performance improvements
   - Mitigation: Integration tests run realistic workloads

### Approach Decision - CONFIRMED

**RECOMMENDED: Direct Single-Commit Upgrade**
- Aligns with KISS principle
- Minimal changes = minimal risk
- Clear atomic commit
- Easy to revert if needed

**REJECTED: Phased approach**
- Unnecessary for 2 line changes
- Violates PARETO principle
- Adds complexity without value

### Implementation Plan Details

#### Step 1: Update Version (1 minute)
File: `gradle/libs.versions.toml`
Line: 45
Change: `lucene = "9.12.3"` → `lucene = "10.3.1"`

#### Step 2: Fix storedFields() API (5 minutes)

**File 1**: `thorgCore/src/jvmMain/kotlin/com/thorg/core/index/searchIndex/impl/IndexSearcherImplJVM.kt`
```kotlin
// Line 60-75, change line 66:
internal fun toIdScorePairs(
  hits: TopDocs,
  searcher: LuceneLibIndexSearcher,
): List<IdAndScorePair> {
  val results =
    hits.scoreDocs.map { scoreDoc ->
      // OLD: val doc = searcher.doc(scoreDoc.doc)
      val storedFields = searcher.storedFields()
      val doc = storedFields.document(scoreDoc.doc)

      IdAndScorePair(
        doc.get(IndexDocumentFieldName.NOTE_ID.fieldName),
        score = scoreDoc.score.toDouble(),
      )
    }

  return results
}
```

**File 2**: `thorgCore/src/jvmTest/kotlin/com/thorg/core/index/searchIndex/impl/LuceneSearchExecutorImplTest.kt`
```kotlin
// Line 67-76, change line 74:
fun mockDocsForScoreDocs(
  mockDocInfo: List<MockDocInfo>,
  mockSearcher: IndexSearcher,
): List<ScoreDoc> =
  mockDocInfo.map { info ->
    val mockDoc = mock<Document>()
    every { mockDoc.get(IndexDocumentFieldName.NOTE_ID.fieldName) } returns info.noteId
    // OLD: every { mockSearcher.doc(info.docId) } returns mockDoc
    val mockStoredFields = mock<StoredFields>()
    every { mockStoredFields.document(info.docId) } returns mockDoc
    every { mockSearcher.storedFields() } returns mockStoredFields
    ScoreDoc(info.docId, info.score)
  }
```

#### Step 3: Verification (30 minutes)
1. Compilation check (2 min)
2. Unit test run (5 min)
3. Full JVM test suite (20 min)
4. Review test output (3 min)

#### Step 4: Documentation (5 minutes)
Update commit message, any relevant docs

### Open Questions - NONE

All prerequisites verified:
- ✅ Java 21 ready
- ✅ Multi-Release manifest configured
- ✅ All breaking changes identified
- ✅ Test coverage verified
- ✅ Migration path clear

## Planning Confidence: VERY HIGH

This upgrade is:
- **Well-researched**: Official migration guide reviewed
- **Well-scoped**: Exact code locations identified
- **Well-tested**: Comprehensive test suite ready
- **Low-risk**: Minimal changes, previous success
- **High-value**: Performance improvements, latest security patches

## Next Steps

**READY FOR IMPLEMENTATION**
- All information gathered
- Plan is detailed and actionable
- No blockers identified
- Conservative estimates provided
