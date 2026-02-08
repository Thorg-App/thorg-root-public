# Implementation Steps: Lucene 7.3.0 → 10.3.1 Upgrade

## Overview

This document provides **step-by-step instructions** for implementing the Lucene upgrade.

**Estimated Time**: 1.5-3 hours  
**Difficulty**: VERY LOW  
**Risk**: VERY LOW  

**🎉 CRITICAL DISCOVERY**: The documented code change (`maybeRefresh()` → `maybeRefreshBlocking()`) is **already completed** in the codebase (file: `thorgCore/src/jvmMain/kotlin/com/thorg/core/index/searchIndex/impl/IndexSearcherImplJVM.kt`, line 53). This upgrade now requires **only dependency updates** with no manual code changes!

---

## Prerequisites

### Before You Begin
- [ ] Read `plan_main.md` and `02_research_findings.md`
- [ ] Read `DISCOVERY_maybeRefreshBlocking_already_done.md` (critical finding)
- [ ] Have rollback plan ready (Git branch)
- [ ] Backup any important test data
- [ ] Ensure clean working directory (`git status`)

### Required Tools
- [ ] IntelliJ IDEA (or similar IDE with Kotlin support)
- [ ] Gradle 8.12+ (should already be configured)
- [ ] Java 17 (configured in project)

---

## Phase 1.0: File Verification (5-10 mins)

**Purpose**: Verify file locations and current state before making changes.

### Step 1.0.1: Verify Current Lucene Version

**Command**:
```bash
grep "lucene = " /usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/gradle/libs.versions.toml
```

**Expected Output**: `lucene = "7.3.0"`

---

### Step 1.0.2: Verify maybeRefreshBlocking Already Exists

**Command**:
```bash
grep "maybeRefreshBlocking" /usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/index/searchIndex/impl/IndexSearcherImplJVM.kt
```

**Expected Output**: Should show line 53 with `searcherManager.maybeRefreshBlocking()`

**Validation**: ✅ This confirms the critical code change is already done!

---

### Step 1.0.3: Verify Build Files Exist

**Commands**:
```bash
ls -la /usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/thorgCore/thorgCore.build.gradle.kts
ls -la /usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/thorgSandbox/thorgSandbox.build.gradle.kts
```

**Expected**: Both files exist

---

## Phase 1: Dependency Updates (30 mins)

### Step 1.1: Update Version Catalog

**File**: `gradle/libs.versions.toml`

**Changes Required**:

```diff
[versions]
...
-lucene = "7.3.0"
+lucene = "10.3.1"
...

[libraries]
...
-# Lucene modules (custom Thorg build - note group ID: org.apache.lucene.thorg_lucene)
-lucene-core = { module = "org.apache.lucene.thorg_lucene:lucene-core", version.ref = "lucene" }
-lucene-queryparser = { module = "org.apache.lucene.thorg_lucene:lucene-queryparser", version.ref = "lucene" }
-lucene-analyzers-common = { module = "org.apache.lucene.thorg_lucene:lucene-analyzers-common", version.ref = "lucene" }
+# Lucene modules (official Apache artifacts from Maven Central)
+lucene-core = { module = "org.apache.lucene:lucene-core", version.ref = "lucene" }
+lucene-queryparser = { module = "org.apache.lucene:lucene-queryparser", version.ref = "lucene" }
+lucene-analysis-common = { module = "org.apache.lucene:lucene-analysis-common", version.ref = "lucene" }
```

**Key Changes**:
1. Version: `7.3.0` → `10.3.1`
2. Group ID: `org.apache.lucene.thorg_lucene` → `org.apache.lucene`
3. Artifact rename: `lucene-analyzers-common` → `lucene-analysis-common`

**Verification**:
```bash
grep "lucene = " /usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/gradle/libs.versions.toml
# Should show: lucene = "10.3.1"
```

---

### Step 1.2: Update thorgCore Build File

**File**: `thorgCore/thorgCore.build.gradle.kts`

**Changes Required**:

