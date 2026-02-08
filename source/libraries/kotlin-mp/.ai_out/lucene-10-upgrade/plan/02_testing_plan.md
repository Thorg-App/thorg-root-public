# Lucene 10.3.1 Upgrade - Testing Plan

## Overview

Layered testing approach to verify the upgrade:
1. **Compilation verification** (already done in Step 4)
2. **Targeted unit tests** (specific to changed code)
3. **Full unit test suite** (all Lucene-related tests)
4. **Integration tests** (end-to-end search functionality)
5. **Full build verification** (all modules)

**Total estimated time**: 30 minutes

## Testing Philosophy

Following PARETO principle:
- Start with fastest, most targeted tests
- Expand to comprehensive tests
- Stop when confidence is HIGH (don't over-test)

## Phase 1: Targeted Unit Tests (5 minutes)

### Purpose
Verify the specific code changes work correctly.

### Command
```bash
./gradlew singleJvmTestAuto -PtestClass="com.thorg.core.index.searchIndex.impl.LuceneSearchExecutorImplTest"
```

### Expected Results
- [ ] All tests PASS (no failures)
- [ ] Test execution time: ~5-30 seconds
- [ ] Specific tests to verify:
  - `toIdScorePairs` tests (Empty hits, Single hit, Multiple results)
  - `search` test (acquires/releases searcher)

### What This Verifies
✅ Mock setup for `storedFields()` works correctly
✅ Production code using `storedFields().document()` works
✅ No regression in search result processing

### If Tests Fail
1. Review error message carefully
2. Check mock setup in test file
3. Verify `StoredFields` import exists
4. Verify mock returns correct object types
5. Compare with implementation checklist

## Phase 2: Lucene-Related Unit Tests (10 minutes)

### Purpose
Verify all Lucene interactions work correctly (analyzers, queries, etc.).

### Commands
```bash
# Analyzer tests
./gradlew singleJvmTestAuto -PtestClass="com.thorg.core.index.searchIndex.impl.analyzer.FileNameAnalyzerTest"
./gradlew singleJvmTestAuto -PtestClass="com.thorg.core.index.searchIndex.impl.analyzer.NoteContentTextAnalyzerBehaviorTest"
./gradlew singleJvmTestAuto -PtestClass="com.thorg.core.index.searchIndex.impl.analyzer.WhitespaceExactAnalyzerBehaviorTest"
```

Or run all at once:
```bash
# All searchIndex tests
./gradlew thorgCore:jvmTest --tests "com.thorg.core.index.searchIndex.*"
```

### Expected Results
- [ ] All analyzer tests PASS
- [ ] No tokenization behavior changes
- [ ] Test execution time: ~1-2 minutes total

### What This Verifies
✅ Custom analyzers work with Lucene 10
✅ Tokenization behavior unchanged
✅ Query construction unchanged

### If Tests Fail
**Analyzer failures**:
- Check for Lucene 10 analyzer API changes
- Review tokenization output in error messages
- May indicate breaking change not in migration guide
- **Action**: Document specific failures, investigate Lucene 10 analyzer changes

**Query construction failures**:
- Review query building code
- Check for deprecated API usage
- **Action**: Review `QueryFactory.kt` and strategy classes

## Phase 3: Full JVM Test Suite (15 minutes)

### Purpose
Comprehensive verification including integration tests.

### Commands
```bash
# Enable integration tests
export ASGARD_RUN_INTEG_TESTS=true

# Run all JVM tests (verbose output to file)
./gradlew jvmTest 2>&1 | tee .tmp/lucene-10-test-output.txt
```

### Expected Results
- [ ] All tests PASS
- [ ] Test execution time: ~5-15 minutes (depending on machine)
- [ ] No new failures compared to pre-upgrade baseline

### Key Tests to Monitor
**Integration tests**:
- Search index integration tests
- Note indexing and retrieval
- Kernel tests with search functionality

**Unit tests**:
- All previously passing tests remain passing

### What This Verifies
✅ End-to-end search functionality works
✅ Index creation and updates work
✅ No regressions in any tested code paths
✅ Integration with rest of thorgCore works

### If Tests Fail

**Integration test failures**:
1. Check if related to search functionality
2. Review actual vs. expected search results
3. Check index creation logs
4. Verify no index format incompatibilities

**Unrelated test failures**:
1. Verify they also fail on `master` branch (not caused by upgrade)
2. If pre-existing, document and proceed
3. If new, investigate connection to Lucene changes

**Performance issues**:
1. Monitor test execution time
2. Compare with pre-upgrade baseline
3. Lucene 10.3.x should be faster, not slower

## Phase 4: Full Build Verification (Optional, 10 minutes)

### Purpose
Verify entire project builds cleanly.

### Command
```bash
./gradlew buildLibs
```

### Expected Results
- [ ] Build completes successfully
- [ ] No compilation errors in any module
- [ ] No new warnings related to Lucene

### What This Verifies
✅ All modules compile with Lucene 10.3.1
✅ No unexpected dependency conflicts
✅ Multi-platform builds work (JVM, iOS)

### When to Run
- **Always**: Before creating PR
- **Optional**: After Phase 3 if confident
- **Required**: If any Phase 3 failures

## Test Results Documentation

### Record Results
Create file: `.tmp/lucene-10-test-results.md`

```markdown
# Lucene 10.3.1 Test Results

**Date**: [Date]
**Branch**: lucene-10

## Phase 1: Targeted Unit Tests
- **Status**: PASS/FAIL
- **Time**: [X] seconds
- **Notes**: [Any observations]

## Phase 2: Lucene Unit Tests
- **Status**: PASS/FAIL
- **Time**: [X] minutes
- **Notes**: [Any observations]

## Phase 3: Full JVM Tests
- **Status**: PASS/FAIL
- **Time**: [X] minutes
- **Failed tests**: [List any failures]
- **Notes**: [Any observations]

## Phase 4: Full Build (if run)
- **Status**: PASS/FAIL
- **Time**: [X] minutes
- **Notes**: [Any observations]

## Overall Assessment
- **Upgrade Status**: SUCCESS/NEEDS_WORK
- **Confidence Level**: HIGH/MEDIUM/LOW
- **Issues Found**: [List]
- **Blockers**: [List]
```

## Success Criteria

### Minimum (Proceed to Commit)
- ✅ Phase 1: All targeted tests PASS
- ✅ Phase 2: All Lucene unit tests PASS
- ✅ Phase 3: All integration tests PASS
- ✅ No new test failures introduced by upgrade

### Ideal (High Confidence)
- ✅ All minimum criteria met
- ✅ Phase 4: Full build PASS
- ✅ No performance regressions observed
- ✅ No unexpected warnings

## Troubleshooting

### Test Execution Issues

**Issue**: Tests hang or timeout
- **Cause**: Possible Lucene internal deadlock
- **Fix**: Kill process, review Lucene 10 known issues
- **Fix**: Check for incorrect usage of thread-confined APIs

**Issue**: Flaky test failures
- **Cause**: Timing-related issues
- **Action**: Run tests multiple times
- **Action**: Check if pre-existing on master

**Issue**: Out of memory errors
- **Cause**: Lucene 10 memory usage pattern changed
- **Fix**: Increase test JVM memory: `export GRADLE_OPTS="-Xmx4g"`
- **Action**: Monitor actual memory usage

### Failure Analysis

**For each failure**:
1. ✅ Capture full stack trace
2. ✅ Identify if directly related to Lucene API changes
3. ✅ Check Lucene 10 migration guide for relevant info
4. ✅ Review Lucene 10 JIRA issues if needed
5. ✅ Document findings in test results

### When to Stop and Investigate

**Stop testing if**:
- Multiple unrelated test failures
- Systematic failures across test suite
- Evidence of fundamental incompatibility
- Test execution becomes unstable

**Action**:
1. Document all failures
2. Review Lucene 10.3.1 release notes
3. Check for known issues
4. Consider posting question on Lucene mailing list
5. Potentially downgrade to Lucene 10.0.0 as intermediate step

## Manual Testing (Optional)

If automated tests all pass but want additional confidence:

### Manual Search Verification
1. Start thorgServer locally
2. Create test notes with various content
3. Perform searches:
   - Exact matches
   - Wildcard searches
   - Fuzzy searches
   - Phrase searches
4. Verify results match expectations

### Index Creation Verification
1. Delete existing index
2. Restart kernel
3. Verify index rebuilds successfully
4. Check index file structure
5. Verify search works after rebuild

## Next Steps

After successful testing:
→ Proceed to **03_commit_and_documentation.md**

If testing fails:
→ Review **troubleshooting section**
→ Document failures in test results
→ Investigate root cause before proceeding
