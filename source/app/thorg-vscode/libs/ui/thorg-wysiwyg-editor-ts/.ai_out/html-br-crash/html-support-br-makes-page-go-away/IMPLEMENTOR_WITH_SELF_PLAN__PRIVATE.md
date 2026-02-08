# Implementation Plan: Fix Root-Level `<br/>` Crash

## Task Understanding
Fix the crash that occurs when `<br/>` is at the root level in markdown. The ProseMirror `doc` node cannot have inline nodes (like `hardbreak`) as direct children.

## Goal
Apply the same fix pattern used for `<img>` in commit `7af2387` - wrap root-level `break` nodes in a paragraph.

## Steps

1. [x] Read and understand the context files
2. [x] Read the current `remarkHtmlBr.ts` implementation
3. [x] Read the reference implementation in `remarkHtmlImg.ts`
4. [x] Read existing tests in `remarkHtmlBr.test.ts`
5. [x] Modify `remarkHtmlBr.ts` to wrap root-level breaks in paragraph
6. [x] Update unit tests for the root-level case
7. [x] Run existing tests to ensure no regressions (574 tests pass)
8. [x] Use Playwright to verify the fix visually

## Files Modified

- `src/plugins/html-elements/br/remarkHtmlBr.ts` - Added root-level wrapping
- `src/plugins/html-elements/br/remarkHtmlBr.test.ts` - Updated test helper and tests for root-level case

## Testing Results

- All 574 unit tests pass
- Playwright verification:
  - Single `<br/>` at root: No crash, renders correctly
  - Multiple `<br/><br/><br/>` at root: No crash
  - Inline `line1<br/>line2`: Works correctly

## Implementation Complete
