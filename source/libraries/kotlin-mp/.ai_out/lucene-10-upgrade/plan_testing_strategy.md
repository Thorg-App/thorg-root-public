# Lucene 10.3.1 Upgrade - Testing Strategy

## Testing Philosophy

**Goal**: Verify upgrade maintains functionality without regressions

**Approach**: Layered testing (unit → integration → system)

**Confidence Level**: HIGH (previous successful upgrade, minimal changes)

---

## Test Layers

### Layer 1: Compilation Verification

**Purpose**: Catch API incompatibilities early

**Test**:
```bash
./gradlew clean
./gradlew "thorgCore:compileKotlinJvm" "thorgCore:compileTestKotlinJvm"
```

**Pass Criteria**:
- ✅ No compilation errors
- ✅ No deprecation warnings (beyond expected)

**What It Catches**:
- Record field access issues
- Removed API usage
- Import resolution problems

---

### Layer 2: Unit Tests

**Purpose**: Verify specific components work with Lucene 10

#### 2.1 Core Search Test

**Test Class**: `LuceneSearchExecutorImplTest`

**Command**:
```bash
export ASGARD_RUN_INTEG_TESTS=true
./gradlew singleJvmTestAuto -PtestClass="com.thorg.core.index.searchIndex.impl.LuceneSearchExecutorImplTest"
```

**Critical Test Method**: `toIdScorePairs()`
- **Why critical**: Tests exact code we modified (searcher.doc → storedFields().document)
- **Verifies**: Document retrieval from search results

**Pass Criteria**: ✅ All test methods pass

---

#### 2.2 Analyzer Tests

**Purpose**: Verify tokenization behavior unchanged

**Test Classes**:
- `NoteContentTextAnalyzerBehaviorTest`
- `WhitespaceExactAnalyzerBehaviorTest`
- `FileNameAnalyzerTest`

**Commands**:
```bash
export ASGARD_RUN_INTEG_TESTS=true
./gradlew singleJvmTestAuto -PtestClass="com.thorg.core.index.searchIndex.impl.analyzer.NoteContentTextAnalyzerBehaviorTest"
./gradlew singleJvmTestAuto -PtestClass="com.thorg.core.index.searchIndex.impl.analyzer.WhitespaceExactAnalyzerBehaviorTest"
./gradlew singleJvmTestAuto -PtestClass="com.thorg.core.index.searchIndex.impl.analyzer.FileNameAnalyzerTest"
```

**What They Verify**:
- PascalCase tokenization (WordDelimiterGraphFilter)
- Whitespace handling
- Filename parsing
- Stop word removal

**Pass Criteria**: ✅ All analyzer tests pass

---

### Layer 3: Integration Tests

**Purpose**: Verify end-to-end functionality

#### 3.1 Sanity Check Integration Test

**Test Class**: `NoteUpdatesSanityCheckIntegTest`

**Command**:
```bash
export ASGARD_RUN_INTEG_TESTS=true
./gradlew singleJvmTestAuto -PtestClass="com.thorg.core.data.note.integ.NoteUpdatesSanityCheckIntegTest"
```

**What It Tests**:
- Index creation from scratch
- Note addition
- Note updates
- Note deletion
- Search after modifications
- Index consistency

**Pass Criteria**: ✅ Test passes

**Why Critical**: Original upgrade goal - this test failing triggered previous upgrade

---

#### 3.2 All Search Index Tests

**Command**:
```bash
export ASGARD_RUN_INTEG_TESTS=true
eai2_capture_out ./gradlew jvmTest --tests "*searchIndex*"
```

**What It Tests**:
- Query factory functionality
- Query strategies (fuzzy, phrase, wildcard)
- Index writer operations
- Index searcher operations
- All components integrated

**Pass Criteria**: ✅ All tests pass

---

### Layer 4: Full Build Verification

**Purpose**: Ensure entire project builds

**Command**:
```bash
eai2_capture_out ./gradlew buildLibs
```

**What It Tests**:
- All modules compile (JVM + iOS targets)
- Dependencies resolve correctly
- JAR packaging works
- Multi-Release JAR creation

**Pass Criteria**: ✅ Build succeeds

---

### Layer 5: Manual Verification (Optional)

**Purpose**: Smoke test real-world usage

**Prerequisites**: Running thorgServer instance with test vault

**Test Scenarios**:

#### Scenario 1: Index Creation
```
1. Start thorgServer with empty index
2. Verify index initializes
3. Check log for errors
```

**Expected**: ✅ Clean initialization

---

#### Scenario 2: Search Functionality
```
1. Create note with content "TestLucene10Upgrade PascalCase test"
2. Search for "TestLucene"
3. Search for "PascalCase"
4. Search for "upgrade"
```

**Expected**: ✅ All searches return the note

---

#### Scenario 3: Wildcard Lookup
```
1. Create notes: "test.one", "test.two", "other.note"
2. Lookup "test.*"
3. Lookup "*.one"
```

**Expected**: ✅ Correct wildcard matches

---

#### Scenario 4: Index Updates
```
1. Create note "original content"
2. Search finds it
3. Update to "modified content"
4. Old search returns nothing
5. New search finds it
```

**Expected**: ✅ Index reflects changes

---

## Test Execution Order

**Recommended sequence**:

1. **Compilation** (5 min)
   - Fast feedback
   - Catches API issues early

2. **Unit Tests** (10 min)
   - `LuceneSearchExecutorImplTest` (critical)
   - Analyzer tests

3. **Integration Tests** (15 min)
   - `NoteUpdatesSanityCheckIntegTest`
   - All searchIndex tests

