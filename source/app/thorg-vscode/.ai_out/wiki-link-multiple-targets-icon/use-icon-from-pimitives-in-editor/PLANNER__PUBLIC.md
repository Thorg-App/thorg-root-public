# Implementation Plan: Use WikiLinkHasMultipleTargetNotesIcon in Editor

## 1. Problem Understanding

### Goal
Replace the current `<sup>` element displaying the multi-note count in `WikiLinkView.tsx` with the `WikiLinkHasMultipleTargetNotesIcon` component from `thorg-react-primitives`.

### Current Behavior
When a wiki-link `[[shared-concept]]` resolves to multiple target notes, the view shows:
- The display text (e.g., "Shared Concept")
- A superscript number badge (e.g., `<sup>2</sup>`)

### Desired Behavior
Replace the superscript with the `WikiLinkHasMultipleTargetNotesIcon` which:
- Shows stacked papers with a count badge
- Provides better visual semantics (papers icon suggests "multiple documents")
- Has proper accessibility via aria-label

### Constraints
- Icon must scale appropriately for inline text (default 24px is too large)
- Icon color should inherit from wiki-link text color
- Must not break existing E2E tests
- Must maintain accessibility (aria-label already provided by icon)

### Assumptions
- The icon at a smaller size (e.g., 14-16px) will look acceptable inline
- The CSS `vertical-align: middle` styling on the icon is sufficient for alignment

---

## 2. High-Level Architecture

No architectural changes required. This is a component swap within `WikiLinkView.tsx`.

### Data Flow (unchanged)
```
WikiLinkContext.resolver -> WikiLinkView (async resolution) -> state + metadata
                                                            -> Render: displayText + icon (if multi-note)
```

### Component Dependency Addition
```
thorg-wysiwyg-editor-ts
    depends-on (new)
        thorg-react-primitives  (for WikiLinkHasMultipleTargetNotesIcon)
```

---

## 3. Implementation Phases

### Phase 1: Add Dependency

**Goal:** Enable `thorg-wysiwyg-editor-ts` to import from `thorg-react-primitives`.

**Components Affected:**
- `/libs/ui/thorg-wysiwyg-editor-ts/package.json`

**Key Steps:**
1. Add dependency to `package.json`:
   ```json
   "thorg_thorg-react-primitives": "file:../thorg-react-primitives"
   ```
2. Run `npm install` in `thorg-wysiwyg-editor-ts` to update `package-lock.json`

**Dependencies:** None

**Verification:**
- TypeScript can resolve imports from `thorg_thorg-react-primitives`
- No build errors

---

### Phase 2: Update WikiLinkView Component

**Goal:** Replace `<sup>` element with `WikiLinkHasMultipleTargetNotesIcon`.

**Components Affected:**
- `/libs/ui/thorg-wysiwyg-editor-ts/src/internal/plugins/wiki-link/WikiLinkView.tsx`

**Key Steps:**
1. Add import at top of file:
   ```typescript
   import { WikiLinkHasMultipleTargetNotesIcon } from 'thorg_thorg-react-primitives';
   ```

2. Replace lines 145-152 (the `<sup>` element) with:
   ```tsx
   {isMultiNote && state === 'resolved' && (
     <WikiLinkHasMultipleTargetNotesIcon
       targetCount={metadata.length}
       size={14}
       className="wikiLinkMultiIcon"
     />
   )}
   ```

**Design Decisions:**
- **Size 14px**: Slightly smaller than the default 24px to fit inline with text. The icon's internal viewBox (24x24) will scale proportionally.
- **New CSS class**: Use `wikiLinkMultiIcon` instead of reusing `wikiLinkMultiCount` since they style different elements (icon vs text)

**Dependencies:** Phase 1 complete

**Verification:**
- Component compiles without errors
- Visual inspection shows icon inline with wiki-link text

---

### Phase 3: Update CSS Styling

**Goal:** Style the icon for proper inline appearance.

**Components Affected:**
- `/libs/ui/thorg-wysiwyg-editor-ts/src/internal/plugins/wiki-link/wikiLink.css`

**Key Steps:**
1. Replace or update the `.wikiLinkMultiCount` section with:
   ```css
   /**
    * Multi-note icon indicating wiki-link resolves to multiple notes.
    * Uses WikiLinkHasMultipleTargetNotesIcon from thorg-react-primitives.
    */
   .wikiLinkMultiIcon {
     margin-left: 2px;
     vertical-align: middle;
     /* Inherit color from parent wiki-link */
     color: inherit;
   }
   ```

2. Keep the old `.wikiLinkMultiCount` rule commented out or remove it (cleanup after verification)

**Design Decisions:**
- **`color: inherit`**: Ensures icon uses the wiki-link text color (via currentColor in SVG)
- **`margin-left: 2px`**: Small gap between text and icon (matches old styling)
- **`vertical-align: middle`**: The icon component already sets this, but explicit here for clarity

**Dependencies:** Phase 2 complete

**Verification:**
- Icon aligns vertically with text
- Icon color matches wiki-link text color (cyan for resolved)

---

### Phase 4: Update/Verify E2E Tests

**Goal:** Ensure Playwright tests pass and add visual verification.

