---
spec: "com.asgard.core.file.impl.FilePathFactoryUnixyIntegTest"
status: PASSED
total: 19
passed: 19
failed: 0
skipped: 0
---

- FilePathFactoryUnixyIntegTest
  - addToPath
    - [PASS] WHEN ./prefixed THEN add to path
    - [PASS] WHEN absolute subpath THEN throw
    - [PASS] WHEN adding nested path THEN creates full path
    - [PASS] WHEN path contains .. navigation THEN normalizes correctly
    - [PASS] WHEN simple value THEN add to path
  - createPath
    - [PASS] WHEN multiple segments with .. navigation THEN normalizes correctly
    - [PASS] WHEN path contains .. navigation THEN normalizes correctly
    - [PASS] WHEN path has trailing slash THEN trailing slash is removed
    - [PASS] WHEN path is root / THEN trailing slash is preserved
    - [PASS] WHEN single absolute path THEN returns that path
    - [PASS] WHEN single relative path starting with ./ THEN resolves relative to working directory
    - [PASS] should create a correct path from given segments
    - [PASS] should normalize the path correctly
    - [PASS] should throw on empty path segments
  - createPathRelativeToDir
    - [PASS] WHEN relativePath consists of multiple components THEN it creates a normalized FilePath including all components
    - [PASS] WHEN relativePath contains . current directory THEN normalizes correctly
    - [PASS] WHEN relativePath has multiple .. navigations THEN normalizes correctly
    - [PASS] WHEN relativePath includes navigation up THEN it creates a normalized FilePath resolving '..' properly
    - [PASS] WHEN relativePath is a single directory THEN it creates a normalized FilePath including that directory
