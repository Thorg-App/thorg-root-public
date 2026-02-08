# Testing Strategy: Lucene 7.3.0 → 10.3.1 Upgrade

## Testing Philosophy

**Primary Goal**: Ensure `NoteUpdatesSanityCheckIntegTest` passes (success criterion).

**Secondary Goal**: Verify no regressions in search/indexing functionality.

**Out of Scope**: Making ALL tests pass (focus on Lucene-related tests first).

---

## Test Hierarchy

### Level 1: Compilation ✅ **MANDATORY**
**Purpose**: Verify code compiles with Lucene 10.3.1  
**Command**:
```bash
./gradlew "thorgCore:compileKotlinJvm" "thorgCore:compileTestKotlinJvm"
```
**Success Criteria**: Zero compilation errors  
**Estimated Time**: 2-3 minutes

---

### Level 2: Unit Tests ✅ **MANDATORY**
**Purpose**: Verify individual components work correctly

#### 2A: Analyzer Tests
**Files**:
- `FileNameAnalyzerTest.kt`
- `NoteContentTextAnalyzerBehaviorTest.kt`
- `WhitespaceExactAnalyzerBehaviorTest.kt`

**Command**:
```bash
./gradlew singleJvmTestAuto -PtestClass="com.thorg.core.index.searchIndex.impl.analyzer.FileNameAnalyzerTest"
./gradlew singleJvmTestAuto -PtestClass="com.thorg.core.index.searchIndex.impl.analyzer.NoteContentTextAnalyzerBehaviorTest"
./gradlew singleJvmTestAuto -PtestClass="com.thorg.core.index.searchIndex.impl.analyzer.WhitespaceExactAnalyzerBehaviorTest"
```

**What These Test**:
- Custom analyzer tokenization logic
- Token filtering (lowercase, whitespace splitting)
- Analyzer behavior consistency

**Success Criteria**: All tests pass  
**Estimated Time**: 30 seconds per test

**Why Important**: Custom analyzers are core to Thorg's search functionality

---

#### 2B: Search Executor Test
**File**: `LuceneSearchExecutorImplTest.kt`

**Command**:
```bash
./gradlew singleJvmTestAuto -PtestClass="com.thorg.core.index.searchIndex.impl.LuceneSearchExecutorImplTest"
```

**What This Tests**:
- SearcherManager usage
- Query execution
- Result retrieval
- Score extraction

**Success Criteria**: All tests pass  
**Estimated Time**: 10-20 seconds

---

### Level 3: Integration Test ✅ **PRIMARY SUCCESS CRITERION**
**File**: `NoteUpdatesSanityCheckIntegTest.kt`

**Command**:
```bash
export ASGARD_RUN_INTEG_TESTS=true
./gradlew singleJvmTestAuto -PtestClass="com.thorg.core.index.searchIndex.impl.noteUpdatesTest.integ.NoteUpdatesSanityCheckIntegTest"
```

**What This Tests** (comprehensive):
1. ✅ Index initialization with test vault
2. ✅ Document indexing (bulk initial load)
3. ✅ Search functionality (multiple test cases)
4. ✅ Lookup functionality (wildcard queries)
5. ✅ File deletion → index update
6. ✅ File creation → index update
7. ✅ File modification → index update
8. ✅ Index refresh mechanism
9. ✅ Note metadata handling
10. ✅ Cross-vault search (if applicable)

**Success Criteria**: **TEST PASSES** ✅ (this is the primary goal)  
**Estimated Time**: 30 seconds - 2 minutes

**Why This Is The Key Test**:
- Most comprehensive Lucene functionality test
- Real-world usage scenario
- Tests entire index lifecycle
- Specified as success criterion in task requirements

---

### Level 4: Broader Test Suite ⚠️ **OPTIONAL**
**Purpose**: Catch any unexpected regressions

**Command**:
```bash
export ASGARD_RUN_INTEG_TESTS=true
./gradlew "thorgCore:jvmTest" > .tmp/all_tests.log 2>&1
```

**Success Criteria**: No NEW Lucene-related failures  
**Estimated Time**: 5-15 minutes

**Note**: Some tests may fail for reasons unrelated to Lucene upgrade. That's OK - focus is on PRIMARY test.

