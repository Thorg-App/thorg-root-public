# Lucene 10.3.1 Upgrade - Implementation Checklist

## Overview
Direct upgrade from Lucene 9.12.3 → 10.3.1
- **Files to modify**: 3 (1 version file, 2 code files)
- **Estimated time**: 30-45 minutes
- **Risk**: LOW

## Pre-Implementation Checklist

### Prerequisites Verification
- [ ] Verify current branch: `lucene-10` (or create from `master`)
- [ ] Verify working directory is clean: `git status`
- [ ] Verify Java 21 in use: `java -version`
- [ ] Verify current Lucene version: check `gradle/libs.versions.toml:45` shows `9.12.3`

### Preparation
- [ ] Create feature branch (if not already on `lucene-10`)
- [ ] Read official migration guide: https://lucene.apache.org/core/10_0_0/MIGRATE.html
- [ ] Review this plan and all supporting docs

## Implementation Steps

### Step 1: Update Version (1 minute)

**File**: `gradle/libs.versions.toml`

**Action**: Update line 45
```toml
# BEFORE:
lucene = "9.12.3"

# AFTER:
lucene = "10.3.1"
```

**Verification**:
- [ ] Line 45 updated to `lucene = "10.3.1"`
- [ ] No other version changes made
- [ ] File saved

### Step 2: Fix Production Code (5 minutes)

**File**: `thorgCore/src/jvmMain/kotlin/com/thorg/core/index/searchIndex/impl/IndexSearcherImplJVM.kt`

**Action**: Update method `toIdScorePairs` (lines 60-75)

**BEFORE** (line 66):
```kotlin
internal fun toIdScorePairs(
  hits: TopDocs,
  searcher: LuceneLibIndexSearcher,
): List<IdAndScorePair> {
  val results =
    hits.scoreDocs.map { scoreDoc ->
      val doc = searcher.doc(scoreDoc.doc)  // ← THIS LINE CHANGES

      IdAndScorePair(
        doc.get(IndexDocumentFieldName.NOTE_ID.fieldName),
        score = scoreDoc.score.toDouble(),
      )
    }

  return results
}
```

**AFTER**:
```kotlin
internal fun toIdScorePairs(
  hits: TopDocs,
  searcher: LuceneLibIndexSearcher,
): List<IdAndScorePair> {
  val storedFields = searcher.storedFields()  // ← NEW LINE
  val results =
    hits.scoreDocs.map { scoreDoc ->
      val doc = storedFields.document(scoreDoc.doc)  // ← MODIFIED LINE

      IdAndScorePair(
        doc.get(IndexDocumentFieldName.NOTE_ID.fieldName),
        score = scoreDoc.score.toDouble(),
      )
    }

  return results
}
```

**Key Changes**:
1. Add line before `hits.scoreDocs.map`: `val storedFields = searcher.storedFields()`
2. Change `searcher.doc(scoreDoc.doc)` to `storedFields.document(scoreDoc.doc)`

**Reasoning**:
- `IndexSearcher.doc()` removed in Lucene 10
- New API: call `storedFields()` once, reuse for multiple documents
- More efficient (follows Lucene 10 thread-confinement design)

**Verification**:
- [ ] `storedFields` variable added before map
- [ ] `.doc()` call replaced with `storedFields.document()`
- [ ] Indentation preserved
- [ ] No other changes to method
- [ ] File saved

### Step 3: Fix Test Code (5 minutes)

**File**: `thorgCore/src/jvmTest/kotlin/com/thorg/core/index/searchIndex/impl/LuceneSearchExecutorImplTest.kt`

**Action**: Update `mockDocsForScoreDocs` function (lines 67-76)

**BEFORE**:
```kotlin
fun mockDocsForScoreDocs(
  mockDocInfo: List<MockDocInfo>,
  mockSearcher: IndexSearcher,
): List<ScoreDoc> =
  mockDocInfo.map { info ->
    val mockDoc = mock<Document>()
    every { mockDoc.get(IndexDocumentFieldName.NOTE_ID.fieldName) } returns info.noteId
    every { mockSearcher.doc(info.docId) } returns mockDoc  // ← THIS LINE CHANGES
    ScoreDoc(info.docId, info.score)
  }
```

