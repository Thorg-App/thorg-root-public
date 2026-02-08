# Planner Private Notes (Revision 1)

## Decision Log

### Issue #1 + #2: Legacy CSS variable retention

**Options considered:**
- (A) Keep old fields in EditorTransclusionTheme + keep old CSS variable assignments -- CHOSEN
- (B) Migrate wikiLink.css and mermaidDiagram.css to new dedicated variables -- rejected (scope creep)
- (C) Rename old variables to "general-purpose" names -- rejected (unnecessary churn, can be done later)

**Why (A):** Zero additional files to change. The old fields serve double duty: they provide the legacy
CSS variables for wikiLink/mermaid AND they describe the general appearance of editor elements
(which IS what wikiLink/mermaid use them for). The naming is suboptimal ("transclusion" in the
variable name for a general-purpose border), but renaming is a separate cleanup task.

### Issue #3: transclusion-table-cell.spec.ts

The test at line 102-114 checks background is NOT transparent. With Craft theme, the table-cell
CSS override does:
```css
.ProseMirror td .standardTransclusion { box-shadow: none; margin: 0; padding: 8px 10px; }
```
It does NOT set background. So the transclusion inherits its container `background` property,
which Craft sets to 'transparent'. The test WILL fail.

The fix is straightforward: update the assertion. The test name says "keeps background color"
which is actually testing that the table-cell context doesn't strip background. But with
transparent background, the concept of "keeping" it is meaningless. The test should instead
verify that the transclusion displays correctly in a table cell (which other tests in the
same file already do).

### Issue #4: Nesting border-left-color

I critically evaluated this and decided it's a non-issue:
1. The plan ADDS new CSS: `.standardTransclusion.level-2 { border-left-color: var(--accent-secondary) }`
2. This does NOT exist today -- it's new for the scholarly design
3. For card-style themes, ALL borders are visible, and having left-border match accent per level
   is actually a nice visual improvement even in card mode
4. The concern about "unexpectedly changing left border color" is valid in theory but:
   - Card themes define borderLeft.color in ThemeProperties
   - The CSS override takes precedence (specificity: .standardTransclusion.level-2)
   - This creates INTENTIONAL visual distinction for nesting
5. If a future theme truly needs static border colors across levels, we can add a
   `nestingBorderOverride: 'accent' | 'static'` flag. Until then: YAGNI.

### CSS variable naming note (from reviewer minor #2)

The reviewer noted that new variables use `--thorg-transclusion-*` (no `editor-`) while old ones
use `--thorg-editor-transclusion-*`. This is deliberate in the plan. Both coexist. The new naming
is shorter and follows a component-level convention. I did not add explicit documentation about
this in the plan since the variable tables already show the exact names.

## Verification checklist for next review

- [ ] All old fields present in EditorTransclusionTheme interface (Section 4.1)
- [ ] Old variables listed as RETAINED not REMOVED (Section 4.2, Section 8.0)
- [ ] Craft theme values include legacy fields (Section 4.4)
- [ ] useApplyThemeVariables step says KEEP + ADD (Phase A, Step A4)
- [ ] editor-variables.css step says KEEP old transclusion fallbacks (Phase B, Step B1)
- [ ] transclusion-table-cell.spec.ts in change list (Section 6) and regression list (Section 15)
- [ ] wikiLink.css and mermaidDiagram.css listed as NOT changed (Section 6)
- [ ] Wiki-link/Mermaid migration in future tasks (Section 9)
- [ ] Legacy variable unit tests added (Section 13.1)
- [ ] Header gradient note in Section 4.3
