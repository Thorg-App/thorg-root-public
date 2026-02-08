# Windows Compatibility Fixes - Implementation Plan

**Date**: 2026-01-23
**Analysis Source**: `.ai_out/windows-compat-analysis/windows-fix/IMPLEMENTOR_WITH_SELF_PLAN__PUBLIC.md`

---

## 1. Problem Understanding

### Goal
Fix all identified Windows compatibility issues in production code to enable Thorg to run correctly on Windows.

### Key Constraints
- Follow KISS - simple, targeted fixes
- Follow DRY - create/reuse utilities where patterns repeat
- Tests must pass on Linux, Mac, AND Windows
- Sandbox/benchmark code is explicitly OUT OF SCOPE (per task constraints)

### Scope Clarification (After Analysis)

| Issue | Status | Rationale |
|-------|--------|-----------|
| `InitializeWorkspaceHandler.ts:64` | **FALSE POSITIVE** | Uses `Directory.resolve()` which internally uses `path.resolve()` - cross-platform safe |
| `LinkContent.kt:47` | **FALSE POSITIVE** | The `"/"` is Thorg wiki-link format, NOT a filesystem path |
| `BenchmarkRoundtripDevSubCommand.ts:35` | **OUT OF SCOPE** | Benchmark/dev tool |

### Issues to Fix

**HIGH PRIORITY (Blocking for Windows)**
1. Hardcoded `/tmp/` paths (3 files)
2. Line endings handling (5 files)

---

## 2. High-Level Architecture

### Existing Utilities to Reuse

| Utility | Location | Purpose |
|---------|----------|---------|
| `getTmpDirRoot()` | `asgardIncludedBuild/asgardBuildConfig/src/jvmMain/kotlin/com/asgard/platform/TmpDirRoot.jvm.kt` | Cross-platform temp directory for JVM |
| `os.tmpdir()` | Node.js `os` module | Cross-platform temp directory for TypeScript |

### New Patterns to Introduce

| Pattern | Language | Description |
|---------|----------|-------------|
| `Regex("\\r?\\n")` | Kotlin | Split on both `\n` and `\r\n` |
| `/\r?\n/` | TypeScript | Split on both `\n` and `\r\n` |

---

## 3. Implementation Phases

### Phase 1: Kotlin Core Utilities

**Goal**: Fix core string utilities that affect multiple consumers

**Components Affected**: `asgardCore`

#### Fix 1.1: StringExtensions.splitLines()

**File**: `asgardCore/src/commonMain/kotlin/com/asgard/core/extensions/StringExtensions.kt`
**Line**: 8

**Current Code**:
```kotlin
fun String.splitLines(): List<String> = this.split("\n")
```

**Proposed Fix**:
```kotlin
fun String.splitLines(): List<String> = this.split(Regex("\\r?\\n"))
```

**Rationale**: Uses regex to match optional `\r` before `\n`, handling both Unix (`\n`) and Windows (`\r\n`) line endings.

**Test Requirements**:
- Add test case with `\r\n` line endings
- Add test case with mixed line endings (`\n` and `\r\n` in same string)
- Verify existing `\n` behavior unchanged

#### Fix 1.2: StringExtensions.containsNewLine()

**File**: `asgardCore/src/commonMain/kotlin/com/asgard/core/extensions/StringExtensions.kt`
**Line**: 14

**Current Code**:
```kotlin
fun String.containsNewLine(): Boolean = this.contains("\n")
```

**Assessment**: This checks for presence, not splitting. Since `\r\n` contains `\n`, this actually works correctly. **NO CHANGE NEEDED**.

#### Fix 1.3: YamlMapperDefault.trimEnd()

**File**: `asgardCore/src/jvmMain/kotlin/com/asgard/core/serialization/yaml/impl/YamlMapperDefault.kt`
**Line**: 49

**Current Code**:
```kotlin
return yamlFactory().dump(snakeYamlMap).trimEnd('\n')
```

**Proposed Fix**:
```kotlin
return yamlFactory().dump(snakeYamlMap).trimEnd('\n', '\r')
```

**Rationale**: `trimEnd` with multiple chars removes all trailing occurrences of any of those chars. This handles both `\n` (Unix) and `\r\n` (Windows) trailing sequences.

**Test Requirements**:
- Add test verifying trailing `\r\n` is removed
- Verify existing behavior unchanged for `\n` only

**Dependencies**: None

**Verification**: Run `./gradlew asgardCore:jvmTest`

---

### Phase 2: Kotlin Test Infrastructure

**Goal**: Fix test infrastructure to use cross-platform temp directories

**Components Affected**: `asgardGitDrivenTest`

#### Fix 2.1: GitIntegTestRepoInitializer

