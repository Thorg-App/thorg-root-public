# Plan Revision 1: Response to Reviewer Feedback

## Summary of Changes

The plan has been revised to address all 4 reviewer issues. The core architecture remains unchanged -- the revisions are additive (adding missing migration details) rather than structural.

### BLOCKER #1 and #2: Legacy transclusion CSS variables (FIXED)

**Problem:** `wikiLink.css` and `mermaidDiagram.css` actively consume `--thorg-editor-transclusion-border`, `--thorg-editor-transclusion-background`, and `--thorg-editor-transclusion-header-background`. The plan proposed removing these.

**Fix (PARETO):** Keep the old fields in `EditorTransclusionTheme` alongside the new per-side fields. The old fields continue to set the legacy CSS variables via `useApplyThemeVariables` (existing lines 108-114 unchanged). The transclusion container CSS (`standardTransclusion.css`) migrates to new per-side variables, while wikiLink/mermaid continue using the legacy variables untouched.

This is the simplest approach -- zero changes to wikiLink.css or mermaidDiagram.css. Migration of those files to dedicated variables is deferred to a future task (added to Section 9).

### NON-BLOCKING #3: `transclusion-table-cell.spec.ts` (FIXED)

**Problem:** Test asserts background is NOT transparent, but Craft theme sets `background: 'transparent'`.

**Fix:** Added to Section 6 change list and Section 15 with guidance to update the assertion. The test should verify correct table-cell layout behavior rather than checking for non-transparent background.

### NON-BLOCKING #4: Nesting level `border-left-color` override (ACCEPTED AS-IS)

**Problem:** The plan's proposed `border-left-color` override for `.level-2`/`.level-3` applies to ALL themes.

**Assessment:** This is acceptable behavior. For card-style themes, the left border color matching the accent per nesting level creates desirable visual distinction. The box-shadow is the primary visual container in card mode, so the border color shift is subtle. No change needed (YAGNI for the hypothetical future theme case).

### Minor #5: Header gradient reference (DOCUMENTED)

The `standardTransclusionHeaderLine` gradient uses `--thorg-editor-transclusion-border`. Since the legacy variable is now retained, this continues to work. Added a note in Section 4.3.

## Files Modified

- `PLAN__theme_flexibility.md` -- All revisions applied in-place with "Changes from Review" section at the top

## Confidence

The plan should now pass review. All blockers are resolved with the simplest possible approach (PARETO). The legacy variable retention strategy adds no complexity -- it is literally "do NOT remove existing code" plus "add new code alongside."
