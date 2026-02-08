# Lucene 10.3.1 Upgrade - Quick Reference Card

**Use this for**: Quick lookup during implementation

## What's Changing

### Version
```toml
# gradle/libs.versions.toml:45
lucene = "9.12.3"  →  lucene = "10.3.1"
```

### API Changes (2 locations)

#### Location 1: Production Code
**File**: `thorgCore/src/jvmMain/kotlin/com/thorg/core/index/searchIndex/impl/IndexSearcherImplJVM.kt`

**Line**: 60-75 (specifically line 66)

```kotlin
// BEFORE (Lucene 9)
internal fun toIdScorePairs(
  hits: TopDocs,
  searcher: LuceneLibIndexSearcher,
): List<IdAndScorePair> {
  val results =
    hits.scoreDocs.map { scoreDoc ->
      val doc = searcher.doc(scoreDoc.doc)  // ← REMOVE THIS
      
      IdAndScorePair(
        doc.get(IndexDocumentFieldName.NOTE_ID.fieldName),
        score = scoreDoc.score.toDouble(),
      )
    }
  return results
}

// AFTER (Lucene 10)
internal fun toIdScorePairs(
  hits: TopDocs,
  searcher: LuceneLibIndexSearcher,
): List<IdAndScorePair> {
  val storedFields = searcher.storedFields()  // ← ADD THIS
  val results =
    hits.scoreDocs.map { scoreDoc ->
      val doc = storedFields.document(scoreDoc.doc)  // ← CHANGE THIS
      
      IdAndScorePair(
        doc.get(IndexDocumentFieldName.NOTE_ID.fieldName),
        score = scoreDoc.score.toDouble(),
      )
    }
  return results
}
```

#### Location 2: Test Code
**File**: `thorgCore/src/jvmTest/kotlin/com/thorg/core/index/searchIndex/impl/LuceneSearchExecutorImplTest.kt`

**Line**: 67-76 (specifically line 74)

```kotlin
// BEFORE (Lucene 9)
fun mockDocsForScoreDocs(
  mockDocInfo: List<MockDocInfo>,
  mockSearcher: IndexSearcher,
): List<ScoreDoc> =
  mockDocInfo.map { info ->
    val mockDoc = mock<Document>()
    every { mockDoc.get(IndexDocumentFieldName.NOTE_ID.fieldName) } returns info.noteId
    every { mockSearcher.doc(info.docId) } returns mockDoc  // ← REMOVE THIS
    ScoreDoc(info.docId, info.score)
  }

// AFTER (Lucene 10)
fun mockDocsForScoreDocs(
  mockDocInfo: List<MockDocInfo>,
  mockSearcher: IndexSearcher,
): List<ScoreDoc> =
  mockDocInfo.map { info ->
    val mockDoc = mock<Document>()
    every { mockDoc.get(IndexDocumentFieldName.NOTE_ID.fieldName) } returns info.noteId
    
    // ← ADD THESE 3 LINES
    val mockStoredFields = mock<StoredFields>()
    every { mockStoredFields.document(info.docId) } returns mockDoc
    every { mockSearcher.storedFields() } returns mockStoredFields
    
    ScoreDoc(info.docId, info.score)
  }
```

**Import needed** (add if missing):
```kotlin
import org.apache.lucene.index.StoredFields
```

## Quick Commands

### Implementation
```bash
# 1. Update version
vim gradle/libs.versions.toml  # Line 45: 9.12.3 → 10.3.1

# 2. Update production code
vim thorgCore/src/jvmMain/kotlin/com/thorg/core/index/searchIndex/impl/IndexSearcherImplJVM.kt

# 3. Update test code
vim thorgCore/src/jvmTest/kotlin/com/thorg/core/index/searchIndex/impl/LuceneSearchExecutorImplTest.kt

# 4. Compile check
./gradlew thorgCore:compileKotlinJvm thorgCore:compileTestKotlinJvm
```

### Testing
```bash
# Quick test (5 min)
./gradlew singleJvmTestAuto -PtestClass="com.thorg.core.index.searchIndex.impl.LuceneSearchExecutorImplTest"

# Full test suite (20 min)
export ASGARD_RUN_INTEG_TESTS=true
./gradlew jvmTest 2>&1 | tee .tmp/lucene-10-test-output.txt
```

### Commit
```bash
git add gradle/libs.versions.toml
git add thorgCore/src/jvmMain/kotlin/com/thorg/core/index/searchIndex/impl/IndexSearcherImplJVM.kt
git add thorgCore/src/jvmTest/kotlin/com/thorg/core/index/searchIndex/impl/LuceneSearchExecutorImplTest.kt

git commit -m "Upgrade Lucene from 9.12.3 to 10.3.1

## Changes
- Version update in gradle/libs.versions.toml
- Migrated from IndexSearcher.doc() to storedFields().document()
- Updated test mocks for new API

## Verification
- ✅ All unit tests pass
- ✅ All integration tests pass
- ✅ Full build successful

## Benefits
- Performance: 38% to 4x faster queries
- Java 21 Vector API optimizations
- Latest security patches

🤖 Generated with [Claude Code](https://claude.com/claude-code)

Co-Authored-By: Claude <noreply@anthropic.com>"
```

## Verification Checklist

### After Implementation
- [ ] Only 3 files modified (`git status`)
- [ ] Changes match this reference exactly (`git diff`)
- [ ] No typos or syntax errors
- [ ] Compilation successful

### After Testing
- [ ] All targeted tests pass
- [ ] All Lucene unit tests pass
- [ ] Full test suite passes
- [ ] No new failures introduced

### After Commit
- [ ] Commit includes all 3 files
- [ ] Commit message is clear
- [ ] Tests still pass
- [ ] Ready for PR/merge

## Common Issues & Fixes

| Issue | Fix |
|-------|-----|
| Can't find `storedFields()` | Verify version is `10.3.1` in toml file |
| Can't import `StoredFields` | Add: `import org.apache.lucene.index.StoredFields` |
| Mock not working in tests | Verify both `storedFields()` and `document()` are mocked |
| Other files showing errors | Run `./gradlew clean` then retry |
| Tests hanging | Check for incorrect thread-confined API usage |

## Rollback
```bash
git checkout -- gradle/libs.versions.toml
git checkout -- thorgCore/src/jvmMain/kotlin/com/thorg/core/index/searchIndex/impl/IndexSearcherImplJVM.kt
git checkout -- thorgCore/src/jvmTest/kotlin/com/thorg/core/index/searchIndex/impl/LuceneSearchExecutorImplTest.kt
./gradlew thorgCore:compileKotlinJvm  # Verify rollback
```

## Time Estimate

| Phase | Time |
|-------|------|
| Implementation | 10-15 min |
| Compilation check | 2 min |
| Testing | 25-30 min |
| Commit | 3-5 min |
| **TOTAL** | **40-52 min** |

## Key Points to Remember

1. **Only 2 code locations** need changes (production + test)
2. **API change is simple**: `doc()` → `storedFields().document()`
3. **Tests must pass** before committing
4. **Easy rollback** if needed (3 files)
5. **Low risk** - minimal changes, good test coverage

## References

- **Full implementation**: `01_implementation_checklist.md`
- **Testing strategy**: `02_testing_plan.md`
- **Commit guide**: `03_commit_and_documentation.md`
- **Overview**: `PLANNER__PUBLIC.md`
- **Detailed research**: `PLANNER__PRIVATE.md`

---

**Ready?** Start with `01_implementation_checklist.md` for step-by-step guide.
