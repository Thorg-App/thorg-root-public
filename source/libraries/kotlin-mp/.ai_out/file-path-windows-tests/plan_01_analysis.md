# Test Coverage Analysis - FilePath

## Existing Test Coverage (FilePathImplUnixyIntegTest.kt)

### Test Categories Currently Covered

| Category | Test Count | Description |
|----------|------------|-------------|
| resolveStrictlyPrefixed() | 8 tests | Path resolution with subpaths |
| stripParentPath()/relativeTo() | 9 tests | Parent path stripping |
| parent() | 4 tests | Parent directory retrieval |
| absolutePath | 6 tests | Absolute path normalization |
| contains() | 8 tests | String containment check |
| name() | 3 tests | File name extraction |
| stripOutermostExtension() | 10 tests | Extension removal |
| toFile() | 1 test | File conversion |
| addExtension() | 7 tests | Extension addition |
| equality | 3 tests | Path equality |
| verifyExists() | 3 tests | Existence verification |
| isHidden | 8 tests | Hidden file detection |
| relativeNormalizedPathStr | 6 tests | Relative path normalization |
| toDirectory() | 2 tests | Directory conversion |
| exists() | 4 tests | Path existence check |
| verifyDoesNotExists() | 3 tests | Non-existence verification |
| Constructor/normalization | 2 tests | Path construction edge cases |
| hashCode() | 4 tests | Hash code behavior |

**Total: ~91 test cases**

## Missing Test Cases for Unix File

### 1. Edge Cases for resolveStrictlyPrefixed()
- Resolving with path containing spaces

### 2. Edge Cases for parent()
- When path has trailing slash

### 3. Edge Cases for name()
- Relative path without directory components
- Path with multiple consecutive dots

### 4. Edge Cases for stripOutermostExtension()
- Path with double dots before extension
- Directory has dot but filename does not

## Priority Ranking (High Value / Low Effort)

| Priority | Test Case | Reason |
|----------|-----------|--------|
| HIGH | parent() with trailing slash | Common real-world scenario |
| HIGH | name() with relative path | Used frequently in app |
| MEDIUM | resolveStrictlyPrefixed() with spaces | File names often have spaces |
| MEDIUM | stripOutermostExtension() with double dots | Edge case that could cause bugs |