---

## Test Execution Order

### Recommended Sequence

1. **Compile** (Level 1) → Must pass to proceed
2. **Unit Tests** (Level 2A, 2B) → Must pass to proceed
3. **Integration Test** (Level 3) → **PRIMARY GOAL**
4. **Broader Suite** (Level 4) → Optional validation

**Rationale**: Fail fast - if compilation or unit tests fail, fix those before running expensive integration tests.

---

## Debugging Failed Tests

### Enable Verbose Test Output

**Method 1: Console Output**
```bash
export ASGARD_TEST_CONSOLE_OUTPUT_ENABLED=true
./gradlew singleJvmTestAuto -PtestClass="<FullClassName>"
```

**Method 2: Temp File Output**
```kotlin
// In test code:
val file = com.asgard.core.file.file("./.tmp/debug_output.txt")
file.appendText("Debug info: ${someValue}\n")
```

**Method 3: Gradle Test Reports**
```bash
# After test run, check HTML reports:
open thorgCore/build/reports/tests/jvmTest/index.html
```

---

### Analyzing Test Failures

#### Scenario A: Test Hangs/Timeout
**Symptoms**:
- Test doesn't complete
- No output for extended period

**Diagnosis Steps**:
1. Check for deadlocks (look for mutex/lock usage)
2. Enable verbose output to see where it hangs
3. Add timeout to isolate hanging section

**Common Causes**:
- Index lock not released
- SearcherManager not properly closed
- Await conditions not met

**Solution Pattern**:
```kotlin
// Add debugging around suspected hanging code:
println("Before potentially hanging operation")
suspectedOperation()
println("After potentially hanging operation")
```

---

#### Scenario B: Assertion Failures
**Symptoms**:
- Test completes but assertions fail
- Expected X, got Y

**Diagnosis Steps**:
1. Compare expected vs. actual values
2. Check if difference is semantic or cosmetic
3. Determine if Lucene behavior changed

**Common Causes**:
- BM25 scoring differences (result ordering changed)
- Query parsing differences (rare)
- Analyzer behavior edge cases

**Solution Approaches**:

**Option 1**: Update test expectations (if behavior is correct)
```kotlin
// OLD:
results shouldBe listOf("note1", "note2", "note3")

// NEW (if order changed but results are correct):
results.toSet() shouldBe setOf("note1", "note2", "note3")
```

**Option 2**: Investigate if genuine bug
```kotlin
// Add debugging:
println("Expected: ${expectedResults}")
println("Actual: ${actualResults}")
println("Difference: ${expectedResults - actualResults}")
```

---

#### Scenario C: Exceptions/Errors
**Symptoms**:
- Test throws exception
- NoSuchMethodError, ClassNotFoundException, etc.

**Diagnosis Steps**:
1. Read stack trace carefully
2. Identify if it's Lucene API issue or test setup issue
3. Check if method/class exists in Lucene 10.3.1 docs

**Common Causes**:
- Forgotten method rename (e.g., `maybeRefresh`)
- Version mismatch (some jar still at 7.3.0)
- API removed without replacement

**Solution Pattern**:
```bash
# Verify all Lucene jars are 10.3.1:
./gradlew dependencies | grep lucene

# Clean and rebuild:
./gradlew clean buildLibs

# Re-run test
```

---

## Test Data Considerations

### Index Compatibility

**Lucene 10 can read Lucene 7 indexes** ✅

**Implications**:
- Existing test indexes should work
- If test fails with "CorruptIndexException", try deleting old index

**Commands**:
```bash
# Find and delete test indexes (they'll be recreated):
find thorgCore/src/jvmTest -name ".indexes" -type d -exec rm -rf {} +
find .tmp -name ".indexes" -type d -exec rm -rf {} +
```

---

### Test Isolation

**Best Practice**: Each test should create its own index

**Verify**:
```kotlin
// In test setup:
val tempDir = Files.createTempDirectory("lucene_test_")
val indexDir = FSDirectory.open(tempDir)
// Use indexDir for test
// Clean up in teardown
```

**Why Important**: Prevents cross-contamination between tests

---

## Performance Benchmarking (Optional)

### If Time Permits, Compare Performance