**File**: `asgardGitDrivenTest/src/jvmMain/kotlin/com/asgard/gitTestTools/GitIntegTestRepoInitializer.kt`
**Lines**: 47-48

**Current Code**:
```kotlin
val localPath = "/tmp/test-local-repo_$uuid"
val remotePath = "/tmp/test-remote-repo_$uuid"
```

**Proposed Fix**:
```kotlin
import com.asgard.platform.getTmpDirRoot

// Inside setupEmptyTestRepoPair:
val tmpDir = getTmpDirRoot()
val localPath = "$tmpDir/test-local-repo_$uuid"
val remotePath = "$tmpDir/test-remote-repo_$uuid"
```

**Rationale**: `getTmpDirRoot()` already exists and returns platform-appropriate temp directory. String interpolation with `"/"` is safe here because we're constructing a path, and the function already normalizes trailing slashes.

**Alternative** (more explicit):
```kotlin
import java.io.File

val tmpDir = getTmpDirRoot()
val localPath = File(tmpDir, "test-local-repo_$uuid").absolutePath
val remotePath = File(tmpDir, "test-remote-repo_$uuid").absolutePath
```

**Test Requirements**: Existing integration tests should pass on Windows (this IS the fix for them)

**Dependencies**: Phase 1 completion not required

**Verification**: Run integration tests on Windows machine or VM

---

### Phase 3: TypeScript Line Endings

**Goal**: Fix TypeScript code that splits or checks for line endings

**Components Affected**: `thorg-core-ts`

#### Fix 3.1: ReadonlyGitIgnoreFile.ts

**File**: `thorg-vscode/thorg-core-ts/src/core/file/gitIgnore/base/impl/ReadonlyGitIgnoreFile.ts`
**Line**: 11

**Current Code**:
```typescript
gitIgnoreContent
  .split('\n')
```

**Proposed Fix**:
```typescript
gitIgnoreContent
  .split(/\r?\n/)
```

**Test Requirements**:
- Add test with `\r\n` line endings in gitignore content
- Verify pattern matching works correctly

#### Fix 3.2: GitIgnoreFile.ts

**File**: `thorg-vscode/thorg-core-ts/src/core/file/gitIgnore/base/GitIgnoreFile.ts`
**Line**: 55

**Current Code**:
```typescript
if (newContent.length > 0 && !newContent.endsWith('\n')) {
  newContent += '\n';
}
```

**Analysis**: This code ensures the file ends with a newline before appending new entries. The issue is that on Windows, the file might end with `\r\n`. However:
- If file ends with `\r\n`, `endsWith('\n')` returns `true` (correct behavior)
- The code adds `\n`, which is fine for gitignore (git normalizes line endings)

**Assessment**: **NO CHANGE NEEDED**. The current code works correctly because:
1. `\r\n` ends with `\n`, so check passes
2. Git normalizes gitignore line endings

#### Fix 3.3: JavaVersionCheckerL0.ts

**File**: `thorg-vscode/thorg-core-ts/src/core/startup/JavaVersionCheck/JavaVersionCheckerL0.ts`
**Line**: 130

**Current Code**:
```typescript
const outputPreview = outputToParse ? outputToParse.split('\n')[0] : 'No output received';
```

**Proposed Fix**:
```typescript
const outputPreview = outputToParse ? outputToParse.split(/\r?\n/)[0] : 'No output received';
```

**Rationale**: Java version output may have Windows line endings when running on Windows.

**Test Requirements**:
- Add test with simulated Windows output containing `\r\n`
- Verify first line extraction works correctly

**Dependencies**: None

**Verification**: Run TypeScript tests

---

### Phase 4: TypeScript Temp Paths

**Goal**: Replace hardcoded `/tmp/` paths with cross-platform alternatives

**Components Affected**: `thorg-core-ts`

#### Fix 4.1: FileOut.ts

**File**: `thorg-vscode/thorg-core-ts/src/core/logging/FileOut.ts`
**Lines**: 8-11

**Current Code**:
```typescript
// [Log Path (Dry Violation)](thorg://notes/fnwmrv0bhhlsc0duwy890bi)
const logDir = path.join('/tmp/thorg/');
```

**Proposed Fix**:
```typescript
import * as os from 'os';

// [Log Path (Dry Violation)](thorg://notes/fnwmrv0bhhlsc0duwy890bi)
const logDir = path.join(os.tmpdir(), 'thorg');
```

**Rationale**: `os.tmpdir()` returns the platform-specific temp directory.

**Test Requirements**:
- Verify log file is created in correct temp location on Windows
- Manual verification or CI on Windows

#### Fix 4.2: IntegFactory.ts

**File**: `thorg-vscode/thorg-core-ts/src/testUtil/testSetup/IntegFactory.ts`
**Line**: 148

