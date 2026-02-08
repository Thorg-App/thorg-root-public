# Lucene 10.3.1 Upgrade - Implementation Steps

## Pre-Implementation Checklist

- [x] Java 21 upgrade complete
- [x] Multi-Release JAR manifest configured
- [x] Previous upgrade (9.12.3) successful
- [x] Test coverage verified
- [x] Breaking changes analyzed

## Step-by-Step Implementation

### Step 1: Update Version in Gradle

**File**: `gradle/libs.versions.toml`

**Change**:
```diff
-lucene = "9.12.3"
+lucene = "10.3.1"
```

**Verification**:
```bash
grep "^lucene =" gradle/libs.versions.toml
# Expected output: lucene = "10.3.1"
```

**Commit**: Can be standalone or combined with Step 2

---

### Step 2: Fix IndexSearcher.doc() Usage

**File**: `thorgCore/src/jvmMain/kotlin/com/thorg/core/index/searchIndex/impl/IndexSearcherImplJVM.kt`

**Line**: 66

**Current Code**:
```kotlin
hits.scoreDocs.map { scoreDoc ->
  val doc = searcher.doc(scoreDoc.doc)
  
  IdAndScorePair(
    doc.get(IndexDocumentFieldName.NOTE_ID.fieldName),
    score = scoreDoc.score.toDouble(),
  )
}
```

**Updated Code**:
```kotlin
hits.scoreDocs.map { scoreDoc ->
  val doc = searcher.storedFields().document(scoreDoc.doc)
  
  IdAndScorePair(
    doc.get(IndexDocumentFieldName.NOTE_ID.fieldName),
    score = scoreDoc.score.toDouble(),
  )
}
```

**Explanation**:
- Lucene 10 removed `IndexSearcher.doc()` method
- Stored fields now accessed through `storedFields()` instance
- `storedFields().document(docId)` replaces `doc(docId)`

**Commit Message Suggestion**:
```
Migrate IndexSearcher API for Lucene 10 compatibility

- Replace searcher.doc() with searcher.storedFields().document()
- Required for Lucene 10.x which removed doc() method
- Functionality unchanged, API modernization only

Part of Lucene 9.12.3 → 10.3.1 upgrade
```

---

### Step 3: Verify Multi-Release JAR Configuration

**Files to Check**:
- `kotlin-jvm/thorgServer/build.gradle.kts`
- `kotlin-jvm/thorgDevCli/build.gradle.kts` (if applicable)

**Verification**:
```bash
grep -A 3 "Multi-Release" kotlin-jvm/thorgServer/build.gradle.kts
```

**Expected Output**:
```kotlin
manifest {
    attributes("Multi-Release" to "true")
}
```

**Action**: Should already exist (added for 9.12.3). Verify only.

---

### Step 4: Initial Compilation

**Command**:
```bash
./gradlew clean
./gradlew "thorgCore:compileKotlinJvm" "thorgCore:compileTestKotlinJvm"
```

**Expected Result**: ✅ Clean compilation

**If Compilation Fails**:
1. Check for additional usages of removed APIs
2. Review error messages for Record field access issues
3. Check import statements

**Troubleshooting**:
```bash
# Search for other potential doc() usages
grep -r "\.doc(" thorgCore/src/jvmMain --include="*.kt"

# Search for direct field access on Record classes
grep -r "\.occur\|\.totalHits\." thorgCore/src/jvmMain --include="*.kt"
```

---

### Step 5: Run Unit Tests

**Command**:
```bash
export ASGARD_RUN_INTEG_TESTS=true
./gradlew singleJvmTestAuto -PtestClass="com.thorg.core.index.searchIndex.impl.LuceneSearchExecutorImplTest"
```

**Expected Result**: ✅ All tests pass

**Key Test**:
- `LuceneSearchExecutorImplTest.toIdScorePairs()` - Tests the exact code we modified

**If Tests Fail**:
1. Review test output for API mismatch errors
2. Check for Record field access issues
3. Verify analyzer behavior unchanged

---

### Step 6: Run Integration Tests

**Command**:
```bash
export ASGARD_RUN_INTEG_TESTS=true
./gradlew singleJvmTestAuto -PtestClass="com.thorg.core.data.note.integ.NoteUpdatesSanityCheckIntegTest"
```

**Expected Result**: ✅ Integration test passes

**What This Tests**:
- Full index creation
- Note updates and deletions
- Search functionality end-to-end

---

### Step 7: Run All Search Index Tests

**Command**:
```bash
export ASGARD_RUN_INTEG_TESTS=true
# Redirect verbose output
eai2_capture_out ./gradlew jvmTest --tests "*searchIndex*"
```

**Expected Result**: ✅ All searchIndex tests pass

