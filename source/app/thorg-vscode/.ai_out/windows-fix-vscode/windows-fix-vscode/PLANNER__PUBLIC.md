# Implementation Plan: Platform-Agnostic Test Paths

## 1. Problem Understanding

### Goal
Make all tests in thorg-vscode platform-agnostic so they work on both Unix and Windows without using `skipIf` for most tests.

### Current State
- 15+ test files contain hardcoded Unix-style paths (e.g., `/workspace/path`, `/home/user/vault`, `/usr/bin/java`)
- These tests fail on Windows because:
  1. Path format expectations are violated (e.g., expecting `/` separators)
  2. Path comparisons fail when `AbsoluteFilePath` normalizes paths differently per platform
  3. Mock path values don't represent valid Windows paths

### Key Constraint
- Only the **abstraction tests themselves** may use `skipIf` for platform-specific behavior
- All **consuming tests** should work on BOTH platforms without skipping

### Assumptions
1. Tests don't need to test actual file system operations with these mock paths (they're for comparison/validation in mocks)
2. The existing `PlatformDetector` class is stable and can be relied upon
3. Mock paths don't need to point to real files - they just need to be syntactically valid for the platform

---

## 2. High-Level Architecture

### Design Decision: Test Path Factory Pattern

Create a `TestPaths` utility class that generates platform-appropriate paths for testing. This is the simplest solution that delivers maximum value (80/20 principle).

```
┌─────────────────────────────────────────────────────────────────┐
│                      Test Files                                  │
│  RegisterVaultHandler.test.ts, NoteUtil.test.ts, etc.           │
└─────────────────────────────────────────────────────────────────┘
                              │
                              ▼
┌─────────────────────────────────────────────────────────────────┐
│                     TestPaths Utility                            │
│  - workspace() → '/workspace' or 'C:\workspace'                  │
│  - home() → '/home/user' or 'C:\Users\TestUser'                 │
│  - javaExecutable() → '/usr/bin/java' or 'C:\Program Files\...' │
│  - vaultPath(name) → platform-appropriate vault path            │
└─────────────────────────────────────────────────────────────────┘
                              │
                              ▼
┌─────────────────────────────────────────────────────────────────┐
│                   PlatformDetector (existing)                    │
│  - isWindows(), isUnixy(), FILE_SEPARATOR                       │
└─────────────────────────────────────────────────────────────────┘
```

### Why This Approach?
1. **Minimal changes to existing tests** - Just replace string literals with function calls
2. **Single point of truth** - All platform-specific path logic in one place
3. **Easy to understand** - No complex abstractions, just a utility class
4. **DRY** - No need to repeat platform detection in every test file
5. **Testable** - The utility itself can have platform-specific tests

---

## 3. Implementation Phases

### Phase 1: Create TestPaths Utility

**Goal:** Create the core test path abstraction

**Components Affected:**
- New file: `thorg-core-ts/src/testUtil/path/TestPaths.ts`
- Update: `thorg-core-ts/src/testUtil/path/index.ts` (barrel export)

**Key Steps:**
1. Create `TestPaths` class with static methods for common path patterns
2. Use `PlatformDetector.isWindows()` to determine path format
3. Export from the testUtil barrel file

**Interface Design:**
```typescript
export class TestPaths {
  // Base paths
  static workspace(): string          // '/workspace' or 'C:\workspace'
  static home(): string               // '/home/user' or 'C:\Users\TestUser'
  static root(): string               // '/' or 'C:\'

  // Specific paths
  static javaExecutable(): string     // '/usr/bin/java' or 'C:\Program Files\Java\bin\java.exe'
  static vaultPath(name: string): string  // '/path/to/{name}' or 'C:\vaults\{name}'
  static logFile(name: string): string    // '/test/{name}' or 'C:\test\{name}'
  static thorgDir(): string           // '/home/user/.thorg' or 'C:\Users\TestUser\.thorg'

  // Path construction
  static join(...segments: string[]): string  // Platform-aware path.join
  static absolute(segments: string[]): string // Build absolute path from segments
}
```

