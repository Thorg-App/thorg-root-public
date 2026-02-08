# PLANNER Private State - Windows Compatibility Fixes

## Analysis Summary

### Issues Verified in Code Review

**Priority 1 - Hardcoded `/tmp/` (BLOCKING)**
1. `GitIntegTestRepoInitializer.kt:47-48` - Test repos at `/tmp/test-*-repo_$uuid`
2. `FileOut.ts:11` - Logging at `/tmp/thorg/`
3. `IntegFactory.ts:148` - Test temp at `/tmp/asgard_test`
4. `BenchmarkRoundtripDevSubCommand.ts:35` - Benchmark output (can defer - dev tool)

**Priority 2 - Line Endings (WILL CAUSE ISSUES)**
1. `StringExtensions.kt:8` - `splitLines()` = `split("\n")` - CORE UTILITY
2. `ReadonlyGitIgnoreFile.ts:11` - `.split('\n')`
3. `JavaVersionCheckerL0.ts:130` - `.split('\n')[0]`
4. `GitIgnoreFile.ts:55` - `endsWith('\n')` - partial issue
5. `YamlMapperDefault.kt:49` - `trimEnd('\n')` - may leave trailing `\r`

**Priority 3 - Path Separator Issues (EDGE CASES)**
1. `LinkContent.kt:47` - `vault.name + "/"` - This is a Thorg link format, NOT a filesystem path
2. `InitializeWorkspaceHandler.ts:64` - `.thorg/data/workspace_config.json` - ACTUALLY OK (uses path.resolve)

### Existing Utilities Found

1. **Kotlin `getTmpDirRoot()`** - Already exists at `asgardIncludedBuild/asgardBuildConfig/src/jvmMain/kotlin/com/asgard/platform/TmpDirRoot.jvm.kt`
   - Uses `System.getProperty("java.io.tmpdir")`
   - Cross-platform ready

2. **Kotlin `normalizeLineEndings()`** - Exists in test tools at `asgardTestTools/src/commonMain/kotlin/com/asgard/testTools/extensionMethods/StringTestExtensions.kt`
   - Only in test code, not production

3. **TypeScript `os.tmpdir()`** - Pattern already used in tests (e.g., `WorkspaceConfigJsonFile.integtest.ts`)

### False Positives Identified

1. `InitializeWorkspaceHandler.ts:64` - Uses `Directory.resolve()` which internally uses `path.resolve()` - cross-platform safe
2. `LinkContent.kt:47` - The `"/"` is for Thorg link format (wiki-style), not filesystem paths

### Design Decisions

1. **Kotlin splitLines** - Use regex `\r?\n` pattern (matches both `\n` and `\r\n`)
2. **TypeScript line splitting** - Create shared utility function `splitLinesUniversal()` or use regex pattern
3. **Temp directories** - Use platform-appropriate APIs (`os.tmpdir()` for TS, existing `getTmpDirRoot()` for Kotlin)
4. **YamlMapperDefault.kt** - Use `trimEnd('\n', '\r')` to handle both line ending characters
5. **GitIgnoreFile.ts** - Use `endsWith('\n') || endsWith('\r\n')` or just check for any line ending

## Phasing Strategy

**Phase 1: Core Utilities (Kotlin)**
- Fix `splitLines()` - highest impact, affects many callers
- Fix `YamlMapperDefault` `trimEnd`

**Phase 2: Test Infrastructure (Kotlin)**
- Fix `GitIntegTestRepoInitializer.kt` to use `getTmpDirRoot()`

**Phase 3: TypeScript Line Endings**
- Fix `ReadonlyGitIgnoreFile.ts`
- Fix `GitIgnoreFile.ts`
- Fix `JavaVersionCheckerL0.ts`

**Phase 4: TypeScript Temp Paths**
- Fix `FileOut.ts`
- Fix `IntegFactory.ts`

## Risk Assessment

- **LOW**: Changes are isolated and have clear patterns
- **MEDIUM**: `splitLines()` change has wide impact but is simple regex change
- Recommend running full test suite after each phase
