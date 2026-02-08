# Plan Review: Use WikiLinkHasMultipleTargetNotesIcon in Editor

## Executive Summary

The plan is well-structured and technically sound for a straightforward component swap. The approach correctly identifies all affected files and follows existing codebase patterns. However, there is one **critical issue** with the dependency naming convention that must be fixed, and one CSS-related concern about color handling in light mode.

## Critical Issues (BLOCKERS)

### 1. Dependency Naming Convention Mismatch

- **Issue:** Plan proposes using `thorg_thorg-react-primitives` as the dependency name, but the package.json in `thorg-react-primitives` defines its name as `"thorg_thorg-react-primitives"` (with underscore).
- **Impact:** The dependency already matches - this is actually correct. However, the file-based dependency path pattern in the editor's `package.json` uses format `"@asgard/core-shared": "file:../../core-shared/asgard-core-shared-ts"` which is different from the plan's proposed `"thorg_thorg-react-primitives": "file:../thorg-react-primitives"`.
- **Recommendation:** Verify import conventions in the codebase. The dependency should work as proposed since the target `package.json` uses `thorg_thorg-react-primitives` as its name. The import statement `import { WikiLinkHasMultipleTargetNotesIcon } from 'thorg_thorg-react-primitives';` matches this pattern.

**STATUS: Not a blocker - the naming is actually consistent.**

## Major Concerns

### 1. Light Mode Badge Text Visibility

- **Concern:** The icon's CSS uses `prefers-color-scheme: light` media query to set badge text color to white (`#ffffff`). If the wiki-link color (cyan) is used as the badge background via `currentColor`, white text on cyan may have insufficient contrast in light mode.
- **Why:** The badge uses `fill: currentColor` for background, inheriting the wiki-link color. White text on cyan (#00CED1 or similar) may not meet WCAG contrast requirements.
- **Suggestion:** After implementation, visually verify light mode appearance. May need to override `.papers-overlaid-icon__badge-text` in `wikiLink.css` or accept the current theming behavior.

### 2. CSS Cleanup Timing (Answering Open Question #2)

- **Concern:** Plan asks whether to remove `.wikiLinkMultiCount` immediately or leave for rollback.
- **Recommendation:** **Remove immediately** in Phase 5 as planned. Rationale:
  1. CSS cleanup is cheap - the class can be re-added trivially if needed
  2. Dead CSS adds cognitive load and maintenance burden
  3. Git history provides full rollback capability
  4. Following the "no unused code" principle from CLAUDE.md

## Simplification Opportunities (PARETO)

### 1. Combine Phases 3 and 5

- **Current approach:** Phase 3 adds new CSS, Phase 5 removes old CSS
- **Simpler alternative:** Do both in Phase 3 (add `.wikiLinkMultiIcon`, remove `.wikiLinkMultiCount` in same commit)
- **Value:** Fewer commits, atomic change, no intermediate "two styles exist" state

### 2. E2E Test Consolidation (Answering Open Question #3)

- **Current approach:** Update W-D4, add W-D5
- **Simpler alternative:** Just update W-D4 to verify the icon and its aria-label in one test
- **Value:** One test is sufficient for this visual change. The aria-label check fits naturally within W-D4's scope since we're already verifying the multi-note indicator is present.

Proposed consolidated W-D4:
```typescript
test('W-D4: GIVEN markdown with [[shared-concept]] WHEN rendered THEN multi-note icon shown', async ({ page }) => {
  const multiIcon = page.locator('.wikiLinkMultiIcon');
  await expect(multiIcon.first()).toBeVisible();

  // Verify it's the correct SVG icon with accessibility
  const svg = multiIcon.first().locator('svg');
  await expect(svg).toHaveAttribute('aria-label', /2 target notes/);

  // The parent wiki-link should be resolved
  const multiVaultLink = page.locator('.wikiLink.resolved:has(.wikiLinkMultiIcon)').first();
  await expect(multiVaultLink).toBeVisible();
});
```

## Minor Suggestions

1. **Icon Size (Answering Open Question #1):** 14px is a reasonable starting point. Take a screenshot during implementation to verify. If the badge number is illegible, 16px is the fallback. Document the chosen size with a brief comment in the CSS.

2. **CSS Comment:** Update the comment in `wikiLink.css` section header to reflect the icon change:
   ```css
   /* ==========================================================================
    * Multi-Note Styles
    * Icon shown when a wiki-link resolves to notes in multiple vaults.
    * Uses WikiLinkHasMultipleTargetNotesIcon from thorg-react-primitives.
    * ========================================================================== */
   ```

3. **Consider extracting icon size as CSS variable:** If consistent icon sizing becomes a pattern, define `--thorg-editor-inline-icon-size: 14px` in editor-variables.css. Not necessary for this change but worth considering for future.

## Strengths

1. **Clear problem statement and constraints** - The plan accurately identifies what needs to change and why.

2. **Correct dependency direction** - Adding `thorg-react-primitives` as a dependency of `thorg-wysiwyg-editor-ts` maintains the UI layer hierarchy.

3. **Phased approach** - Breaking into logical phases makes implementation easy to track and test incrementally.

4. **Edge cases identified** - The testing strategy correctly identifies single-note, broken, loading, and count>9 scenarios.

5. **Accessibility preserved** - The new icon maintains aria-label for screen readers with similar semantic content.

6. **Color theming handled** - Using `color: inherit` and `currentColor` correctly leverages the existing wiki-link color system.

7. **No over-engineering** - This is a straightforward component swap without unnecessary abstraction.

## Verdict

- [ ] APPROVED
- [x] APPROVED WITH MINOR REVISIONS
- [ ] NEEDS REVISION
- [ ] REJECTED

### Required Revisions Before Implementation

1. Consolidate Phases 3 and 5 (remove old CSS in same commit as adding new)
2. Consolidate W-D4 and W-D5 into a single updated test

### Recommended (but not blocking)

1. Take screenshot to verify 14px sizing during implementation
2. Visually verify light mode appearance after implementation