**Verification:**
- [ ] TestPaths.test.ts passes on current platform
- [ ] All methods return syntactically valid paths for the platform

**Dependencies:** None (this is the foundation)

**Estimated Complexity:** LOW - Simple utility class with straightforward logic

---

### Phase 2: Fix Handler Tests (VSCode Extension Layer)

**Goal:** Update handler tests to use TestPaths

**Components Affected:**
- `src/vscode/commands/vault/RegisterVaultHandler.test.ts`
- `src/vscode/commands/vault/DeregisterVaultHandler.test.ts`
- `src/vscode/commands/workspace/InitializeWorkspaceHandler.test.ts`
- `src/vscode/listener/NoteInteractionListener/*.test.ts`
- `src/vscode/search/createNote/CreateNewNoteHandler.test.ts`

**Key Steps:**
1. Import `TestPaths` from `@thorg/core` (via thorg-core-ts)
2. Replace hardcoded paths with `TestPaths` calls:
   - `/workspace/path` → `TestPaths.workspace()`
   - `/path/to/vault1` → `TestPaths.vaultPath('vault1')`
   - `/workspace/my-vault/root.md` → `TestPaths.join(TestPaths.workspace(), 'my-vault', 'root.md')`
3. Update assertion expectations to use the same `TestPaths` calls

**Pattern Examples:**

Before:
```typescript
vi.mocked(mockWorkspacePathProvider.getFirstWorkspaceFolderPath).mockReturnValue('/workspace');
expect(mockFileOpener.openFilePath).toHaveBeenCalledWith('/workspace/path/my-new-vault/root.md');
```

After:
```typescript
vi.mocked(mockWorkspacePathProvider.getFirstWorkspaceFolderPath).mockReturnValue(TestPaths.workspace());
expect(mockFileOpener.openFilePath).toHaveBeenCalledWith(
  TestPaths.join(TestPaths.workspace(), 'path', 'my-new-vault', 'root.md')
);
```

**Verification:**
- [ ] All modified tests pass on Unix
- [ ] `npm run test` completes without errors

**Dependencies:** Phase 1

**Estimated Complexity:** MEDIUM - Many files, straightforward replacements

---

### Phase 3: Fix Core Library Tests (thorg-core-ts)

**Goal:** Update core library tests to use TestPaths

**Components Affected:**
- `thorg-core-ts/src/core/thorgClient/util/NoteUtil.test.ts`
- `thorg-core-ts/src/core/logging/combinedLogs/InMemoryLogsCollector.test.ts`
- `thorg-core-ts/src/core/logging/combinedLogs/LogFileFinder.test.ts`
- `thorg-core-ts/src/core/logging/combinedLogs/CombinedLogsCollectorFactory.test.ts`
- `thorg-core-ts/src/core/logging/combinedLogs/readin/LogLineParser.test.ts`
- `thorg-core-ts/src/core/logging/combinedLogs/readin/data/CollectInMemoryResult.test.ts`
- `thorg-core-ts/src/core/file/path/*.test.ts` (review only - may need special handling)
- `thorg-core-ts/src/core/ui/QuickPickLabelFormatter.test.ts`
- `thorg-core-ts/src/core/event/FocusNoteChange/*.test.ts`

**Key Steps:**
1. Import `TestPaths` from testUtil
2. Replace hardcoded paths pattern by pattern
3. For Directory/AbsoluteFilePath instantiation, use `TestPaths` methods

**Pattern Examples:**

Before:
```typescript
const testFilePath = new AbsoluteFilePath('/test/file.log');
mockDirectory = new Directory('/mock/logs');
expect(result).toBe('/home/user/vault/my-note.md');
```

After:
```typescript
const testFilePath = new AbsoluteFilePath(TestPaths.logFile('file.log'));
mockDirectory = new Directory(TestPaths.join(TestPaths.root(), 'mock', 'logs'));
expect(result).toBe(TestPaths.join(TestPaths.home(), 'vault', 'my-note.md'));
```

**Special Consideration: Path Class Tests**
The `AbsoluteFilePath.test.ts`, `FilePath.test.ts`, and `RelativeFilePath.test.ts` files already have good platform handling with `skipIf`. Review these to ensure:
- Platform-agnostic tests remain agnostic
- Platform-specific tests are properly gated