**Current Code**:
```typescript
return new TmpTestDirectory(new AbsoluteFilePath('/tmp/asgard_test'));
```

**Proposed Fix**:
```typescript
import * as os from 'os';
import * as path from 'path';

// At class level or in getter:
return new TmpTestDirectory(new AbsoluteFilePath(path.join(os.tmpdir(), 'asgard_test')));
```

**Rationale**: Uses Node.js cross-platform temp directory API.

**Test Requirements**: Integration tests should work on Windows after this fix

**Dependencies**: None

**Verification**: Run integration tests on Windows

---

## 4. Technical Considerations

### Line Ending Regex Pattern

The pattern `\r?\n` means:
- `\r?` - zero or one carriage return
- `\n` - one newline

This matches:
- `\n` (Unix/Mac)
- `\r\n` (Windows)
- Does NOT match standalone `\r` (old Mac OS 9, extremely rare)

### Temp Directory Behavior

| Platform | `os.tmpdir()` / `java.io.tmpdir` |
|----------|----------------------------------|
| Linux | `/tmp` |
| macOS | `/var/folders/...` or `/tmp` |
| Windows | `C:\Users\<user>\AppData\Local\Temp` |

### Thread Safety

- Kotlin `getTmpDirRoot()` - Safe, reads system property
- TypeScript `os.tmpdir()` - Safe, reads environment

---

## 5. Testing Strategy

### Unit Tests to Add

1. **StringExtensions.splitLines() tests**:
   - `"a\nb\nc"` splits to `["a", "b", "c"]`
   - `"a\r\nb\r\nc"` splits to `["a", "b", "c"]`
   - `"a\nb\r\nc"` (mixed) splits to `["a", "b", "c"]`

2. **YamlMapperDefault tests**:
   - Verify no trailing `\n` or `\r\n` in output

3. **ReadonlyGitIgnoreFile tests**:
   - Test with `pattern1\r\npattern2\r\n` content

4. **JavaVersionCheckerL0 tests**:
   - Test with `"java version \"17.0.1\"\r\nJava(TM)..."` output

### Integration Test Verification

After all phases:
1. Run full Kotlin test suite: `./gradlew jvmTest`
2. Run full TypeScript test suite
3. Ideally run on Windows CI or local Windows machine

### Edge Cases to Verify

- Empty strings with splitLines
- Strings ending with line separator (should produce empty last element)
- Gitignore files with only comments/empty lines

---

## 6. Acceptance Criteria

### Phase 1 Complete When:
- [ ] `splitLines()` handles both `\n` and `\r\n`
- [ ] `YamlMapperDefault.toYamlString()` removes trailing `\r` and `\n`
- [ ] All existing `asgardCore` tests pass
- [ ] New unit tests for Windows line endings pass

### Phase 2 Complete When:
- [ ] `GitIntegTestRepoInitializer` uses `getTmpDirRoot()`
- [ ] Integration tests pass (ideally verified on Windows)

### Phase 3 Complete When:
- [ ] `ReadonlyGitIgnoreFile` splits on `/\r?\n/`
- [ ] `JavaVersionCheckerL0` splits on `/\r?\n/`
- [ ] TypeScript tests pass

### Phase 4 Complete When:
- [ ] `FileOut.ts` uses `os.tmpdir()`
- [ ] `IntegFactory.ts` uses `os.tmpdir()`
- [ ] TypeScript integration tests pass

### Overall Complete When:
- [ ] All phases complete
- [ ] Full test suite passes on Linux/Mac
- [ ] Verification on Windows (manual or CI)

---

## 7. Open Questions / Decisions Needed

1. **Line ending normalization vs preservation**: Current approach preserves original behavior (splits but doesn't normalize). Is there a need for `normalizeLineEndings()` in production code?
   - **Recommendation**: Keep scope minimal for now - fix splitting only.

2. **Shared TypeScript utility**: Should we create a shared `splitLines()` function in TypeScript?
   - **Recommendation**: Not needed - inline `/\r?\n/` pattern is clear and only used in 2 places.

3. **Windows CI**: Is there Windows CI available to verify fixes?
   - **Recommendation**: Add Windows CI if not present, or document manual verification procedure.

---

## Summary

| Phase | Files Changed | Risk | Effort |
|-------|---------------|------|--------|
| 1 - Kotlin Core | 2 | Low | 30 min |
| 2 - Kotlin Tests | 1 | Low | 15 min |
| 3 - TS Line Endings | 2 | Low | 20 min |
| 4 - TS Temp Paths | 2 | Low | 15 min |
| **Total** | **7** | **Low** | **~1.5 hrs** |

All fixes are straightforward pattern replacements with clear, well-tested alternatives. No architectural changes required.
