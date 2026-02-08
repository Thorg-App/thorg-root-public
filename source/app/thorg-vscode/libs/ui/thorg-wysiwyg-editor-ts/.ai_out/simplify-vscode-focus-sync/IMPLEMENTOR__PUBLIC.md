# Simplify VSCode Focus Sync - Implementation Summary

## Summary

Simplified the dev bootstrap sync logic from a three-state model (`'vscode' | 'wysiwyg' | null`) to a boolean model (`isVscodeActive: boolean`).

## Files Changed

### 1. `/src/components/dev/DevBootstrapApp.tsx`

- Removed `ActivePanel` type
- State: `useState<boolean>(false)` instead of `useState<ActivePanel>(null)`
- Guards simplified:
  - VSCode sync: `if (!isVscodeActive) return;`
  - WYSIWYG sync: `if (isVscodeActive) return;`

### 2. `/src/components/dev/DevBootstrapApp.test.tsx`

- Updated test for initial state behavior (VSCode blocked, WYSIWYG active)
- Added test verifying WYSIWYG panel has active class initially

### 3. `/CLAUDE.md`

- Updated sync guards documentation with simpler truth table

## Behavior Change

**Before:** Initial state (`null`) allowed VSCode changes through

**After:** Initial state (`isVscodeActive = false`) blocks VSCode changes, WYSIWYG is considered active by default

## New Truth Table

| VSCode Focused | VSCode Edit | WYSIWYG Edit |
|----------------|-------------|--------------|
| true           | SYNC        | BLOCK        |
| false          | BLOCK       | SYNC         |

## Testing

All 20 tests pass.