**Verification:**
- [ ] `npm run test:core` passes
- [ ] All modified files compile without errors

**Dependencies:** Phase 1

**Estimated Complexity:** MEDIUM - More files, some have complex path usage patterns

---

### Phase 4: Fix Dev/Test Utility Tests

**Goal:** Update development/test utility tests to use TestPaths

**Components Affected:**
- `thorg-core-ts/src/testUtil/thorgDevCli/JavaDiagnostics.test.ts`
- `thorg-core-ts/src/testUtil/thorgDevCli/ThorgDevCliRunner.test.ts`

**Key Steps:**
1. Import `TestPaths` from testUtil (same package)
2. Replace Java-specific paths:
   - `/usr/bin/java` → `TestPaths.javaExecutable()`
   - `/path/to/thorgDevCli-1.0.0-uberJar.jar` → `TestPaths.jarPath('thorgDevCli-1.0.0-uberJar.jar')`
3. Replace generic paths with appropriate `TestPaths` calls

**Special Consideration:**
These tests mock filesystem operations, so the paths just need to be syntactically valid - they don't need to exist.

**Verification:**
- [ ] `npm run test:core` passes (these tests are in thorg-core-ts)
- [ ] Mock paths are valid for the platform

**Dependencies:** Phase 1

**Estimated Complexity:** LOW-MEDIUM - Focused changes, 2 files

---

### Phase 5: Fix Report/UI Tests

**Goal:** Update report and UI-related tests

**Components Affected:**
- `src/vscode/userIO/outputToUser/captureLogsReport/CaptureLogsReportFormatter.test.ts`
- Additional files in `thorg-core-shared-ts/` if needed

**Key Steps:**
1. Import `TestPaths` appropriately (may need to add to shared package exports)
2. Replace paths in report tests

**Special Consideration:**
`CaptureLogsReportFormatter.test.ts` tests markdown output that includes file paths. Ensure:
- The test assertions match what `TestPaths` produces
- No path string is hardcoded in both setup AND assertion

**Verification:**
- [ ] Report formatter tests pass
- [ ] Generated markdown contains valid paths

**Dependencies:** Phase 1

**Estimated Complexity:** LOW - Few files, straightforward changes

---

### Phase 6: Validation and Documentation

**Goal:** Comprehensive testing and documentation update

**Key Steps:**
1. Run full test suite: `npm run test`
2. Run VSCode tests: `npm run test:vscode`
3. Verify `./compile.sh` succeeds
4. Update any relevant documentation if needed

**Verification:**
- [ ] All tests pass
- [ ] No TypeScript compilation errors
- [ ] No new test failures introduced

**Dependencies:** Phases 1-5

**Estimated Complexity:** LOW - Verification only

---

## 4. Technical Considerations

### TestPaths Implementation Details

