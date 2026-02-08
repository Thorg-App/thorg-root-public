# CTRL+Enter Newline in Mermaid Editor - Implementation Plan

## Task Understanding

**Goal**: Change CTRL+ENTER behavior in mermaid code edit mode from "exit" to "insert newline"

**Current behavior:**
- ENTER: exits the edit area (calls `saveCode()`)
- SHIFT+ENTER: adds a new line (default textarea behavior)
- CTRL+ENTER: exits (because `!e.shiftKey` is true)

**Desired behavior:**
- ENTER: exits the edit area (unchanged)
- SHIFT+ENTER: adds a new line (unchanged)
- CTRL+ENTER: adds a new line (NEW)

## Root Cause

In `MermaidDiagramView.tsx`, the `handleKeyDown` function (lines 197-207):

```typescript
if (e.key === 'Enter' && !e.shiftKey) {
  e.preventDefault();
  saveCode();
}
```

This condition `!e.shiftKey` returns true for both:
- Plain Enter (should save - correct)
- Ctrl+Enter (should NOT save - bug)

## Solution

Add explicit checks for Ctrl and Meta (Mac) modifiers:

```typescript
if (e.key === 'Enter' && !e.shiftKey && !e.ctrlKey && !e.metaKey) {
  e.preventDefault();
  saveCode();
}
```

## Files Modified

1. `src/plugins/mermaid/MermaidDiagramView.tsx` - Fixed keyboard handler
2. `src/plugins/mermaid/MermaidDiagramView.test.tsx` - Added tests for CTRL+ENTER and META+ENTER
3. `src/plugins/mermaid/CLAUDE.md` - Updated documentation table

## Progress

- [x] Read and understand current implementation
- [x] Create plan
- [x] Implement fix in MermaidDiagramView.tsx
- [x] Update tests in MermaidDiagramView.test.tsx
- [x] Update CLAUDE.md documentation
- [x] Run tests to verify (378 tests pass)
- [x] Visually verify with Playwright
  - [x] CTRL+ENTER adds newline (stays in edit mode)
  - [x] ENTER exits edit mode
  - [x] SHIFT+ENTER adds newline (stays in edit mode)

## COMPLETED
