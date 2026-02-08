# Completed: ThorgDevCliRunner Troubleshooting Enhancements

## What was done

Enhanced `ThorgDevCliRunner` with better troubleshooting and diagnostic capabilities to help debug intermittent CI failures like "Could not find or load main class".

### Changes Summary

1. **Created `JavaDiagnostics` helper class** - A separate troubleshooting utility for gathering Java environment diagnostics:
   - `validateJavaExecutableAsync()` - Validates Java executable exists and is accessible (file exists, is a file, is executable)
   - `captureJavaVersionAsync()` - Runs `java --version` and captures output
   - `gatherDiagnosticsAsync()` - Comprehensive diagnostic summary combining validation and version info

2. **Added Java executable validation before CLI execution** - The runner now validates the Java executable exists and is accessible before attempting to run commands, providing clear error messages if validation fails.

3. **Improved JAR file error messages** - When JAR file verification fails, the error now clearly states which JAR path was expected and wraps the original `FileError` for context.

4. **Added diagnostic info capture on failure** - When a CLI command fails, the runner now captures Java version information and logs it as a warning for troubleshooting. If diagnostics capture fails, it logs the failure but does not mask the original error.

## Files modified

| File | Change |
|------|--------|
| `thorg-core-ts/src/testUtil/thorgDevCli/JavaDiagnostics.ts` | NEW - Troubleshooting helper class |
| `thorg-core-ts/src/testUtil/thorgDevCli/JavaDiagnostics.test.ts` | NEW - 11 unit tests for JavaDiagnostics |
| `thorg-core-ts/src/testUtil/thorgDevCli/ThorgDevCliRunner.ts` | MODIFIED - Added validation and diagnostics capture |
| `thorg-core-ts/src/testUtil/thorgDevCli/ThorgDevCliRunner.test.ts` | MODIFIED - Added 3 new tests, updated 1 existing test |
| `thorg-core-ts/src/testUtil/thorgDevCli/index.ts` | MODIFIED - Export JavaDiagnostics |
| `thorg-core-ts/src/testUtil/testSetup/IntegFactory.ts` | MODIFIED - Wire up JavaDiagnostics dependency |

## Tests

- **JavaDiagnostics.test.ts**: 11 tests covering all validation and version capture scenarios
- **ThorgDevCliRunner.test.ts**: 13 tests (3 new tests added for validation failure, diagnostics capture, and diagnostics capture failure resilience)

All tests pass:
```
Test Files  43 passed (43)
Tests       611 passed | 36 skipped (647)
```

Compilation successful with `./compile.sh`.

## Notes

- The `JavaDiagnostics` class follows the existing patterns:
  - Uses `Out` for structured logging with `Val` and `ValType`
  - Injected via constructor for testability
  - Async methods with proper error handling

- Diagnostic capture is designed to be non-blocking - if it fails, the original error is still thrown and a warning is logged about the diagnostics failure.

- The error message format follows the codebase convention: `message=[value]` style for operational messages.

## Review Feedback Addressed

### Fix: Log-and-Throw Pattern Violation (2026-01-13)

**Issue**: The `JavaDiagnostics.validateJavaExecutableAsync` method was using `warnNoWaiting` for validation failures, but the caller (`ThorgDevCliRunner`) throws a `ThorgDevCliError` based on the result. This violated the "don't log and throw" principle.

**Fix**: Changed `warnNoWaiting` to `debugNoWaiting` for the three validation failure cases:
- `java_executable_not_found`
- `java_path_is_not_file`
- `java_file_not_executable`

The error information is returned in the result object for the caller to handle appropriately. Debug-level logging is retained for traceability during troubleshooting.
