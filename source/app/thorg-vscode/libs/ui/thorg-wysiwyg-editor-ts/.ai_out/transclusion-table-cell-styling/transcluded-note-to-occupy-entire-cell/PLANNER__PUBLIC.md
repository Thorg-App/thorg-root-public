# Transclusion Table Cell Styling - Public Summary

## Decision: CSS-Only Approach

Chose **pure CSS solution** over React-based context detection.

**Rationale:**
- Simpler (80/20: CSS achieves full goal without JS complexity)
- No runtime overhead (no context lookups, no re-renders)
- Easier to maintain (changes isolated to CSS)
- DRY-compliant (no duplicate styling logic)

## Key Design Decisions

### 1. Use CSS Descendant Selectors
```css
.ProseMirror td .standardTransclusion { /* in table */ }
```
Browser support for descendant selectors is universal. No polyfills needed.

### 2. Use `:has()` for Cell Styling
```css
td:has(> p > .standardTransclusion) { padding: 0; }
```
Browser support since 2022-2023 (acceptable for 2026 tooling).

### 3. Keep Header Visible
The title badge with source pill remains in table context. Only the card "frame" (border, radius, shadow, margin) is removed.

### 4. Background Tint Preserved
The subtle background color that distinguishes transcluded content is kept. This provides visual differentiation without the heavy card appearance.

## Implementation Scope

**Files to modify:**
1. `src/internal/plugins/standard-transclusion/standardTransclusion.css` - Add table context overrides
2. `src/internal/styling/editorContent.css` - Add cell padding removal when containing transclusion

**No changes to:**
- React components
- TypeScript code
- Build configuration

## Testing Approach

Primary: Manual visual testing in dev bootstrap
Optional: Playwright screenshot comparison test

## Risk Assessment

**Low risk:**
- CSS-only change
- No runtime behavior changes
- Easy rollback (delete added CSS rules)
- Isolated to specific visual context (table cells)
