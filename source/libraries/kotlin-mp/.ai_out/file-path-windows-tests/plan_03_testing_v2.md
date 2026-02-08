# Testing Strategy - FilePath Windows Tests (v2 - Revised)

## Expected Test Results

### Unix Tests (6 new tests)
All 6 new tests: **EXPECTED TO PASS**
- parent() with trailing slash
- name() with relative path
- name() with multiple dots
- stripOutermostExtension() with double dots
- stripOutermostExtension() with dot in directory
- resolveStrictlyPrefixed() with spaces

### Windows Tests (15 core tests)
After implementation fixes applied:
- Root path tests (3): **EXPECTED TO PASS**
- Basic path operations (4): **EXPECTED TO PASS**
- Path normalization (2): **EXPECTED TO PASS**
- isHidden tests (2): **EXPECTED TO PASS** (documents current dot-prefix behavior)
- Edge cases (2): **EXPECTED TO PASS**
- Existence tests (2): **EXPECTED TO PASS**

---

## Test Execution

### Running Unix Tests
```bash
export ASGARD_RUN_INTEG_TESTS=true
./gradlew singleJvmTestAuto -PtestClass="com.asgard.core.file.impl.FilePathImplUnixyIntegTest"
```

### Running Windows Tests
```bash
set ASGARD_RUN_INTEG_TESTS=true
.\gradlew singleJvmTestAuto -PtestClass="com.asgard.core.file.impl.FilePathImplWindowsIntegTest"
```

---

## Verification Checklist

Before submitting:
- [ ] All 6 new Unix tests pass on Mac/Linux
- [ ] All existing Unix tests still pass (no regressions)
- [ ] Implementation fixes applied and tested
- [ ] Windows test file created
- [ ] (Future) Windows tests verified on Windows machine
