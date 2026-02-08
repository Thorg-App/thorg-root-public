# Implementation Plan: Floating Card + Fade Triangle Transclusion Design

## Revision Summary (Reviewer Feedback)

| # | Feedback | Decision | Rationale |
|---|----------|----------|-----------|
| 1 | Background color mismatch with mockup | **ACCEPTED** | The reviewer correctly identified that applying `color-mix(80%)` on an already semi-transparent `rgba()` value yields wrong results. Added new opaque CSS variable `--thorg-editor-transclusion-card-bg` to match mockup faithfully. |
| 2 | Keep `overflow: hidden` | **ACCEPTED** | The mockup itself uses `overflow: hidden`. No reason to remove it. Plan now explicitly retains it. |
| 3 | Ambiguous ancestorPath depth explanation | **ACCEPTED** | Replaced confusing "depth 0/1/2/3" narrative with a single definitive table mapping `ancestorPath.length` to visual nesting levels. |
| 4 | Drop pill font-size CSS variable | **ACCEPTED** | Single-use value; direct `0.65rem` in CSS is simpler (KISS). |
| 5 | Use scoped `--accent` CSS custom property | **ACCEPTED** | Excellent DRY improvement. Reduces 6+ level-specific override rules to 3 one-liners. All child elements reference `var(--accent)` instead of tier-specific variables. |
| 6 | className trailing space is harmless | **ACCEPTED** | Noted that trimming is optional. Kept `filter(Boolean).join(' ')` as the cleaner recommended approach. |
| 7 | Tab bar accent: keep current link-color | **ALREADY ALIGNED** | No change needed. |
| 8 | Add unit test for `getNestingLevelClass` | **ACCEPTED** | 4 boundary-value test cases are cheap insurance. Added to Phase 4. |

---

## Problem Understanding

Redesign the standard transclusion embed to match the "Floating Card + Fade Triangle" mockup in `ui-designs/transclusion-combined.html`. The new design replaces the current solid-border box with right-aligned header link, with a floating card that uses box-shadow for elevation, a decorative three-part header (gradient-line | source-pill | fading-line), and three distinct accent color tiers for nesting depth.

### Key Constraints
- Preserve ALL existing functionality: loading, resolved, notFound, error, loopDetected states
- Preserve tab bar for multi-note transclusions
- Preserve click-to-navigate behavior on source pill (replaces header link)
- Preserve `contentEditable={false}` behavior
- Use existing CSS variable pattern (add new variables, keep existing ones)
- `ancestorPath.length` already provides nesting depth -- use it

### Assumptions
- Three accent tiers are sufficient (level-3+ all use the same tertiary accent)
- The tab bar integrates into the card body (below the header, above content) -- same position as current
- `color-mix()` CSS function is acceptable (supported in all modern browsers, which is our target)

---

## High-Level Architecture

### What Changes

| Area | Current | New |
|------|---------|-----|
| Container | Solid border, background, `overflow: hidden` | Box-shadow ring + elevation, semi-transparent bg, `border-radius: 8px`, keep `overflow: hidden` |
| Header | Right-aligned link with `::after` arrow | Centered 3-part decorative: line-left + source-pill + header-line |
| Nesting | Dashed border on nested | 3 accent color tiers via CSS class (`level-1`, `level-2`, `level-3`) using scoped `--accent` variable |
| States | Border color changes for error/notFound | Box-shadow ring color changes for error/notFound |

### What Stays the Same
- Component structure (`StandardTransclusionView` function component)
- State machine: loading -> resolved | notFound | error
- Tab bar logic and per-tab loop detection
- `useWikiLinkContext()` for `ancestorPath`, `resolver`, `onWikiLinkClick`
- `TabContent` sub-component
- `TransclusionErrorBoundary` wrapping

---

## Files to Modify

1. **`src/internal/styling/editor-variables.css`** -- Add new CSS variables for accent colors and card background
2. **`src/internal/plugins/standard-transclusion/standardTransclusion.css`** -- Rewrite styling
3. **`src/internal/plugins/standard-transclusion/StandardTransclusionView.tsx`** -- Restructure header JSX, add nesting level class, extract helper function

No new files needed (except a test file for the helper function -- see Phase 4).

---

## Phase 1: CSS Variables

**Goal:** Add new theme variables for the three accent tiers and card background.

**File:** `src/internal/styling/editor-variables.css`

**Add these variables** in a new section after the existing "Transclusion Colors" section:

