# PLAN_REVIEWER Private Context

## Review Session: 2026-01-23

### Files Analyzed
- `/usr/local/workplace/mirror/thorg-root-mirror-1/source/app/thorg-vscode/src/vscode/commands/vault/RegisterVaultHandler.test.ts`
- `/usr/local/workplace/mirror/thorg-root-mirror-1/source/app/thorg-vscode/thorg-core-ts/src/testUtil/thorgDevCli/JavaDiagnostics.test.ts`
- `/usr/local/workplace/mirror/thorg-root-mirror-1/source/app/thorg-vscode/thorg-core-ts/src/core/file/path/AbsoluteFilePath.test.ts`
- `/usr/local/workplace/mirror/thorg-root-mirror-1/source/app/thorg-vscode/thorg-core-ts/src/core/ui/QuickPickLabelFormatter.test.ts`
- `/usr/local/workplace/mirror/thorg-root-mirror-1/source/app/thorg-vscode/thorg-core-ts/src/core/logging/combinedLogs/InMemoryLogsCollector.test.ts`
- `/usr/local/workplace/mirror/thorg-root-mirror-1/source/app/thorg-vscode/src/vscode/userIO/outputToUser/captureLogsReport/CaptureLogsReportFormatter.test.ts`

### Key Findings

1. **AbsoluteFilePath.test.ts** - Already properly platform-split with `skipIf` - this is the REFERENCE implementation for how platform-specific tests should work.

2. **CaptureLogsReportFormatter.test.ts** - Critical issue identified:
   - Line 16: `new AbsoluteFilePath('/home/user/.thorg/logs/test.log')`
   - Line 40: `new AbsoluteFilePath('/test/path/captured.log')`
   - Line 54: Assertion `expect(result).toContain('**Location**: \`/test/path/captured.log\`');`

   The problem: Even if you use TestPaths to create the AbsoluteFilePath, the assertion ALSO needs to use TestPaths because the markdown output will contain the platform-specific path.

3. **InMemoryLogsCollector.test.ts** - Uses good patterns:
   - `createTempDir()` using `os.tmpdir()` - platform appropriate
   - But line 277: `new AbsoluteFilePath('/nonexistent/file.log')` - hardcoded

4. **QuickPickLabelFormatter.test.ts** - Has paths like `/home/path`, `/Users/dev/projects` that need TestPaths

### Existing Infrastructure
- `PlatformDetector` at `thorg-core-ts/src/core/util/platform/PlatformDetector.ts` - stable, cached
- `TestPathFinder` at `thorg-core-ts/src/testUtil/path/TestPathFinder.ts` - different purpose (finds real paths)
- `testUtil/path/index.ts` exports TestPathFinder

### Import Strategy Notes
Current exports from testUtil:
```typescript
export * from './TestPathFinder';
export { PathFinder } from '../../core/file/path/PathFinder';
```

Need to add TestPaths export.

### For Future Reviews
- If plan is revised, check that C1/C2 blockers are addressed
- Verify import strategy is clarified
- Check that ThorgDevCliRunner.test.ts patterns are reviewed