```typescript
// Location: thorg-core-ts/src/testUtil/path/TestPaths.ts

import * as path from 'path';
import { PlatformDetector } from '../../core/util/platform';

/**
 * Generates platform-appropriate paths for use in tests.
 *
 * This utility ensures tests work on both Unix and Windows by
 * providing syntactically valid paths for the current platform.
 * The paths don't need to exist - they're for mock comparisons.
 */
export class TestPaths {
  private static readonly IS_WINDOWS = PlatformDetector.isWindows();

  /**
   * Returns a mock workspace root path.
   * Unix: /workspace
   * Windows: C:\workspace
   */
  public static workspace(): string {
    return TestPaths.IS_WINDOWS ? 'C:\\workspace' : '/workspace';
  }

  /**
   * Returns a mock user home directory.
   * Unix: /home/user
   * Windows: C:\Users\TestUser
   */
  public static home(): string {
    return TestPaths.IS_WINDOWS ? 'C:\\Users\\TestUser' : '/home/user';
  }

  /**
   * Returns the filesystem root.
   * Unix: /
   * Windows: C:\
   */
  public static root(): string {
    return TestPaths.IS_WINDOWS ? 'C:\\' : '/';
  }

  /**
   * Returns a mock Java executable path.
   * Unix: /usr/bin/java
   * Windows: C:\Program Files\Java\bin\java.exe
   */
  public static javaExecutable(): string {
    return TestPaths.IS_WINDOWS
      ? 'C:\\Program Files\\Java\\bin\\java.exe'
      : '/usr/bin/java';
  }

  /**
   * Returns a mock vault path with the given name.
   */
  public static vaultPath(name: string): string {
    return TestPaths.IS_WINDOWS
      ? `C:\\vaults\\${name}`
      : `/path/to/${name}`;
  }

  /**
   * Returns a mock log file path.
   */
  public static logFile(name: string): string {
    return path.join(TestPaths.root(), 'test', name);
  }

  /**
   * Returns a mock .thorg directory path.
   */
  public static thorgDir(): string {
    return path.join(TestPaths.home(), '.thorg');
  }

  /**
   * Returns a mock JAR file path.
   */
  public static jarPath(jarName: string): string {
    return path.join(TestPaths.root(), 'path', 'to', jarName);
  }

  /**
   * Platform-aware path.join wrapper.
   * Use this for building multi-segment paths.
   */
  public static join(...segments: string[]): string {
    return path.join(...segments);
  }
}
```

### Error Handling Strategy
- If a test fails due to path mismatch, the error message will show the actual vs expected path
- This makes debugging straightforward - you'll see Windows vs Unix path format
- No silent failures or masked errors

### Performance Considerations
- `PlatformDetector.isWindows()` is cached, so it's O(1) after first call
- Path string generation is trivial - no performance concern

---

## 5. Testing Strategy

### Unit Tests for TestPaths
Create `TestPaths.test.ts` with:
1. **Platform-agnostic tests** - Verify methods return non-empty strings
2. **Platform-specific tests** (using skipIf) - Verify exact format per platform

Example:
```typescript
describe('TestPaths', () => {
  describe('Platform Agnostic', () => {
    it('workspace() returns non-empty string', () => {
      expect(TestPaths.workspace()).toBeTruthy();
      expect(TestPaths.workspace().length).toBeGreaterThan(0);
    });

    it('join() produces valid path', () => {
      const result = TestPaths.join(TestPaths.workspace(), 'subdir', 'file.txt');
      expect(result).toContain('subdir');
      expect(result).toContain('file.txt');
    });
  });

  describe.skipIf(!isUnixLike)('Unix Specific', () => {
    it('workspace() returns Unix path', () => {
      expect(TestPaths.workspace()).toBe('/workspace');
    });
  });

  describe.skipIf(!isWindows)('Windows Specific', () => {
    it('workspace() returns Windows path', () => {
      expect(TestPaths.workspace()).toBe('C:\\workspace');
    });
  });
});
```

### Integration Testing
- Run full test suite on both platforms (CI pipeline)
- Verify no tests are skipped that were previously running

---

## 6. Open Questions / Decisions Needed

### Q1: Should TestPaths be in thorg-core-ts or thorg-core-shared-ts?

**Recommendation:** Keep in `thorg-core-ts/src/testUtil/` because:
- Test utilities typically don't need to be shared across the entire codebase
- The `testUtil` directory already exists with similar utilities
- It can still be imported by vscode tests via the package

**Alternative:** If shared tests need it, could add to `thorg-core-shared-ts/src/testUtil/`

### Q2: Should paths be configurable via environment variables?

**Recommendation:** No - keep it simple. The paths are just for mocking and don't need external configuration. This follows KISS principle.

### Q3: How to handle path assertions that include the path in a message?

For tests like:
```typescript
expect(result.errorMessage).toContain('/usr/bin/java');
```

**Recommendation:** Use the same TestPaths call:
```typescript
expect(result.errorMessage).toContain(TestPaths.javaExecutable());
```

---

## 7. Files Summary by Phase

### Phase 1 (Foundation)
| File | Action |
|------|--------|
| `thorg-core-ts/src/testUtil/path/TestPaths.ts` | CREATE |
| `thorg-core-ts/src/testUtil/path/TestPaths.test.ts` | CREATE |
| `thorg-core-ts/src/testUtil/path/index.ts` | UPDATE (add export) |