**AFTER**:
```kotlin
fun mockDocsForScoreDocs(
  mockDocInfo: List<MockDocInfo>,
  mockSearcher: IndexSearcher,
): List<ScoreDoc> =
  mockDocInfo.map { info ->
    val mockDoc = mock<Document>()
    every { mockDoc.get(IndexDocumentFieldName.NOTE_ID.fieldName) } returns info.noteId
    
    // Mock the new storedFields() API
    val mockStoredFields = mock<StoredFields>()
    every { mockStoredFields.document(info.docId) } returns mockDoc
    every { mockSearcher.storedFields() } returns mockStoredFields
    
    ScoreDoc(info.docId, info.score)
  }
```

**Key Changes**:
1. Remove line: `every { mockSearcher.doc(info.docId) } returns mockDoc`
2. Add new mock setup for `StoredFields`:
   ```kotlin
   val mockStoredFields = mock<StoredFields>()
   every { mockStoredFields.document(info.docId) } returns mockDoc
   every { mockSearcher.storedFields() } returns mockStoredFields
   ```

**Reasoning**:
- Test must match new production API
- Mock the intermediate `StoredFields` object
- Setup mock to return it from `storedFields()` call

**Note**: May need to add import:
```kotlin
import org.apache.lucene.index.StoredFields
```

**Verification**:
- [ ] Old `mockSearcher.doc()` mock removed
- [ ] New `StoredFields` mock added
- [ ] Import for `StoredFields` added if needed
- [ ] Indentation preserved
- [ ] File saved

### Step 4: Quick Compilation Check (2 minutes)

**Commands**:
```bash
# Compile production code
./gradlew thorgCore:compileKotlinJvm

# Compile test code
./gradlew thorgCore:compileTestKotlinJvm
```

**Verification**:
- [ ] Production code compiles without errors
- [ ] Test code compiles without errors
- [ ] No deprecation warnings for changed code
- [ ] Review any unexpected warnings

**If compilation fails**:
1. Review error messages carefully
2. Check for typos in changes
3. Verify imports are correct
4. Refer to Lucene 10 API docs if needed

## Post-Implementation Checklist

### Code Review
- [ ] All changes match the plan exactly
- [ ] No unintended modifications
- [ ] Code style consistent with existing code
- [ ] Comments updated if needed (unlikely for this change)

### Ready for Testing
- [ ] All files saved
- [ ] Compilation successful
- [ ] No uncommitted unrelated changes
- [ ] Ready to proceed to testing phase

## Troubleshooting

### Common Issues

**Issue**: `Cannot find symbol: storedFields()`
- **Cause**: Version not updated correctly
- **Fix**: Verify `gradle/libs.versions.toml` has `lucene = "10.3.1"`
- **Fix**: Run `./gradlew --refresh-dependencies`

**Issue**: `Cannot resolve import StoredFields`
- **Cause**: Import not added in test file
- **Fix**: Add `import org.apache.lucene.index.StoredFields`

**Issue**: Mock setup not working in tests
- **Cause**: Incorrect mock configuration
- **Fix**: Verify both `storedFields()` and `document()` are mocked
- **Fix**: Check mock returns are in correct order

**Issue**: Compilation errors in other files
- **Cause**: Gradle cache issue or unexpected breaking change
- **Fix**: Run `./gradlew clean`
- **Fix**: Review files showing errors against Lucene 10 migration guide

## Rollback Plan

If implementation fails:

1. **Discard changes**:
   ```bash
   git checkout -- gradle/libs.versions.toml
   git checkout -- thorgCore/src/jvmMain/kotlin/com/thorg/core/index/searchIndex/impl/IndexSearcherImplJVM.kt
   git checkout -- thorgCore/src/jvmTest/kotlin/com/thorg/core/index/searchIndex/impl/LuceneSearchExecutorImplTest.kt
   ```

2. **Verify rollback**:
   ```bash
   ./gradlew thorgCore:compileKotlinJvm
   ```

3. **Investigate issue before retry**

## Next Steps

After successful implementation:
→ Proceed to **02_testing_plan.md**
