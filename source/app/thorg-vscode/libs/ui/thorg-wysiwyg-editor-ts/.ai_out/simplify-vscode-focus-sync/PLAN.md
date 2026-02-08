# Simplify VSCode Focus Sync - Implementation Plan

## Summary

Simplify the dev bootstrap sync logic from tracking two panel states to a single boolean tracking VSCode focus.

## Current State

```typescript
activePanel: 'vscode' | 'wysiwyg' | null

// VSCode sync blocked when WYSIWYG focused
handleVSCChange: if (activePanel === 'wysiwyg') return;

// WYSIWYG sync only when WYSIWYG focused
handleWysiwygEdit: if (activePanel !== 'wysiwyg') return;
```

## New Approach

```typescript
isVscodeActive: boolean

// VSCode sync only when VSCode is focused
handleVSCChange: if (!isVscodeActive) return;

// WYSIWYG sync only when VSCode is NOT focused
handleWysiwygEdit: if (isVscodeActive) return;
```

## Sync Truth Table

| VSCode Focused | VSCode Edit | WYSIWYG Edit |
|----------------|-------------|--------------|
| true           | SYNC        | IGNORE       |
| false          | IGNORE      | SYNC         |

## Changes Required

### 1. DevBootstrapApp.tsx

1. Remove `ActivePanel` type (or keep but unused if exported)
2. Replace `useState<ActivePanel>(null)` with `useState<boolean>(false)`
3. Update `handleVSCChange`:
   - Change guard from `if (activePanel === 'wysiwyg') return;` to `if (!isVscodeActive) return;`
4. Update `handleWysiwygEdit`:
   - Change guard from `if (activePanel !== 'wysiwyg') return;` to `if (isVscodeActive) return;`
5. Update focus handlers:
   - VSCode panel: `onFocus={() => setIsVscodeActive(true)}`
   - WYSIWYG panel: `onFocus={() => setIsVscodeActive(false)}`
6. Update CSS class logic for active indicator:
   - Left panel active when `isVscodeActive`
   - Right panel active when `!isVscodeActive`

### 2. DevBootstrapApp.test.tsx

Update tests to reflect new behavior:
- Remove/update tests about null state (VSCode no longer syncs when neither focused)
- Update test descriptions to match new mental model
- Keep core sync guard tests

### 3. CLAUDE.md

Update the "Focus-Based Sync Guards" section to reflect simpler model.

## Key Behavior Changes

1. **Initial state (before any focus)**: `isVscodeActive = false`
   - VSCode changes BLOCKED (previously ALLOWED when null)
   - WYSIWYG changes ALLOWED

2. **VSCode focused**: Same as before
3. **WYSIWYG focused**: Same as before

## Testing Strategy

- Unit tests via vitest
- Manual visual testing via `npm run dev`