### Phase 2 (Handler Tests)
| File | Hardcoded Paths |
|------|-----------------|
| `src/vscode/commands/vault/RegisterVaultHandler.test.ts` | ~10 instances |
| `src/vscode/commands/vault/DeregisterVaultHandler.test.ts` | ~5 instances |
| `src/vscode/commands/workspace/InitializeWorkspaceHandler.test.ts` | ~8 instances |
| `src/vscode/listener/NoteInteractionListener/*.test.ts` | ~5 instances |
| `src/vscode/search/createNote/CreateNewNoteHandler.test.ts` | ~5 instances |

### Phase 3 (Core Library Tests)
| File | Hardcoded Paths |
|------|-----------------|
| `thorg-core-ts/src/core/thorgClient/util/NoteUtil.test.ts` | ~3 instances |
| `thorg-core-ts/src/core/logging/combinedLogs/InMemoryLogsCollector.test.ts` | ~2 instances |
| `thorg-core-ts/src/core/logging/combinedLogs/LogFileFinder.test.ts` | ~2 instances |
| `thorg-core-ts/src/core/logging/combinedLogs/CombinedLogsCollectorFactory.test.ts` | ~1 instance |
| `thorg-core-ts/src/core/logging/combinedLogs/readin/LogLineParser.test.ts` | ~2 instances |
| `thorg-core-ts/src/core/logging/combinedLogs/readin/data/CollectInMemoryResult.test.ts` | ~2 instances |
| `thorg-core-ts/src/core/ui/QuickPickLabelFormatter.test.ts` | ~5 instances |
| `thorg-core-ts/src/core/event/FocusNoteChange/*.test.ts` | ~10 instances |

### Phase 4 (Dev Tool Tests)
| File | Hardcoded Paths |
|------|-----------------|
| `thorg-core-ts/src/testUtil/thorgDevCli/JavaDiagnostics.test.ts` | ~5 instances |
| `thorg-core-ts/src/testUtil/thorgDevCli/ThorgDevCliRunner.test.ts` | ~15 instances |

### Phase 5 (Report Tests)
| File | Hardcoded Paths |
|------|-----------------|
| `src/vscode/userIO/outputToUser/captureLogsReport/CaptureLogsReportFormatter.test.ts` | ~12 instances |
| `thorg-core-shared-ts/src/core/thorgClient/impl/VaultThorgServerClientImpl.test.ts` | ~5 instances |
| `thorg-core-shared-ts/src/core/util/string/TruncationUtil.test.ts` | ~3 instances |

---

## 8. Acceptance Criteria Summary

| Phase | Acceptance Criteria |
|-------|---------------------|
| 1 | TestPaths utility created, exports working, unit tests pass |
| 2 | Handler tests updated, `npm run test` passes |
| 3 | Core tests updated, `npm run test:core` passes |
| 4 | Dev tool tests updated, no compilation errors |
| 5 | Report tests updated, all test suites pass |
| 6 | Full validation: `npm run test`, `npm run test:vscode`, `./compile.sh` all succeed |

---

## 9. Estimated Effort

| Phase | Complexity | Est. Time |
|-------|------------|-----------|
| 1 | LOW | 1 hour |
| 2 | MEDIUM | 2-3 hours |
| 3 | MEDIUM | 2-3 hours |
| 4 | LOW-MEDIUM | 1-2 hours |
| 5 | LOW | 1 hour |
| 6 | LOW | 30 min |
| **Total** | | **7-10 hours** |

---

## 10. Risk Mitigation

| Risk | Mitigation |
|------|------------|
| Some tests have complex path logic | Review each test carefully; if complexity is high, document and flag |
| Path assertions embedded in strings | Use regex or string includes rather than exact match where appropriate |
| Breaking changes to test behavior | Run tests after each file change, commit incrementally |
| Missing edge cases | Create comprehensive TestPaths tests covering all methods |

---

*Plan created: 2026-01-23*
*Branch: windows-fix-vscode*