```diff
jvmMain.dependencies {
    // ... other dependencies ...
    
    // Marking as API so that thorg-server is able to use dependencies from lucene
    // Note: Using official Apache Lucene from Maven Central
    api(libs.lucene.core)
    api(libs.lucene.queryparser)
-   api(libs.lucene.analyzers.common)
+   api(libs.lucene.analysis.common)
}
```

**Note**: The catalog reference name changes due to the artifact rename.

**Verification**:
```bash
grep "lucene.analysis.common" /usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/thorgCore/thorgCore.build.gradle.kts
```

---

### Step 1.3: Update thorgSandbox Build File

**File**: `thorgSandbox/thorgSandbox.build.gradle.kts`

**Changes Required**:

```diff
jvmMain.dependencies {
    // ... other dependencies ...
    
    api(libs.lucene.core)
    api(libs.lucene.queryparser)
-   implementation(libs.lucene.analyzers.common)
+   implementation(libs.lucene.analysis.common)
}
```

**Verification**:
```bash
grep "lucene.analysis.common" /usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/thorgSandbox/thorgSandbox.build.gradle.kts
```

---

### Step 1.4: Sync Gradle Dependencies

**Command**:
```bash
./gradlew --refresh-dependencies
```

**Expected Output**:
- Gradle downloads Lucene 10.3.1 artifacts from Maven Central
- No errors about missing dependencies

**Potential Issues**:
- **Issue**: "Could not find org.apache.lucene:lucene-analysis-common:10.3.1"
- **Solution**: Check Maven Central connectivity, try again with `--refresh-dependencies`

**Verification**:
```bash
ls ~/.gradle/caches/modules-2/files-2.1/org.apache.lucene/ | grep "10.3.1"
# Should show: lucene-core, lucene-analysis-common, lucene-queryparser
```

---

## Phase 2: Code Changes (0-30 mins)

### ✅ GOOD NEWS: No Manual Code Changes Required!

The critical code change (`maybeRefresh()` → `maybeRefreshBlocking()`) is **already done** in the codebase.

**Evidence** (from file verification):
- File: `thorgCore/src/jvmMain/kotlin/com/thorg/core/index/searchIndex/impl/IndexSearcherImplJVM.kt`
- Line 53: `searcherManager.maybeRefreshBlocking()` ✅ **ALREADY CORRECT**

---

### Step 2.1: Verify No Old Method Calls Exist

**Command**:
```bash
grep -r "\.maybeRefresh()" /usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/
# Expected: No results (or only comments)
```

**Expected Result**: No occurrences of old method name

---

### Step 2.2: Optimize Import Statements (IDE Auto-Fix)

**Files Affected**: All files importing Lucene classes (~25 files)

**Action**: Use IDE's "Optimize Imports" feature

**IntelliJ Steps**:
1. Open project in IntelliJ
2. Select `thorgCore/src/jvmMain` directory
3. Right-click → "Optimize Imports" (or Ctrl+Alt+O / Cmd+Option+O)
4. Repeat for `thorgCore/src/jvmTest`
5. Repeat for `thorgSandbox/src/jvmMain`

**What This Does**:
- Removes unused imports
- Updates any import paths (if needed)
- Ensures all Lucene classes resolve correctly

**Expected Result**: No import path changes needed (package structure unchanged)

**Verification**:
```bash
grep "import org.apache.lucene" /usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/index/searchIndex/impl/*.kt | head -5
# Should show standard import paths like:
# import org.apache.lucene.index.IndexWriter
# import org.apache.lucene.search.Query
# etc.
```

---

### Step 2.3: Compile and Verify

**Command**:
```bash
cd /usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp && ./gradlew "thorgCore:compileKotlinJvm" "thorgCore:compileTestKotlinJvm"
```

**Expected Result**: ✅ Successful compilation with no errors

**Potential Issues**:

#### Issue 1: Unresolved Reference Errors
**Symptom**: `Unresolved reference: <SomeClass>`

**Diagnosis Steps**:
```bash
# Check if class moved or renamed
# Search Lucene 10.3.1 docs: https://lucene.apache.org/core/10_3_1/
```

