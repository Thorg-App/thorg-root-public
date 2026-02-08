# Plan Review: Internal Notes

## Files Reviewed

- `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/.ai_out/adjust-icon-height/adjust-icon-height/PLAN.md`
- `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/libs/ui/thorg-react-primitives/src/internal/icon/PapersOverlaidOnEachOtherHasNumber/PapersOverlaidOnEachOtherHasNumber.tsx`
- `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/libs/ui/thorg-react-primitives/src/external/icon/WikiLinkHasMultipleTargetNotesIcon/WikiLinkHasMultipleTargetNotesIcon.tsx`
- `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/libs/ui/thorg-wysiwyg-editor-ts/src/internal/plugins/wiki-link/WikiLinkView.tsx`
- CSS files for both icon and wiki-link

## Math Verification

Looking at the SVG:
```tsx
<rect x="9" y="2" width="9" height="12" rx="1" opacity="0.3" />  // Back: y=2 to y=14
<rect x="7" y="4" width="9" height="12" rx="1" opacity="0.5" />  // Middle: y=4 to y=16
<rect x="5" y="6" width="9" height="12" rx="1" />                // Front: y=6 to y=18
<circle cx="17" cy="19" r="4" ... />                              // Badge: y=15 to y=23
```

Papers span: y=2 to y=18 = 16 SVG units (plan says this correctly)
Badge extends to: y=23 (within 24x24 viewBox)
Total visible content: y=2 to y=23 = 21 units

The plan's calculation of 21/16 = 1.3125 ratio is correct. But then it says:
> When caller specifies `size=14` (wanting papers to be 14px):
> - Actual SVG height needed: 14 * (21/16) = 18.375px

This is confused. If we want papers (16 units) to render at 14px:
- Scale factor = 14/16 = 0.875
- The entire 24-unit viewBox renders at: 24 * 0.875 = 21px

So we pass `size=21` to get 14px papers. The plan's math on line 78-79 uses the wrong ratio.

## Core Simplification Insight

The entire "asymmetric sizing" concept is unnecessary. SVGs already handle this naturally:
- Pass `size=21` (or whatever makes papers 14px)
- Add `overflow: visible` so the badge at the bottom isn't clipped
- Done.

The plan's Phase 1 (adding `height` prop) is solving a problem that doesn't exist. The internal icon doesn't need to know about this - the external semantic wrapper calculates the right size and passes it down.

## Why the Plan Over-Engineers

1. The plan author correctly identified the problem but got lost in the solution.
2. The "typography analogy" is good for understanding but led to over-designing with separate height/width concepts.
3. YAGNI violation: creating infrastructure for a pattern that may never repeat.

## What I Approved

Even though I said "APPROVED WITH MINOR REVISIONS", the revisions are substantial:
- Removing Phase 1 entirely
- Simplifying Phase 2 to a few lines
- Dropping Phase 4

This is essentially a different (much simpler) plan. The core insight is sound but the implementation approach was overcomplicated.

## Alternative I Would Have Proposed

```typescript
// WikiLinkHasMultipleTargetNotesIcon.tsx
const PAPERS_HEIGHT_IN_VIEWBOX = 16
const VIEWBOX_SIZE = 24

export function WikiLinkHasMultipleTargetNotesIcon({
  targetCount,
  size,
  className,
}: WikiLinkHasMultipleTargetNotesIconProps) {
  // When size is specified, it refers to the papers height.
  // Scale up to account for the badge extending beyond.
  const effectiveSize = size
    ? Math.round(size * (VIEWBOX_SIZE / PAPERS_HEIGHT_IN_VIEWBOX))
    : undefined

  return (
    <PapersOverlaidOnEachOtherHasNumber
      count={targetCount}
      size={effectiveSize}
      className={`wikiLinkMultipleNotesIcon ${className ?? ''}`}
      aria-label={generateAriaLabel(targetCount)}
    />
  )
}
```

CSS (add to existing):
```css
.wikiLinkMultipleNotesIcon {
  overflow: visible;
}
```

That's it. Two files, minimal changes.

## Testing Strategy Critique

The plan's testing is adequate but the visual tests matter most here. Unit tests for math are less valuable than actually seeing the icon inline with text.

## Follow-up Consideration

If the implementer proceeds with the simplified approach and it works, no follow-up needed. If alignment issues emerge (badge clipping, vertical positioning), those can be addressed reactively with CSS tweaks.
