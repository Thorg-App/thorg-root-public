# Implementation Plan: ThorgDevCliRunner Troubleshooting Enhancements

## Task Understanding
Enhance `ThorgDevCliRunner` with better troubleshooting/diagnostic capabilities for CI failures.

## What "done" looks like
1. Java executable validated before CLI execution (exists + executable)
2. Clear error messages when JAR file verification fails
3. Diagnostic info captured on failure (java --version output)
4. Separate troubleshooting helper class for diagnostics
5. Tests for all new functionality

## Codebase Recon
- Main file: `ThorgDevCliRunner.ts` - runs Java CLI with JAR
- Error class: `ThorgDevCliError.ts` - structured error with stdout/stderr/exitCode
- Options: `ThorgDevCliRunOptions.ts` - includes `javaExecutablePath: AbsoluteFilePath`
- Uses: `Out` for logging with `Val` and `ValType`
- Pattern: Structured logging, no console.log
- Uses: `AbsoluteFilePath` for file operations with `verifyIsFileAsync()`

## Plan

**Goal**: Add diagnostic capabilities to help debug CI failures like "Could not find or load main class"

**Steps**:
1. Create `JavaDiagnostics.ts` - helper class for gathering Java environment info
   - Method: `captureJavaVersionAsync(javaPath: AbsoluteFilePath)` - runs `java --version`
   - Method: `validateJavaExecutableAsync(javaPath: AbsoluteFilePath)` - checks exists + executable
2. Update `ThorgDevCliRunner`:
   - Add dependency on `JavaDiagnostics`
   - Before running: validate Java executable exists and is executable
   - On failure: capture and include Java version info in error
3. Improve JAR file error handling:
   - Wrap `verifyIsFileAsync()` call to provide clearer error message about which JAR was expected
4. Write tests for `JavaDiagnostics`
5. Update tests for `ThorgDevCliRunner`

**Testing**:
- Unit tests for `JavaDiagnostics` class
- Update existing tests for `ThorgDevCliRunner` with mocked `JavaDiagnostics`

**Files touched**:
- NEW: `thorg-core-ts/src/testUtil/thorgDevCli/JavaDiagnostics.ts`
- NEW: `thorg-core-ts/src/testUtil/thorgDevCli/JavaDiagnostics.test.ts`
- EDIT: `thorg-core-ts/src/testUtil/thorgDevCli/ThorgDevCliRunner.ts`
- EDIT: `thorg-core-ts/src/testUtil/thorgDevCli/ThorgDevCliRunner.test.ts`
- EDIT: `thorg-core-ts/src/testUtil/thorgDevCli/index.ts`
- EDIT: `thorg-core-ts/src/testUtil/testSetup/IntegFactory.ts`

## Current Status
- [x] Step 1: Create JavaDiagnostics.ts
- [x] Step 2: Update ThorgDevCliRunner
- [x] Step 3: Improve JAR error handling
- [x] Step 4: Write tests
- [x] Step 5: Run tests and verify

## COMPLETE
All steps completed. Compilation and tests pass.

---

## Review Iteration (2026-01-13)

### Feedback Addressed
- [x] Fix log-and-throw pattern violation in `validateJavaExecutableAsync`

### Fix Applied
Changed `warnNoWaiting` to `debugNoWaiting` for validation failure cases (lines 53, 64, 76) in `JavaDiagnostics.ts`.

### Verification
- JavaDiagnostics.test.ts: 11 tests pass
- ThorgDevCliRunner.test.ts: 13 tests pass
