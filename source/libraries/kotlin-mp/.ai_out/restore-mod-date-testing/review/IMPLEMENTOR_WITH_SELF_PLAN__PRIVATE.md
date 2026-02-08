# IMPLEMENTOR_WITH_SELF_PLAN__PRIVATE.md

## Task Understanding
Restore the modification date testing in `EmptySpaceInQueryPrioritizesVisitedDataIntegTest.kt` which was disabled because:
- After switching from frontmatter "updated" field to OS mtime, all test files get identical timestamps after git checkout
- This makes ordering by modification date indeterminate for test files

## Codebase Recon
1. Test file: `thorgCore/src/jvmTest/kotlin/com/thorg/core/index/searchIndex/impl/focusedTests/EmptySpaceInQueryPrioritizesVisitedDataIntegTest.kt`
2. Test uses `ThorgKernelDescribeSpecConfig.forIntegTestPrepopulated(1000, ...)` which creates 1000 prepopulated notes
3. The kernel factory uses `TestWorkspaceCreator.createNewWorkspaceWith1VaultPopulated` which copies notes
4. `Note` interface has `file: File` property with `absoluteNormalizedPathStr` for file path
5. Setting last modified time on JVM: `Files.setLastModifiedTime(Paths.get(path), FileTime.fromMillis(millis))`

## Plan

**Goal**: Re-enable mod date testing by touching test files with different timestamps during test setup

**Steps**:
1. [x] Understand existing test structure and prepopulated notes mechanism
2. [x] Add logic in the test to set different modification times on test files BEFORE searching
3. [x] Re-enable the mod date testing tests with the original logic
4. [x] Run tests to verify

**Testing**: Run the specific test class to verify all tests pass - ALL PASSED

**Files touched**:
- `thorgCore/src/jvmTest/kotlin/com/thorg/core/index/searchIndex/impl/focusedTests/EmptySpaceInQueryPrioritizesVisitedDataIntegTest.kt`

## Implementation Notes
- The test creates notes via `TestWorkspaceCreator.createNewWorkspaceWith1VaultPopulated` which copies files
- Files are then parsed and indexed with osUpdatedMillis cached in the Note objects
- Solution: After initial indexing, set different timestamps on files and trigger re-indexing via `emitFileModified`
- Key insight: After re-indexing, Note object references change, so comparisons must use Note IDs, not object equality

## Status: COMPLETE