```css
/* Transclusion Accent Tiers (nesting depth) */
--thorg-editor-transclusion-accent:           #5eb3d1;   /* Level 1: cyan */
--thorg-editor-transclusion-accent-secondary: #9b7ed9;   /* Level 2: purple */
--thorg-editor-transclusion-accent-tertiary:  #e0976b;   /* Level 3+: orange */

/* Transclusion Card Background (opaque base for color-mix) */
--thorg-editor-transclusion-card-bg: #2a2f3a;
```

**Why a new card-bg variable:** The existing `--thorg-editor-transclusion-background` is `rgba(46,52,64,0.5)` (already semi-transparent). The mockup applies `color-mix(in srgb, <opaque-color> 40%, transparent)`. Using an opaque base color is required for `color-mix` to produce the correct visual result. The new variable is set to `#2a2f3a` (Nord-derived bg-tertiary), matching the mockup.

**Note:** The pill font-size is NOT extracted as a variable -- `0.65rem` is used directly in the CSS rule (single-use, KISS).

**Verification:** Variables compile without error in `npm run build`.

---

## Phase 2: CSS Rewrite

**Goal:** Replace current styling with floating card + fade triangle design.

**File:** `src/internal/plugins/standard-transclusion/standardTransclusion.css`

### 2.1 Scoped Accent Variable

Add this as the first rule after the container, to enable DRY level overrides. All accent-dependent child elements will reference `var(--accent)` instead of tier-specific variables.

```css
.standardTransclusion {
  --accent: var(--thorg-editor-transclusion-accent);
}

.standardTransclusion.level-2 {
  --accent: var(--thorg-editor-transclusion-accent-secondary);
}

.standardTransclusion.level-3 {
  --accent: var(--thorg-editor-transclusion-accent-tertiary);
}
```

This means NO per-level overrides are needed for child elements (line-left, pill, header-line). They all use `var(--accent)` and it resolves to the correct tier automatically. This is DRY -- adding new accent-dependent elements requires zero additional level rules.

### 2.2 Container (`.standardTransclusion`)

Replace the current container rules:

**Remove:**
- `border` property
- `background-color` property
- Old `border-radius` value

**Add:**
- `border-radius: 8px`
- `padding: 12px 14px`
- `background: color-mix(in srgb, var(--thorg-editor-transclusion-card-bg) 40%, transparent)`
- `box-shadow` with two layers:
  1. Accent ring: `0 0 0 1px color-mix(in srgb, var(--accent) 15%, transparent)`
  2. Elevation: `0 4px 16px -4px rgba(0, 0, 0, 0.4)`

**Keep:** `display: block`, `margin`, `overflow: hidden`.

**Why keep `overflow: hidden`:** It clips content to `border-radius`, which is the standard approach for rounded-corner containers. The mockup HTML also uses `overflow: hidden`. There is no reason to remove it.

### 2.3 Header (`.standardTransclusionHeader`)

Replace entirely. New header is a flex row with three child elements:

```css
.standardTransclusionHeader {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 10px;
  /* Remove: padding, background-color, border-bottom, justify-content: flex-end */
}
```

**New child elements** (new CSS classes), all using `var(--accent)`:

```css
.standardTransclusionLineLeft {
  height: 1px;
  width: 20px;
  flex-shrink: 0;
  background: linear-gradient(90deg, transparent, var(--accent));
}

.standardTransclusionSourcePill {
  font-size: 0.65rem;
  color: var(--thorg-editor-text-secondary);
  padding: 2px 8px;
  border: 1px solid color-mix(in srgb, var(--accent) 40%, transparent);
  border-radius: 3px;
  font-family: monospace;
  background: var(--thorg-editor-background);
  cursor: pointer;
  text-decoration: none;
  transition: color var(--thorg-editor-transition-duration);
}

.standardTransclusionSourcePill:hover {
  color: var(--thorg-editor-link-hover-color);
}

.standardTransclusionHeaderLine {
  height: 1px;
  flex: 1;
  background: linear-gradient(90deg, var(--thorg-editor-transclusion-border), transparent);
  opacity: 0.4;
}
```

**Note:** No level-specific overrides needed for any of these. The `var(--accent)` resolves correctly via the scoped variable set in Phase 2.1.

### 2.4 Remove Old Header Classes

Remove `.standardTransclusionHeaderLink`, its `:hover`, and `::after` rules entirely.

### 2.5 Content Area

Simplify `.standardTransclusionContent`:
- Remove `padding` (container now has `padding: 12px 14px`)
- Keep nested `.milkdown` and `.editor` padding-zero rules

### 2.6 State Styles

Update error/notFound states to change box-shadow instead of border:

```css
.standardTransclusion.notFound,
.standardTransclusion.error {
  box-shadow:
    0 0 0 1px color-mix(in srgb, var(--thorg-editor-error-color) 30%, transparent),
    0 4px 16px -4px rgba(0, 0, 0, 0.4);
}
```

