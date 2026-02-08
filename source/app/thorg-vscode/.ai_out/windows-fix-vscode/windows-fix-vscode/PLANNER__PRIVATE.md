# PLANNER Private Context: Platform-Agnostic Test Paths

## Session Notes (2026-01-23)

### Key Discoveries

1. **PlatformDetector is well-established**
   - Location: `thorg-core-ts/src/core/util/platform/PlatformDetector.ts`
   - Methods: `isWindows()`, `isUnixy()`, `getPlatformType()`, `FILE_SEPARATOR`
   - Has `_resetCacheForTesting()` for test isolation

2. **Existing Path Classes are Cross-Platform**
   - `AbsoluteFilePath`, `RelativeFilePath`, `FilePath` all use Node's `path` module
   - They already handle cross-platform path operations correctly
   - The issue is purely in test data (hardcoded string literals)

3. **Test Utility Structure**
   - `thorg-core-ts/src/testUtil/` is the standard location for test utilities
   - `TestPathFinder` already exists there - sets good precedent
   - Barrel exports via `index.ts` files

4. **Pattern Categories Found**

   a. **Workspace paths**: `/workspace`, `/workspace/path`
      - Used in: Handler tests, workspace initialization

   b. **User home paths**: `/home/user/...`
      - Used in: Vault paths, config paths, .thorg directory

   c. **System paths**: `/usr/bin/java`
      - Used in: Java diagnostics, CLI runner tests

   d. **Generic mock paths**: `/path/to/vault1`, `/test/file.log`
      - Used everywhere as placeholder paths

5. **Existing Platform Handling Examples**
   ```typescript
   // From AbsoluteFilePath.test.ts
   const currentPlatform = PlatformDetector.getPlatformType();
   const isWindows = currentPlatform === PlatformType.WINDOWS;
   const isUnixLike = currentPlatform === PlatformType.UNIX_LIKE;

   describe.skipIf(!isUnixLike)('Unix-Like Specific Tests', () => { ... });
   describe.skipIf(!isWindows)('Windows Specific Tests', () => { ... });
   ```

### Files with Highest Impact

1. `ThorgDevCliRunner.test.ts` - 15+ instances, complex mocking
2. `RegisterVaultHandler.test.ts` - 10+ instances, message assertions
3. `CaptureLogsReportFormatter.test.ts` - 12+ instances, markdown output
4. `FocusNoteChangeHandlerSendToServer.test.ts` - 10+ instances

### Design Decisions Made

1. **TestPaths as static utility** - Simpler than factory pattern, matches existing style
2. **Use node's path.join** - Already cross-platform, no need to reinvent
3. **Keep in testUtil** - Not part of production code, matches existing pattern
4. **No environment variables** - KISS principle, paths are just for mocking

### Implementation Order Rationale

Phase 1 first because all other phases depend on TestPaths utility.
Phases 2-5 can technically be done in parallel, but grouped by:
- Coupling (handler tests together)
- Location (core-ts tests together)
- Complexity (simpler phases last)

### Potential Issues to Watch

1. **String assertions containing paths**
   ```typescript
   expect(result.errorMessage).toContain('/usr/bin/java');
   ```
   Must use `TestPaths.javaExecutable()` in assertion too.

2. **Path comparisons in message templates**
   ```typescript
   expect(mockConfirmationFactory.confirm).toHaveBeenCalledWith({
     title: 'Initialize [/workspace] as Thorg Workspace?',
   });
   ```
   Need to interpolate TestPaths into the expected string.

3. **Mock objects with path properties**
   ```typescript
   mockFilePath = {
     path: '/path/to/thorgDevCli-1.0.0-uberJar.jar',
     ...
   };
   ```
   Must update the mock initialization.

### Commands Reference

```bash
# Run all tests
npm run test

# Run core tests only
npm run test:core

# Run VSCode tests
npm run test:vscode

# Run single vitest file
./single_vitest.sh <xxx.test.ts>

# Compile everything
./compile.sh
```

### Related Deep Memories
- `in-test-code-be-liberal-with-library-usage.md` - May be relevant for using os-tmp-dir or similar

---

*Last updated: 2026-01-23*
