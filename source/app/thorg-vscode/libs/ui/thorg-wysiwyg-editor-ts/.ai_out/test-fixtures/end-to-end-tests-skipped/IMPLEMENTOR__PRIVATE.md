# Implementation Notes (Private)

## Timing Issues Discovered

The original plan did not account for ProseMirror's asynchronous event processing. Key insights:

1. **Click-to-focus delay**: After clicking a table cell or paragraph, ProseMirror needs ~100ms to properly establish cursor position in the DOM selection model

2. **Keyboard navigation delay**: After Tab/Arrow key presses, ProseMirror's state update cycle needs ~50ms to complete

3. **`endOfTextblock()` sensitivity**: The mermaid navigation plugin's boundary detection (`view.endOfTextblock('up'/'down')`) is sensitive to the exact cursor position. Using `Control+End` + `Home` doesn't always position cursor at the "visual boundary" from ProseMirror's perspective.

## Alternative Cursor Positioning Approach

For M-E4 (ArrowUp into mermaid from below), direct paragraph click near the start position worked better than keyboard navigation because:
- Click positions cursor more reliably at a known location
- `Home` key then ensures we're at line start
- This combination satisfies `endOfTextblock('up')` check

## Why No Unit Tests for Fixtures

The plan mentioned `test-fixtures.test.ts` to verify fixture IDs are unique. This was skipped because:
1. TypeScript Map already prevents duplicate keys
2. The fixture count is small (2)
3. E2E tests themselves verify fixtures work

## Potential Future Issues

1. **Timeout fragility**: The 50-100ms waits could be flaky on slower CI systems. Consider:
   - Using `waitFor` with a condition instead of fixed timeout
   - Polling for selection state changes

2. **Fixture count growth**: If many fixtures are added, consider:
   - Organizing by test file/feature
   - Adding fixture validation at build time