**Tests Include**:
- `NoteContentTextAnalyzerBehaviorTest`
- `WhitespaceExactAnalyzerBehaviorTest`
- `FileNameAnalyzerTest`
- `QueryFactory` tests
- All query strategy tests

---

### Step 8: Full Build Verification

**Command**:
```bash
eai2_capture_out ./gradlew buildLibs
```

**Expected Result**: ✅ Complete build success

**What This Tests**:
- All modules compile
- All dependencies resolve
- JAR packaging works

---

### Step 9: Manual Verification (Optional but Recommended)

**If thorgServer can be started**:

1. Start server with test vault
2. Create a new note
3. Search for the note
4. Verify search results
5. Test wildcard lookup
6. Check index updates on note modification

**Smoke Test Script** (if available):
```bash
# Start server
./kotlin-jvm/thorgServer/scripts/start-dev-server.sh

# Run basic search tests via API
# (if test scripts exist)
```

---

### Step 10: Documentation Update

**File**: `gradle/libs.versions.toml`

**Update Comment**:
```diff
 # Lucene modules (official Apache artifacts from Maven Central)
-# Upgraded from custom 7.3.0 build to official 9.12.3 release
-# Note: Using Lucene 9.x. Lucene 10.x upgrade available when ready (requires Java 21+)
+# Upgraded from custom 7.3.0 build → 9.12.3 → 10.3.1
+# Lucene 10.x requires Java 21+ (met as of [commit hash])
 lucene-core = { module = "org.apache.lucene:lucene-core", version.ref = "lucene" }
```

**Commit Message Suggestion**:
```
Complete Lucene upgrade from 9.12.3 to 10.3.1

Summary of changes:
- Update Lucene version: 9.12.3 → 10.3.1
- Migrate IndexSearcher.doc() → storedFields().document()
- Verified Multi-Release JAR manifest present
- All tests passing

Benefits:
- Java 21 Vector API optimizations (SIMD)
- FFM API for efficient native calls
- Latest security patches and bug fixes
- Performance improvements

Breaking changes handled:
- IndexSearcher API migration (1 file)
- Record conversions verified (no changes needed)

Test results: ✅ All passing
- LuceneSearchExecutorImplTest
- NoteUpdatesSanityCheckIntegTest
- All searchIndex.* tests
```

---

## Rollback Plan

If issues occur:

**Immediate Rollback**:
```bash
# Revert version
sed -i 's/lucene = "10.3.1"/lucene = "9.12.3"/' gradle/libs.versions.toml

# Revert code change
git checkout HEAD -- thorgCore/src/jvmMain/kotlin/com/thorg/core/index/searchIndex/impl/IndexSearcherImplJVM.kt

# Rebuild
./gradlew clean buildLibs
```

**Git Rollback** (if committed):
```bash
git revert <commit-hash>
```

---

## Success Criteria Checklist

- [ ] Version updated in libs.versions.toml
- [ ] IndexSearcher.doc() migrated to storedFields().document()
- [ ] Multi-Release manifest verified
- [ ] Clean compilation (no errors)
- [ ] Unit tests passing
- [ ] Integration tests passing
- [ ] All searchIndex tests passing
- [ ] Full build successful
- [ ] Documentation updated
- [ ] Clean commit(s) created

---

## Time Estimates

| Step | Time | Notes |
|------|------|-------|
| Step 1: Version update | 2 min | Simple edit |
| Step 2: API migration | 5 min | Single line change |
| Step 3: Verify manifest | 2 min | Check only |
| Step 4: Compilation | 5 min | Wait for build |
| Step 5: Unit tests | 5 min | Fast execution |
| Step 6: Integration tests | 10 min | Slower tests |
| Step 7: All search tests | 10 min | Comprehensive |
| Step 8: Full build | 10 min | Complete verification |
| Step 9: Manual testing | 15 min | Optional |
| Step 10: Documentation | 5 min | Update comments |
| **TOTAL** | **~45-70 min** | Implementation only |

Add 30 min for unexpected issues buffer.

---

## Post-Implementation

### Update CLAUDE.md (Optional)

Consider adding note about Lucene version:
```markdown
## Dependencies

- **Lucene**: 10.3.1 (requires Java 21+)
  - Upgraded: 7.3.0 → 9.12.3 (2024-11) → 10.3.1 (2024-11)
  - Breaking change: IndexSearcher.doc() → storedFields().document()
```

### Clean Up Old Documentation

Archive previous upgrade documentation:
```bash
mv .ai_out/lucene-upgrade-to-10.3.1 .ai_out/lucene-upgrade-to-9.12.3-archive
```

### Notify Team

If applicable, notify team of:
- Lucene version upgrade
- Java 21 requirement maintained
- Any performance improvements observed