Keep all inner state classes (`.standardTransclusionLoading`, `.standardTransclusionNotFound`, `.standardTransclusionError`, `.standardTransclusionLoopMessage`) as-is.

### 2.7 Tab Bar

Update tab bar to remove border-bottom and background (card no longer has inner borders):

```css
.standardTransclusionTabBar {
  display: flex;
  /* Remove: border-bottom, background-color */
  margin-bottom: 8px;
  gap: 4px;
}
```

Tab buttons stay mostly the same. Active tab underline keeps using `--thorg-editor-link-color` (not the nesting accent -- KISS, and the mockup does not show a tab bar).

### 2.8 Nested Transclusion Override

Replace the old `.standardTransclusionContent .standardTransclusion { border-style: dashed; }` with:

```css
.standardTransclusionContent .standardTransclusion {
  margin: var(--thorg-editor-spacing-sm) 0;
  /* No border-style override needed -- nesting is shown via accent color tiers */
}
```

**Verification:** Visual inspection via `npm run dev`, Playwright screenshots.

---

## Phase 3: JSX Restructuring

**Goal:** Update `StandardTransclusionView.tsx` to emit the new header structure and nesting level class.

**File:** `src/internal/plugins/standard-transclusion/StandardTransclusionView.tsx`

### 3.1 Compute Nesting Level

Add a helper to compute the nesting level class from `ancestorPath.length`. This function should be extracted (e.g., as a named export in a separate small file, or at the top of the file) so it can be unit-tested.

```typescript
/** Returns the CSS nesting level class based on ancestor depth. */
function getNestingLevelClass(ancestorPath: readonly string[]): string {
  const depth = ancestorPath.length;
  if (depth <= 1) return '';
  if (depth === 2) return 'level-2';
  return 'level-3';
}
```

**Definitive depth mapping** (verified from `WikiLinkContext.tsx` and `NestedMilkdownEditor.tsx`):

| `ancestorPath.length` in `StandardTransclusionView` | Visual nesting | CSS class | Accent color |
|------------------------------------------------------|----------------|-----------|-------------|
| 0 or 1 | Top-level embed | (none/default) | Cyan |
| 2 | Nested embed (embed-in-embed) | `level-2` | Purple |
| 3+ | Deeply nested (3+ levels) | `level-3` | Orange |

**How this works:** The root editor's `WikiLinkProvider` sets `ancestorPath = [currentNoteId]` (length 1). When `StandardTransclusionView` renders and creates a `NestedMilkdownEditor`, it extends the path to `[...ancestorPath, resolvedNoteId]`. So a top-level embed's view sees `length === 1`, a nested embed sees `length === 2`, etc.

### 3.2 Update Container Class

Change the className construction to include the nesting level:

```tsx
const nestingLevelClass = getNestingLevelClass(ancestorPath);
// ...
<div className={['standardTransclusion', state, nestingLevelClass].filter(Boolean).join(' ')} ...>
```

Note: `state` is always non-empty (starts as `'loading'`), so trailing-space from template literal would also work: `` className={`standardTransclusion ${state} ${nestingLevelClass}`} ``. Either approach is fine -- the `filter(Boolean).join(' ')` is cleaner when `nestingLevelClass` may be empty string.

### 3.3 Restructure Header

**Replace the current header:**
```tsx
<div className="standardTransclusionHeader">
  <a href="#" className="standardTransclusionHeaderLink" onClick={handleHeaderClick}>
    {displayTitle}
  </a>
</div>
```

**With the new three-part header:**
```tsx
<div className="standardTransclusionHeader">
  <div className="standardTransclusionLineLeft" />
  <a
    href="#"
    className="standardTransclusionSourcePill"
    onClick={handleHeaderClick}
  >
    {displayTitle}
  </a>
  <div className="standardTransclusionHeaderLine" />
</div>
```

Key points:
- The `<a>` tag becomes the source pill (keeps `href="#"` and `onClick` for navigation)
- The line-left and header-line are purely decorative `<div>` elements
- `displayTitle` logic stays unchanged (alias > tab title > target)

### 3.4 No Changes to TabContent, Tab Bar, or State Rendering

The tab bar JSX, content area, and state rendering remain exactly as they are. Only CSS changes affect their visual appearance.

**Verification:** `npm run build` succeeds. Visual comparison via dev bootstrap (`npm run dev`). Playwright screenshots for before/after.

---

## Phase 4: Testing & Visual Validation

### 4.1 Unit Test for `getNestingLevelClass`

Add a small test file alongside the helper (or alongside `StandardTransclusionView.tsx`):