**Components Affected:**
- `/libs/ui/thorg-wysiwyg-editor-ts/e2e/wiki-link.spec.ts`
- `/libs/ui/thorg-wysiwyg-editor-ts/e2e/helpers/editor-helpers.ts` (if needed)

**Key Steps:**
1. Update test W-D4 to verify the icon instead of `<sup>` element:
   - Change selector from `.wikiLinkMultiCount` to `.wikiLinkMultiIcon` or to the SVG element
   - Alternatively, query by aria-label: `[aria-label*="target notes"]`

2. Add a new test for visual verification (optional but recommended):
   ```typescript
   test('W-D5: GIVEN multi-note wiki-link WHEN rendered THEN icon displays with correct count badge', async ({ page }) => {
     const multiIcon = page.locator('.wikiLinkMultiIcon');
     await expect(multiIcon.first()).toBeVisible();

     // Verify it's an SVG element
     const svg = multiIcon.first().locator('svg');
     await expect(svg).toBeVisible();

     // Verify aria-label indicates count
     await expect(svg).toHaveAttribute('aria-label', /2 target notes/);
   });
   ```

3. Consider taking a screenshot for visual regression baseline:
   ```typescript
   await takeDebugScreenshot(page, 'wiki-link-multi-icon');
   ```

**Dependencies:** Phases 2-3 complete

**Verification:**
- All existing wiki-link tests pass
- New test verifies icon presence and accessibility

---

### Phase 5: Cleanup

**Goal:** Remove deprecated code and verify full build.

**Components Affected:**
- `/libs/ui/thorg-wysiwyg-editor-ts/src/internal/plugins/wiki-link/wikiLink.css`

**Key Steps:**
1. Remove the old `.wikiLinkMultiCount` CSS rule (if not already done)
2. Run full build: `npm run build` in `thorg-wysiwyg-editor-ts`
3. Run all tests: `npm run test`

**Dependencies:** Phase 4 complete

**Verification:**
- Clean build with no warnings
- All tests pass
- No unused CSS

---

## 4. Technical Considerations

### Icon Sizing
The `WikiLinkHasMultipleTargetNotesIcon` defaults to 24px. For inline text display:
- Start with 14px (approximately text size)
- If too small to read badge number, increase to 16px
- The SVG viewBox is 24x24, so all internal proportions are maintained at any size

### Color Theming
The icon uses:
- `stroke="currentColor"` for paper outlines
- Badge background: `fill: currentColor` via CSS class
- Badge text: Hardcoded contrast colors (dark/light based on color scheme)

This means the icon will automatically use the wiki-link's text color (`--thorg-editor-link-color`).

### Accessibility
The icon component already generates an aria-label: `"${count} target notes"`.
The old `<sup>` had: `aria-label="Resolves to ${count} notes"`.
Both convey similar information. The new label is slightly more concise.

### Performance
No performance concerns. The icon is a small inline SVG (no external resources).

---

## 5. Testing Strategy

### Unit Tests (WikiLinkView.test.tsx)
The existing tests focus on logic (state machine, display text, click behavior).
No changes needed since the icon is a presentation-only change.

### Playwright E2E Tests

| Test ID | Scenario | Expected Outcome |
|---------|----------|------------------|
| W-D4 (update) | Multi-note wiki-link rendered | Icon (`.wikiLinkMultiIcon`) visible with SVG element |
| W-D5 (new) | Multi-note wiki-link icon attributes | SVG has correct aria-label with count |

### Edge Cases to Verify
1. **Single-note wiki-link** - No icon should appear
2. **Broken wiki-link** - No icon should appear (only "(create)" text)
3. **Loading state** - No icon should appear
4. **Count > 9** - Icon displays "9+" (handled by icon component)

### Visual Verification
Use Playwright screenshots to verify:
- Icon aligns with text baseline
- Icon color matches link color
- Icon is appropriately sized (readable badge)

---

## 6. Files to Modify

| File | Type of Change |
|------|---------------|
| `thorg-wysiwyg-editor-ts/package.json` | Add dependency |
| `thorg-wysiwyg-editor-ts/src/internal/plugins/wiki-link/WikiLinkView.tsx` | Replace `<sup>` with icon |
| `thorg-wysiwyg-editor-ts/src/internal/plugins/wiki-link/wikiLink.css` | Add `.wikiLinkMultiIcon` style |
| `thorg-wysiwyg-editor-ts/e2e/wiki-link.spec.ts` | Update test W-D4, add W-D5 |

---

## 7. Acceptance Criteria

1. **Visual**: Multi-note wiki-links show the papers icon with count badge instead of superscript
2. **Styling**: Icon color matches the wiki-link text color
3. **Sizing**: Icon is readable inline with text (14-16px)
4. **Accessibility**: SVG has proper aria-label with target count
5. **Tests**: All existing E2E tests pass; new test verifies icon presence
6. **Build**: Clean compile, no TypeScript or lint errors
7. **Behavior**: Clicking still opens selector dropdown (unchanged)

---

## 8. Open Questions / Decisions Needed

1. **Icon size preference**: Plan uses 14px. Should we verify visually before finalizing? (Recommend taking screenshot during implementation)

2. **CSS cleanup**: Should we remove `.wikiLinkMultiCount` immediately or leave it commented for rollback safety?

3. **Test coverage**: The plan adds one new E2E test. Is additional unit test coverage needed for the icon rendering condition?