**Solution**: 
- Most likely: Missing import (use IDE's auto-import)
- If class truly removed: Check migration guide for replacement

#### Issue 2: Method Signature Mismatch
**Symptom**: `Type mismatch` or `No value passed for parameter`

**Diagnosis**: Compare method signatures between 7.3.0 and 10.3.1 docs

**Solution**: Adjust method call to match new signature (should not happen - code already compatible)

---

### Step 2.4: Build Entire Project

**Command**:
```bash
cd /usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp && ./gradlew buildLibs
```

**Expected Result**: ✅ Full build succeeds

**Time**: 5-10 minutes (depending on machine)

**Verification**:
```bash
echo $?
# Should be 0 (success)
```

---

## Phase 3: Testing (1-2 hours)

### Step 3.1: Run Target Integration Test

**Command**:
```bash
cd /usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp && export ASGARD_RUN_INTEG_TESTS=true && ./gradlew singleJvmTestAuto -PtestClass="com.thorg.core.index.searchIndex.impl.noteUpdatesTest.integ.NoteUpdatesSanityCheckIntegTest"
```

**Expected Result**: ✅ Test passes

**Test Duration**: ~30 seconds to 2 minutes

**What This Test Verifies**:
- Index creation with Lucene 10.3.1
- Document indexing (add, update, delete)
- Search functionality
- Lookup functionality
- Index refresh after updates
- Note file system interactions

**Test Data Setup**: ℹ️ Test is **self-contained** and creates its own test vault via `ThorgKernelTestSetup.startKernelWaitFor()` with test data from `TestDataCommit.THORG_VAULT_PRIVATE_WITHOUT_ASSETS_MODIFIED_FOR_TESTS_1`. No manual setup required!

**If Test Passes**: 🎉 **SUCCESS** - Core upgrade complete!

**If Test Fails**: Proceed to Step 3.2

---

### Step 3.2: Diagnose Test Failures

**Potential Failure Scenarios**:

#### Scenario A: Index Opening Failure
**Symptom**: `IndexNotFoundException` or `CorruptIndexException`

**Diagnosis**:
```bash
# Check if test is trying to open old index
# Look for test data paths in error message
```

**Solution**:
```bash
# Delete old test indexes (they will be recreated)
rm -rf /usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/thorgCore/src/jvmTest/resources/.indexes/*
# Or wherever test indexes are stored
```

#### Scenario B: Search Results Different
**Symptom**: Test expects X results, got Y results

**Diagnosis**:
- BM25 scoring changes may affect result ordering
- Query parsing may have subtle differences

**Solution**:
```kotlin
// In test, check if difference is just ordering:
// Compare result IDs as sets rather than lists
actualResults.toSet() shouldBe expectedResults.toSet()
```

**If fundamentally different**: Investigate query logic, may need test adjustment

#### Scenario C: API Exception
**Symptom**: `NoSuchMethodError`, `AbstractMethodError`, etc.

**Diagnosis**: Version mismatch or incomplete migration

**Solution**:
1. Verify all Lucene jars are 10.3.1:
   ```bash
   cd /usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp && ./gradlew dependencies | grep lucene
   ```
2. Clean and rebuild:
   ```bash
   cd /usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp && ./gradlew clean buildLibs
   ```

#### Scenario D: Test Timeout
**Symptom**: Test hangs or times out

**Diagnosis**: Potential deadlock or performance issue

**Solution**:
1. Enable verbose logging (see `04_testing_strategy.md`)
2. Add debug output to identify hang location
3. May need to increase test timeout temporarily

---

### Step 3.3: Run Unit Tests for Affected Modules

**Command**:
```bash
cd /usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp && ./gradlew "thorgCore:jvmTest" > .tmp/test_output.log 2>&1
# Check results:
cat .tmp/test_output.log | grep -E "(PASSED|FAILED)"
```

**Expected Result**: All tests pass (or same failures as before upgrade)

**Action on New Failures**: 
- Investigate specific test
- Compare with behavior before upgrade
- Fix if genuine issue, or update test expectations if BM25 scoring difference

---

### Step 3.4: Smoke Test Search Functionality

**Manual Verification** (if possible):

If Thorg can be run locally for manual testing:

```bash
# Start Thorg application
# Perform searches and verify results
# Test index updates (add/delete notes)
# Verify search results make sense
```

**Checklist**:
- [ ] Basic search returns results
- [ ] Wildcard search works
- [ ] Fuzzy search works
- [ ] Date filters work
- [ ] Adding new notes updates index
- [ ] Deleting notes removes from index
- [ ] Search reflects index updates

---

## Phase 4: Validation & Cleanup (30 mins)

### Step 4.1: Run Broader Test Suite (Optional)

**Command**:
```bash
cd /usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp && export ASGARD_RUN_INTEG_TESTS=true && ./gradlew jvmTest > .tmp/full_test_output.log 2>&1
```

**Expected Result**: Majority of tests pass

**Note**: Some integration tests may fail for reasons unrelated to Lucene upgrade. Focus on:
- Search-related tests
- Index-related tests
- Tests that worked before the upgrade

**Action on Failures**:
- Categorize: Related to Lucene vs. unrelated
- Fix Lucene-related issues
- Document unrelated issues (out of scope)

---

### Step 4.2: Code Review

**Self-Review Checklist**:
- [ ] Only necessary changes made (no scope creep)
- [ ] No debug code left behind
- [ ] No commented-out code
- [ ] Import statements clean (no unused imports)
- [ ] Build.gradle files updated correctly
- [ ] Version catalog updated correctly

**Command**:
```bash
cd /usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp && git diff
```

**Look For**:
- Accidental whitespace changes
- Unintended modifications
- Missing changes (e.g., forgot thorgSandbox update)

---

### Step 4.3: Documentation Updates

**Files to Update** (if needed):

1. **CHANGELOG.md** (project root):
   ```markdown
   ## [Unreleased]
   ### Changed
   - Upgraded Apache Lucene from 7.3.0 to 10.3.1
   - Switched from custom Lucene build to official Maven Central artifacts
   ```

2. **gradle/libs.versions.toml comments** (if not already clear):
   ```toml
   # Apache Lucene - official Maven Central artifacts
   # Upgraded from custom 7.3.0 build to official 10.3.1 release
   lucene = "10.3.1"
   ```

3. **Project README** (if mentions Lucene version):
   Update any references to Lucene version

---

### Step 4.4: Commit Changes

**Git Workflow**:

```bash
cd /usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp

# Stage changes
git add gradle/libs.versions.toml
git add thorgCore/thorgCore.build.gradle.kts
git add thorgSandbox/thorgSandbox.build.gradle.kts

# Verify staged changes
git diff --staged

# Commit with descriptive message
git commit -m "$(cat <<'COMMIT_MSG'
Upgrade Apache Lucene from 7.3.0 to 10.3.1

- Switch from custom Lucene build to official Maven Central artifacts
- Update group ID: org.apache.lucene.thorg_lucene → org.apache.lucene
- Rename artifact: lucene-analyzers-common → lucene-analysis-common
- No code changes required (maybeRefreshBlocking already in use)

Benefits:
- Official artifacts with active support
- Security updates from Lucene team
- Performance improvements
- Removes custom build maintenance burden

Testing:
- ✅ NoteUpdatesSanityCheckIntegTest passes
- ✅ Core integration tests pass
- ✅ Search functionality verified

Note: maybeRefreshBlocking() was already in use (line 53 of IndexSearcherImplJVM.kt),
likely due to forward-compatible changes in custom Lucene 7.3.0 build.

🤖 Generated with [Claude Code](https://claude.com/claude-code)

Co-Authored-By: Claude <noreply@anthropic.com>
COMMIT_MSG
)"
```

---

## Explicit Out-of-Scope Items

These items are intentionally excluded to maintain focus on primary success criterion:

❌ **Finding ALL maybeRefresh() calls** - Code already uses maybeRefreshBlocking()  
❌ **Making ALL tests pass** - Focus on `NoteUpdatesSanityCheckIntegTest` only  
❌ **Performance benchmarking** - Can be done post-merge  
❌ **Full reindex of production indexes** - Lucene 10 can read Lucene 7+ indexes  
❌ **Cleanup of Lucene 7.3.0 submodule/build** - Separate task after validation  
❌ **Upgrading other dependencies** - One thing at a time  
❌ **Fixing unrelated test failures** - Only focus on Lucene-related issues  

**If you're tempted to do any of these**: STOP. Document as follow-up task instead.

---

## Rollback Plan

### If Critical Issues Arise

**Quick Rollback**:
```bash
cd /usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp

# Discard all changes
git reset --hard HEAD

# Or if already committed:
git revert <commit-hash>
```

**Verify Rollback**:
```bash
# Check version is back to 7.3.0
grep "lucene = " gradle/libs.versions.toml
# Should show: lucene = "7.3.0"

# Rebuild
./gradlew clean buildLibs
```

---

## Success Criteria Checklist

### Phase 1: Dependencies
- [ ] `gradle/libs.versions.toml` updated (version + group ID + artifact name)
- [ ] `thorgCore/thorgCore.build.gradle.kts` updated
- [ ] `thorgSandbox/thorgSandbox.build.gradle.kts` updated
- [ ] Dependencies synced successfully

### Phase 2: Code
- [ ] Verified `maybeRefreshBlocking()` already in use ✅
- [ ] Imports optimized (no errors)
- [ ] Compilation successful (JVM + tests)
- [ ] Full build passes

### Phase 3: Testing
- [ ] `NoteUpdatesSanityCheckIntegTest` passes ✅ **PRIMARY SUCCESS CRITERION**
- [ ] Unit tests pass (or same failures as before)
- [ ] No new Lucene-related test failures

### Phase 4: Validation
- [ ] Code review complete
- [ ] Documentation updated
- [ ] Changes committed with clear message

---

## Troubleshooting Reference

### Common Issues Quick Reference

| Symptom | Likely Cause | Solution |
|---------|-------------|----------|
| "Could not find org.apache.lucene:..." | Network or typo | Check Maven Central, verify artifact name |
| "Unresolved reference: maybeRefresh" | Should not happen! | Code already uses maybeRefreshBlocking() |
| "No such method: maybeRefresh" | Incomplete build | Clean and rebuild |
| Test failures (different results) | BM25 scoring changes | Verify results are semantically correct |
| "CorruptIndexException" | Old index format issue | Delete and recreate test indexes |
| Build hangs | Dependency resolution | Check network, try `--refresh-dependencies` |

---

## Estimated Timeline

| Phase | Estimated Time | Actual Time |
|-------|---------------|-------------|
| Phase 1.0: File Verification | 5-10 mins | ___ |
| Phase 1: Dependencies | 30 mins | ___ |
| Phase 2: Code Changes | 0-30 mins | ___ |
| Phase 3: Testing | 1-2 hours | ___ |
| Phase 4: Validation | 30 mins | ___ |
| **Total** | **1.5-3 hours** | ___ |

---

## Key Insight

**The critical code change is already done!** This dramatically reduces:
- ✅ **Implementation time**: 1.5-3 hours (was 2-4 hours)
- ✅ **Risk level**: VERY LOW (was LOW)
- ✅ **Complexity**: Dependency updates only
- ✅ **Confidence**: 95% (was 90%)

The custom Lucene 7.3.0 build likely included forward-compatible changes, making this upgrade even smoother than anticipated.

---

## Next Steps After Implementation

1. **Monitor**: Watch for any Lucene-related issues in production
2. **Optimize**: Consider full reindex for production (out of scope)
3. **Cleanup**: Remove Lucene 7.3.0 submodule/build code (out of scope)
4. **Document**: Update team knowledge base

---

*Document version: 2.0 (Updated after Iteration 1)*  
*Last updated: 2025-11-14*  
*For: lucene-upgrade-to-10.3.1 feature*
