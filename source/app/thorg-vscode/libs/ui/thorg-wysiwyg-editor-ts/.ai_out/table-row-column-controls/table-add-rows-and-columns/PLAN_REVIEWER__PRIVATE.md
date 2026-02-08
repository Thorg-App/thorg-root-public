# Plan Reviewer Private State

## Review Session: 2026-01-23

### Files Examined
- `/home/nickolaykondratyev/git_repos/thorg_thorg-wysiwyg-editor-ts/.ai_out/table-row-column-controls/table-add-rows-and-columns/PLANNER__PUBLIC.md` - The plan under review
- `/home/nickolaykondratyev/git_repos/thorg_thorg-wysiwyg-editor-ts/CLAUDE.md` - Project standards (via system context)
- `/home/nickolaykondratyev/git_repos/thorg_thorg-wysiwyg-editor-ts/src/components/ThorgMarkdownEditor.tsx` - Main editor component
- `/home/nickolaykondratyev/git_repos/thorg_thorg-wysiwyg-editor-ts/src/plugins/wiki-link/index.ts` - Existing plugin pattern
- `/home/nickolaykondratyev/git_repos/thorg_thorg-wysiwyg-editor-ts/src/plugins/wiki-link/wikiLinkView.ts` - Existing view pattern

### Key Codebase Observations

1. **Existing plugin patterns use Milkdown utilities**: `$node`, `$view`, `$remark`, `$inputRule`, `$command`. No `$prose` plugins exist in codebase yet.

2. **NodeView pattern is well-established**: `createWikiLinkView` and `createStandardTransclusionView` use `$view` with `useNodeViewFactory` from `@prosemirror-adapter/react`.

3. **GFM commands confirmed available**: Verified `addRowAfterCommand`, `addColAfterCommand`, `addRowBeforeCommand`, `addColBeforeCommand` are exported from `@milkdown/preset-gfm@7.18.0`.

4. **No CSS variables file found**: The plan references `editor-variables.css` but I didn't find it in the codebase during search. This needs verification.

5. **Test patterns are BDD-style**: Existing tests use `describe('GIVEN...', () => { it('WHEN... THEN...') })` pattern.

### Critical Assessment

The plan is 80% ready. The main gap is the selection manipulation strategy. This is not a "nice to have" - it's the core technical challenge. Without a concrete approach, implementation will hit a wall.

**Why selection is tricky:**
- `addRowAfterCommand` operates on the row containing the cursor
- Clicking an overlay button outside the table loses table selection
- Need to programmatically set selection inside table before command
- ProseMirror selections in table cells require understanding of table node structure

### Simplification Verdict

I raised the CSS hover zone alternative as a PARETO simplification, but I'm not fully convinced it's better. The trade-offs:

**ProseMirror plugin approach (plan's recommendation):**
- More JavaScript logic
- Doesn't touch table rendering
- Clean separation

**CSS hover zone with decoration:**
- Less JavaScript
- Requires understanding ProseMirror decorations (also a new pattern)
- May conflict with table editing UX

The plan's approach is fine. The CSS alternative is worth mentioning but not a blocker.

### Follow-Up Items

If I were to continue as implementer:
1. Research spike: How do Milkdown/ProseMirror table commands determine which row/column to operate on?
2. Verify whether `editor-variables.css` exists or needs creation
3. Consider whether `handleDOMEvents` approach is simpler than document-level listeners

### Confidence Level

**High confidence** that this plan will lead to a working feature with the revision for selection handling. The planner did good research and the approach is sound.

---

## Iteration 1 Verification - 2026-01-23

### Summary

All feedback items have been adequately addressed by the planner.

### Critical Issue Resolution

The selection manipulation strategy is now well-specified with:
- ProseMirror transaction sequence
- Code sketch showing table traversal (`table > tableRow > tableCell`)
- TextSelection creation at correct position
- Focus preservation via preventDefault

**Verdict**: RESOLVED - The algorithm is clear enough for implementation.

### Concern Resolutions

1. **`$prose` pattern**: Plugin structure code sketch added - RESOLVED
2. **Positioning**: Changed to `position: absolute` within editor - RESOLVED
3. **Cleanup**: Explicit `destroy()` method and risk row added - RESOLVED

### Simplification Decisions

The planner's rejections are reasonable:
- CSS hover zones: Would require Decorations (also a new pattern)
- Single button: Spec requires bars for affordance

The acceptance of skipping transitions is good PARETO application.

### Remaining Risks

Low risk items that implementation will handle:
- Exact cell position calculation may need adjustment during coding
- Testing multiple tables scenario
- Edge cases with 1x1 tables

### Final Assessment

**Plan is APPROVED FOR IMPLEMENTATION.**

The planner demonstrated good engagement with feedback, provided concrete code sketches, and made reasonable decisions on suggestions. No further iteration needed.

### Next Steps

1. IMPLEMENTER should begin with Phase 1 (plugin foundation)
2. TDD approach recommended for `hoverZoneDetection.ts`
3. Visual verification with Playwright at each phase
