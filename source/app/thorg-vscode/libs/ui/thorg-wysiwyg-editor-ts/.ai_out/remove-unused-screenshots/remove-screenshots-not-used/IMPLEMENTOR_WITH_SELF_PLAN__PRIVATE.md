# Implementation Plan: Remove Unused Debug Screenshots

## Goal
Remove debug screenshots that are not being used from E2E tests per Option A from the analysis.

## Current State Analysis

### 1. `mermaid-paste.spec.ts` (9 `takeDebugScreenshot()` calls)
- Lines: 27, 33, 42, 54, 66, 76, 86, 110, 120
- All are intermediate debugging screenshots (paste-01 through paste-09)
- **Decision: REMOVE ALL** - purely debug checkpoints, no visual verification comments

### 2. `table-styling.spec.ts` (4 `page.screenshot()` calls)
- Line 32: `01-table-rendered.png` - after border structure test - **REMOVE** (test verifies programmatically)
- Line 129: `02-table-hover-rule-verified.png` - comment says "visual verification" - **KEEP** (explicit visual verification)
- Lines 161, 172: In test "visual appearance matches design" - both have explicit comment "visual verification should be done manually" - **KEEP** (explicit purpose)

### 3. `transclusion-table-cell.spec.ts` (2 `page.screenshot()` calls)
- Lines 183-191, 197-205: Both in the final "visual appearance" test
- Comment on line 208 says "visual verification should be done manually" - **KEEP** (explicit purpose)

### 4. `editor-helpers.ts` - `takeDebugScreenshot` helper (lines 248-263)
- After removing all uses in mermaid-paste.spec.ts, check if it's still used elsewhere
- If not used anywhere, **REMOVE** the helper

## Steps

1. [x] Read and analyze all files
2. [x] Edit `mermaid-paste.spec.ts` - remove all 9 `takeDebugScreenshot` calls and import
3. [x] Edit `table-styling.spec.ts` - remove only line 32 screenshot (01-table-rendered.png)
4. [x] Search for other uses of `takeDebugScreenshot` in the codebase
5. [x] If no other uses, remove `takeDebugScreenshot` from `editor-helpers.ts`
6. [x] Update documentation (auto_load and CLAUDE.md)
7. [x] Run E2E tests to verify - ALL 46 TESTS PASSED
8. [x] Write public summary

## Files Modified
- `e2e/mermaid-paste.spec.ts` - Removed 9 screenshots and import
- `e2e/table-styling.spec.ts` - Removed 1 screenshot
- `e2e/helpers/editor-helpers.ts` - Removed takeDebugScreenshot helper
- `ai_input/memory/auto_load/3_testing_strategy.md` - Updated documentation
- `CLAUDE.md` - Updated documentation

## Testing
`npm run test:e2e` - All 46 tests passed (6.2s)

## Status: COMPLETE
