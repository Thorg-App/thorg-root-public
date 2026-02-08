# Plan Review: Migrate Clean to Gradle

## Summary
**Overall Assessment: NEEDS_REVISION**

The plan is well-structured and moves in the right direction, but has several issues that need to be addressed before implementation. The core approach is sound (using Gradle's Delete task for cross-platform compatibility), but there are gaps in coverage, potential errors in the implementation details, and some unclear aspects.

## Strengths

1. **Clear Objective**: The plan clearly articulates the goal of replacing shell-based clean scripts with Gradle tasks for cross-platform compatibility.

2. **Good Task Organization**: The separation of concerns into `cleanTs`, `cleanKotlin`, and `cleanAll` follows the Single Responsibility Principle and provides useful granularity.

3. **Backward Compatibility**: The plan maintains existing APIs (`npm run clean` and `./clean.sh`) so developers don't need to change their workflows.

4. **Cross-platform Focus**: Using Gradle's `Delete` task instead of shell commands like `rimraf` and `rm -rf` is the right approach for Windows/Linux compatibility.

5. **Comprehensive Documentation**: Good documentation in task descriptions and helpful doLast messages.

6. **Identified Missing Module**: Correctly identified that `thorg-test-tools-ts` was missing from the original clean.sh.

## Issues/Concerns

### HIGH Priority Issues

1. **[HIGH] Missing webview/dist Directory**
   - The plan cleans `webview/*.d.ts` files but does NOT include `webview/dist` directory
   - Current clean.sh cleans: `./dist ./out` which includes webview build output
   - The webview has a tsconfig.json so it likely generates build artifacts
   - **Impact**: Incomplete clean will leave stale webview artifacts

2. **[HIGH] Missing webview tsconfig.tsbuildinfo**
   - The plan includes tsconfig.tsbuildinfo for all modules except webview
   - Based on directory structure, webview should have its own tsconfig.tsbuildinfo
   - **Impact**: Incomplete clean will leave stale TypeScript build info

3. **[HIGH] Incorrect Root clean.sh Implementation**
   - The proposed clean.sh removes the `eai` wrapper entirely
   - Looking at the current implementation, `eai` appears to be a project-specific wrapper for error handling and logging
   - The plan's simplified version calls `npm run gradle` but the current clean.sh uses `eai npm run clean`
   - **Impact**: May break error handling or logging conventions in the project

### MEDIUM Priority Issues

4. **[MEDIUM] Unclear eai Wrapper Handling**
   - The notes mention "The `eai` prefix in original clean.sh was a shell wrapper; simplified version calls npm directly"
   - This assumption needs verification - if `eai` is a critical project wrapper, removing it could break conventions
   - **Recommendation**: Preserve the `eai` wrapper pattern if it's used throughout the project

5. **[MEDIUM] Missing Verification of rimraf Removal**
   - The plan removes dependency on `rimraf` but doesn't verify if rimraf is used elsewhere
   - Should check if rimraf can be removed from package.json dependencies
   - **Impact**: Minor - rimraf may remain as unused dependency

6. **[MEDIUM] fileTree Pattern May Be Too Broad**
   - The `delete(fileTree("src") { include("**/*.d.ts", "**/*.d.ts.map") })` pattern searches from root src
   - Should be more specific to avoid accidentally deleting legitimate declaration files if any exist
   - Current shell script is more explicit with specific directories

### LOW Priority Issues

7. **[LOW] Task Group Semantics**
   - All tasks use `group = "build"` but these are clean tasks
   - Consider using a more specific group like "cleanup" or "clean" for better organization
   - Would make `./gradlew tasks` output clearer

8. **[LOW] Success Messages Consistency**
   - doLast messages use different formats:
     - "Clean TypeScript artifacts completed successfully"
     - "Clean Kotlin artifacts completed successfully"
     - "Full clean completed successfully"
   - Consider aligning with existing project conventions (the shell script uses "✅ Clean completed successfully")

9. **[LOW] Missing Root-Level tsconfig.tsbuildinfo Cleanup**
   - Plan includes cleaning root tsconfig.tsbuildinfo in cleanTs task
   - But it's listed among module-specific files rather than with root directories (dist/out)
   - Minor organizational issue, functionally correct

## Recommendations

### Critical Changes Required

1. **Add webview Directories to cleanTs**
   ```kotlin
   // Add to cleanTs task after line 42:
   delete("webview/dist")

   // Add to tsconfig.tsbuildinfo section after line 51:
   delete("webview/tsconfig.tsbuildinfo")
   ```

2. **Verify and Preserve eai Wrapper in clean.sh**
   - Search the codebase for other uses of `eai` wrapper
   - If it's a standard wrapper, preserve it in the updated clean.sh:
   ```bash
   main() {
     # Full clean using Gradle (handles TypeScript + Kotlin artifacts)
     eai npm run gradle -- cleanAll
     return 0
   }
   main "${@}" || exit 1
   ```

3. **Make fileTree Patterns More Specific**
   - Instead of `fileTree("src")`, use explicit paths like current implementation:
   ```kotlin
   // More explicit approach matching current behavior:
   delete(fileTree("src") { include("**/*.d.ts", "**/*.d.ts.map") })
   delete(fileTree("webview/src") { include("**/*.d.ts", "**/*.d.ts.map") })
   // (keep existing module-specific fileTree calls)
   ```
   - OR verify that root "src" and "webview" don't have subdirectories that need separate handling

### Nice-to-Have Improvements

4. **Consider Using "cleanup" Task Group**
   ```kotlin
   group = "cleanup"  // Instead of "build"
   ```

5. **Add Pre-implementation Verification Step**
   - Before Step 1, add a verification step:
     - Search for all uses of `eai` in the project
     - Verify rimraf usage (can it be removed from dependencies?)
     - List all directories that currently get created during build to ensure complete coverage

6. **Add Rollback Instructions**
   - Include a section on how to rollback if the Gradle approach causes issues
   - Keep the old clean.sh as clean.sh.backup during initial deployment

## Verification Plan Gaps

The verification section (Step 5) is good but should be expanded:

1. **Add Negative Test**: Verify that clean actually removes files
   - Run build to create artifacts
   - Run clean
   - Verify all expected directories/files are gone

2. **Add Windows-Specific Verification**
   - Explicitly test on Windows since that's a primary motivation
   - Test both `npm run clean` and `./gradlew cleanAll` on Windows

3. **Add Performance Comparison**
   - Compare execution time of old vs new approach (should be similar or faster)

## Missing Considerations

1. **No Discussion of .gitignore Impact**
   - Are all cleaned directories in .gitignore?
   - Should they be?

2. **No Consideration of Parallel Builds**
   - If someone runs build and clean simultaneously, what happens?
   - Gradle handles this, but worth documenting

3. **No Migration Strategy**
   - Should this be feature-flagged?
   - Should old scripts be kept for one release cycle?

## Conclusion

**Verdict**: The plan demonstrates good understanding of the problem and proposes a sound solution, but requires revisions before implementation.

**Readiness**: NOT READY for implementation without addressing HIGH priority issues.

**Required Actions Before Implementation**:
1. Add webview/dist and webview/tsconfig.tsbuildinfo to cleanTs task
2. Investigate and properly handle the `eai` wrapper pattern
3. Verify fileTree patterns won't accidentally delete legitimate files
4. Add the missing verification steps

**Recommended Actions**:
1. Consider the task group naming suggestion
2. Add rollback plan
3. Expand verification to include negative tests and Windows-specific testing

**Estimated Impact of Issues**:
- HIGH issues: Could result in incomplete cleaning and/or broken scripts (100% must fix)
- MEDIUM issues: Could result in inconsistency with project patterns (should fix)
- LOW issues: Minor organizational/UX improvements (nice to have)

The core architectural decision (Gradle Delete tasks) is sound and aligns well with KISS and cross-platform goals. Once the coverage gaps are addressed, this should be a solid improvement.