4. **Full Build** (10 min)
   - Comprehensive verification

5. **Manual Testing** (15 min, optional)
   - Real-world confidence

**Total Time**: 40-55 minutes

---

## Regression Detection

### Known Good Behaviors to Verify

| Behavior | Test Coverage | Notes |
|----------|---------------|-------|
| PascalCase search | NoteContentTextAnalyzerBehaviorTest | Core feature |
| Stop word removal | Analyzer tests | English stop words |
| Wildcard lookup | Integration tests | File-like patterns |
| Index updates | NoteUpdatesSanityCheckIntegTest | Real-time updates |
| Score calculation | LuceneSearchExecutorImplTest | Relevance ranking |
| Multi-field search | Query factory tests | Title, content, etc. |

---

## Performance Benchmarks (Optional)

If performance testing desired:

### Index Creation Speed
```bash
# Before upgrade (Lucene 9.12.3)
time ./gradlew run --args="create-index --notes=1000"

# After upgrade (Lucene 10.3.1)
time ./gradlew run --args="create-index --notes=1000"
```

**Expected**: Similar or faster (Java 21 Vector API benefits)

---

### Search Latency
```bash
# Measure search response time
# (if tooling exists)
```

**Expected**: Similar or faster

---

## Failure Scenarios & Debugging

### Scenario 1: Compilation Fails

**Symptoms**:
- "Cannot resolve method storedFields()"
- "Cannot access field xyz"

**Debugging**:
```bash
# Check Lucene version actually updated
./gradlew dependencies | grep lucene

# Verify cache cleared
./gradlew clean
rm -rf ~/.gradle/caches/modules-2/files-2.1/org.apache.lucene/
```

---

### Scenario 2: Unit Tests Fail

**Symptoms**:
- `toIdScorePairs()` test fails
- Null pointer exceptions

**Debugging**:
```bash
# Enable test output
export ASGARD_TEST_CONSOLE_OUTPUT_ENABLED=true
./gradlew singleJvmTestAuto -PtestClass="..." --info
```

**Check**:
- Exception stack trace
- Lucene API changes not caught in analysis

---

### Scenario 3: Integration Tests Fail

**Symptoms**:
- Search returns no results
- Index creation errors

**Debugging**:
```bash
# Check dumped output
cat .out/tmp/last_dumped_out_lines_from_test.jsonl

# Enable verbose logging
export ASGARD_RUN_INTEG_TESTS=true
export ASGARD_TEST_CONSOLE_OUTPUT_ENABLED=true
```

**Check**:
- Analyzer tokenization differences
- Index format incompatibilities

---

### Scenario 4: Analyzer Behavior Changed

**Symptoms**:
- PascalCase searches fail
- Different tokenization results

**Investigation**:
```bash
# Run analyzer tests with output
export ASGARD_TEST_CONSOLE_OUTPUT_ENABLED=true
./gradlew singleJvmTestAuto -PtestClass="com.thorg.core.index.searchIndex.impl.analyzer.NoteContentTextAnalyzerBehaviorTest"
```

**Check**:
- WordDelimiterGraphFilter flag changes
- Lucene 10 tokenizer modifications

---

## Test Automation

### Continuous Integration Considerations

**If CI pipeline exists**:

```yaml
# .github/workflows/lucene-upgrade-test.yml (example)
name: Lucene 10 Upgrade Tests

on: [push]

jobs:
  test:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v2
      - uses: actions/setup-java@v2
        with:
          java-version: '21'
      
      - name: Compile
        run: ./gradlew compileKotlinJvm compileTestKotlinJvm
      
      - name: Unit Tests
        run: ./gradlew jvmTest --tests "*LuceneSearchExecutor*"
      
      - name: Integration Tests
        env:
          ASGARD_RUN_INTEG_TESTS: true
        run: ./gradlew jvmTest --tests "*NoteUpdatesSanityCheck*"
      
      - name: Full Build
        run: ./gradlew buildLibs
```

---

## Success Metrics

### Quantitative
- ✅ 0 compilation errors
- ✅ 100% test pass rate
- ✅ 0 new deprecation warnings (beyond Lucene's own)
- ✅ Build time similar or better

### Qualitative
- ✅ No behavioral changes observed
- ✅ Search quality maintained
- ✅ Index operations work smoothly

---

## Documentation of Test Results

**Create test report**:
```bash
# After all tests pass
cat > .ai_out/lucene-10-upgrade/TEST_RESULTS.md << 'EOTEST'
# Lucene 10.3.1 Upgrade - Test Results

## Date: [DATE]

### Compilation
✅ PASS - No errors

### Unit Tests
✅ LuceneSearchExecutorImplTest - PASS
✅ NoteContentTextAnalyzerBehaviorTest - PASS
✅ WhitespaceExactAnalyzerBehaviorTest - PASS
✅ FileNameAnalyzerTest - PASS

### Integration Tests
✅ NoteUpdatesSanityCheckIntegTest - PASS
✅ All searchIndex tests - PASS

### Full Build
✅ buildLibs - PASS

### Manual Testing
✅ Search functionality - PASS
✅ Index updates - PASS
✅ Wildcard lookup - PASS

## Conclusion
All tests passing. Upgrade successful.
EOTEST
```

---

## Rollback Testing

**If rollback needed, verify it works**:

```bash
# Rollback changes
git checkout HEAD~1

# Re-run tests
./gradlew clean jvmTest

# Verify old version works
```

**Expected**: ✅ Original version still functional

This confirms rollback path is safe.
