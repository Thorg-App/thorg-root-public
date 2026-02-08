# PLANNER Private State: wiki-link-multiple-targets-icon

## Session Info
- **Date**: 2026-01-28
- **Branch**: use-icon-from-pimitives-in-editor
- **Status**: Plan Complete

## Explored Files

### Icon Component (thorg-react-primitives)
- `/libs/ui/thorg-react-primitives/src/external/icon/WikiLinkHasMultipleTargetNotesIcon/WikiLinkHasMultipleTargetNotesIcon.tsx`
  - Props: `targetCount` (required, >= 2), `size` (optional, default 24), `className` (optional)
  - Generates aria-label: `"${targetCount} target notes"`
  - Wraps internal `PapersOverlaidOnEachOtherHasNumber`

- `/libs/ui/thorg-react-primitives/src/internal/icon/PapersOverlaidOnEachOtherHasNumber/PapersOverlaidOnEachOtherHasNumber.tsx`
  - SVG with viewBox 0 0 24 24
  - Uses `currentColor` for stroke
  - Badge shows count, formats as "9+" for counts > 9
  - CSS class: `.papers-overlaid-icon`

- `/libs/ui/thorg-react-primitives/src/internal/icon/PapersOverlaidOnEachOtherHasNumber/PapersOverlaidOnEachOtherHasNumber.css`
  - `.papers-overlaid-icon__badge` uses `fill: currentColor`
  - `.papers-overlaid-icon__badge-text` has contrast colors for light/dark mode

### WikiLinkView (thorg-wysiwyg-editor-ts)
- `/libs/ui/thorg-wysiwyg-editor-ts/src/internal/plugins/wiki-link/WikiLinkView.tsx`
  - Lines 145-152: Current `<sup>` rendering for multi-note count
  - Condition: `isMultiNote && state === 'resolved'`
  - `isMultiNote = metadata.length > 1`

- `/libs/ui/thorg-wysiwyg-editor-ts/src/internal/plugins/wiki-link/wikiLink.css`
  - `.wikiLinkMultiCount`: font-size small, color secondary, margin-left 2px
  - Uses CSS variables from `editor-variables.css`

### Package Configuration
- `/libs/ui/thorg-wysiwyg-editor-ts/package.json`
  - Missing dependency on `thorg_thorg-react-primitives`
  - Uses `file:` protocol for local deps (e.g., `@asgard/core-shared`)

### Existing Tests
- `/libs/ui/thorg-wysiwyg-editor-ts/src/internal/plugins/wiki-link/WikiLinkView.test.tsx`
  - Logic tests only (node environment)
  - Tests state machine, display text, click behavior
  - No DOM rendering tests

- `/libs/ui/thorg-wysiwyg-editor-ts/e2e/wiki-link.spec.ts`
  - Test W-D4: Verifies `.wikiLinkMultiCount` visible with text "2"
  - Uses helpers from `e2e/helpers/editor-helpers.ts`

## Key Design Decisions Made

1. **Icon size: 14px** - Smaller than default 24px for inline text fit
2. **New CSS class: `.wikiLinkMultiIcon`** - Different from old `.wikiLinkMultiCount`
3. **Color inheritance** - Icon uses `currentColor`, inherits link color
4. **Minimal test changes** - Update selector in W-D4, add one new test

## Implementation Notes for Executor

### Import Path
```typescript
import { WikiLinkHasMultipleTargetNotesIcon } from 'thorg_thorg-react-primitives';
```
The package name uses underscores, not hyphens.

### CSS Import
The icon's CSS is bundled with the component. No additional CSS import needed in WikiLinkView.

### Test Selector Changes
Old: `.wikiLinkMultiCount` (finds `<sup>`)
New: `.wikiLinkMultiIcon` (finds icon wrapper) or `svg[aria-label*="target notes"]`

## Risks Identified

1. **Icon too small** - 14px might make badge number hard to read. Mitigation: Visual verification during implementation.

2. **CSS specificity** - Icon's internal CSS might conflict with editor variables. Mitigation: Use specific class `.wikiLinkMultiIcon` for overrides.

3. **Test flakiness** - New selector might need wait for icon render. Mitigation: Use existing `waitForWikiLinksResolved` helper.

## Next Steps (if plan approved)

1. Executor switches to implementation mode
2. Add dependency
3. Update WikiLinkView.tsx
4. Update wikiLink.css
5. Run dev server, take screenshots
6. Update E2E tests
7. Run full test suite
8. Commit

## Outstanding Questions for User

1. Preferred icon size (14px vs 16px)? - Can be refined during visual verification
2. Cleanup old CSS immediately or keep for rollback? - Recommend immediate removal
3. Additional test coverage needed? - Current plan covers happy path