#### Benchmark 1: Index Creation Time
```kotlin
val startTime = System.currentTimeMillis()
// Create index with X documents
val duration = System.currentTimeMillis() - startTime
println("Index creation: ${duration}ms for $docCount documents")
```

#### Benchmark 2: Search Time
```kotlin
val startTime = System.currentTimeMillis()
// Execute search query
val duration = System.currentTimeMillis() - startTime
println("Search execution: ${duration}ms")
```

#### Benchmark 3: Index Size
```bash
# Before upgrade:
du -sh thorgCore/build/test-indexes/

# After upgrade:
du -sh thorgCore/build/test-indexes/
```

**Expected Results**:
- Similar or faster performance ✅
- Similar or smaller index size ✅

**Note**: Lucene 10 generally has better compression and performance, but may vary by use case.

---

## Regression Test Checklist

### Core Functionality Matrix

| Feature | Test Method | Expected Result | Actual Result |
|---------|-------------|-----------------|---------------|
| **Indexing** ||||
| Create new index | Integration test | ✅ Success | |
| Add documents | Integration test | ✅ Success | |
| Update documents | Integration test | ✅ Success | |
| Delete documents | Integration test | ✅ Success | |
| **Searching** ||||
| Simple term search | Integration test | ✅ Results | |
| Multi-term search | Integration test | ✅ Results | |
| Phrase search | Integration test | ✅ Results | |
| Fuzzy search | Integration test | ✅ Results | |
| Wildcard search | Integration test | ✅ Results | |
| Boolean queries | Integration test | ✅ Results | |
| **Lookup** ||||
| Exact match | Integration test | ✅ Results | |
| Prefix match | Integration test | ✅ Results | |
| Wildcard lookup | Integration test | ✅ Results | |
| **Filters** ||||
| Date range filter | Integration test | ✅ Results | |
| Subtree filter | Integration test | ✅ Results | |
| **Analyzers** ||||
| FileNameAnalyzer | Unit test | ✅ Correct tokens | |
| NoteContentTextAnalyzer | Unit test | ✅ Correct tokens | |
| WhitespaceExactAnalyzer | Unit test | ✅ Correct tokens | |

---

## Test Success Metrics

### Minimum Acceptance Criteria

- ✅ **MUST**: `NoteUpdatesSanityCheckIntegTest` passes
- ✅ **MUST**: Analyzer unit tests pass
- ✅ **MUST**: No compilation errors
- ⚠️ **SHOULD**: No new test failures (compared to pre-upgrade)
- ℹ️ **NICE**: Performance equal or better

### Reporting Results

**Success Report Template**:
```markdown
## Lucene 10.3.1 Upgrade Test Results

### Primary Success Criterion
- [x] NoteUpdatesSanityCheckIntegTest: PASSED ✅

### Unit Tests
- [x] FileNameAnalyzerTest: PASSED ✅
- [x] NoteContentTextAnalyzerBehaviorTest: PASSED ✅
- [x] WhitespaceExactAnalyzerBehaviorTest: PASSED ✅
- [x] LuceneSearchExecutorImplTest: PASSED ✅

### Build
- [x] Compilation: SUCCESS ✅
- [x] Full Build: SUCCESS ✅

### Notes
- All core Lucene functionality verified
- No regressions detected
- Ready for merge
```

---

## Continuous Monitoring

### Post-Merge Actions

1. **Monitor CI/CD**: Watch for any flaky tests
2. **Review Logs**: Check for Lucene warnings/errors
3. **Performance Metrics**: Track index size and search latency
4. **User Feedback**: Any search behavior changes reported

---

## Rollback Testing

### If Upgrade Must Be Reverted

**Verify Rollback Works**:
```bash
# Revert changes
git revert <commit-hash>

# Rebuild
./gradlew clean buildLibs

# Re-run integration test
export ASGARD_RUN_INTEG_TESTS=true
./gradlew singleJvmTestAuto -PtestClass="com.thorg.core.index.searchIndex.impl.noteUpdatesTest.integ.NoteUpdatesSanityCheckIntegTest"

# Should pass with original Lucene 7.3.0
```

---

*Document version: 1.0*  
*Last updated: 2025-11-14*  
*For: lucene-upgrade-to-10.3.1 feature*