```typescript
describe('getNestingLevelClass', () => {
  describe('GIVEN ancestorPath of various lengths', () => {
    it('WHEN length is 0 THEN returns empty (default/cyan)', () => {
      expect(getNestingLevelClass([])).toBe('');
    });

    it('WHEN length is 1 THEN returns empty (top-level embed, cyan)', () => {
      expect(getNestingLevelClass(['root'])).toBe('');
    });

    it('WHEN length is 2 THEN returns level-2 (purple)', () => {
      expect(getNestingLevelClass(['root', 'embed'])).toBe('level-2');
    });

    it('WHEN length is 3 or more THEN returns level-3 (orange)', () => {
      expect(getNestingLevelClass(['a', 'b', 'c'])).toBe('level-3');
      expect(getNestingLevelClass(['a', 'b', 'c', 'd'])).toBe('level-3');
    });
  });
});
```

### 4.2 Existing Tests

- **Existing tests must still pass:** Run `npm run test:run`
- **If tests reference CSS class names** (like `standardTransclusionHeaderLink`), update them to reference `standardTransclusionSourcePill`

### 4.3 Visual Validation with Playwright

The CLAUDE.md mandates Playwright for UI changes. Use Playwright to:

1. Load the dev bootstrap (`npm run dev`)
2. Take screenshots of:
   - A single-level transclusion (resolved state)
   - A nested transclusion (2 levels deep -- should show purple accent)
   - A triple-nested transclusion (3 levels -- should show orange accent)
   - Loading state
   - Not-found state
   - Error state
   - Multi-note with tab bar
3. Compare visually with the HTML mockup
4. Specifically verify rounded corners are properly clipped (overflow: hidden working correctly)

### 4.4 Acceptance Criteria

| Criterion | How to Verify |
|-----------|---------------|
| Floating card with subtle shadow | Visual: card appears elevated, no solid border visible |
| Accent ring visible on hover/focus area | Visual: faint colored outline around card |
| Three-part header: line + pill + fading line | Visual: gradient line on left, monospace pill in center-left, fading line extends right |
| Source pill is clickable and navigates | Click pill -> `onWikiLinkClick` fires |
| Level 1 = cyan accent | Top-level embeds have cyan ring and header elements |
| Level 2 = purple accent | First nested embed has purple ring and header elements |
| Level 3 = orange accent | Deeper nesting has orange ring and header elements |
| Tab bar works for multi-note | Tabs visible, clickable, active tab highlighted |
| Loading state shows italic text | Same as before but inside floating card |
| NotFound/Error states show red accent | Box-shadow ring turns red instead of cyan |
| Content clipped to rounded corners | No content bleeds outside border-radius |
| All existing tests pass | `npm run test:run` green |
| `getNestingLevelClass` unit tests pass | 4 test cases green |
| Build succeeds | `npm run build` green |

---

## Technical Considerations

### `color-mix()` Browser Support
`color-mix()` is supported in Chrome 111+, Firefox 113+, Safari 16.2+. Since this renders inside VSCode's webview (Chromium-based, always recent), this is safe. No polyfill needed.

### Performance
No performance concerns. CSS changes only; no additional DOM nodes beyond the two decorative divs in the header (replacing the `::after` pseudo-element).

### Nesting Depth Edge Case
The design caps at 3 tiers. For depth >= 3, all use the tertiary (orange) accent. This is intentional -- deeply nested transclusions are rare, and adding more color tiers adds complexity with minimal value (80/20).

### Scoped `--accent` Variable Approach
Using a scoped CSS custom property (`--accent`) set at the container level means:
- Only 3 level rules total (one per tier) instead of N rules per tier per child element
- Adding new accent-dependent elements in the future requires zero additional level overrides
- This is the same pattern used in the mockup HTML (which uses `--accent`, `--accent-secondary`, `--accent-tertiary` at `:root` level)

---

## Open Questions

1. **Tab bar accent color:** Should the tab bar active-tab underline also follow the nesting accent tier? The mockup does not show a tab bar. Recommendation: keep the current link-color for tab underlines (simpler, consistent). Flag to user if they want accent-colored tabs.

---

## Summary of Changes

| File | Type of Change |
|------|---------------|
| `editor-variables.css` | Add 4 new CSS variables (3 accent tiers + card background) |
| `standardTransclusion.css` | Rewrite container, header, nesting, and state styles. Add scoped `--accent` variable (~70% of file changes) |
| `StandardTransclusionView.tsx` | Add `getNestingLevelClass` helper, nesting level class on container, restructure header JSX (~15 lines changed) |
| New test file (collocated) | 4 unit tests for `getNestingLevelClass` boundary values |
