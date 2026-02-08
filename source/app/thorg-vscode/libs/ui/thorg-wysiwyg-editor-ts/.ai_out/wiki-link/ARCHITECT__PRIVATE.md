# Wiki Link Architecture - Private State

## Status
**COMPLETED** - Architecture design document written to `ARCHITECT__PUBLIC.md`

## Key Decisions Made

1. **Plugin structure**: Single `wikiLinkPlugin` array composing all sub-components
2. **File organization**: New `src/plugins/wiki-link/` directory with separate files per concern
3. **Props extension**: Three new props on `ThorgEditorProps` (resolver, config, onWikiLinkClick)
4. **Conditional loading**: Wiki-link plugin only loads if resolver is provided

## Deferred Decisions (Require Spike)

1. **Autocomplete library choice**: SlashProvider vs prosemirror-autocomplete
   - Research noted SlashProvider `[[` trigger is undocumented
   - Spike both before committing

2. **Input rule behavior**: Whether to use input rules alongside autocomplete
   - Potential conflict: user types `[[foo]]`, both input rule and autocomplete may fire
   - Need practical testing

## Architecture Review Notes

### Strengths Identified
- Clean separation of concerns (remark/node/view layers)
- Per-editor configuration maintains flexibility
- Consumer-owned caching keeps library simple
- Conditional plugin loading means zero overhead when not used

### Potential Concerns
- **MINOR**: NodeView context access pattern (React context vs Milkdown ctx) needs clarification in implementation
- **MINOR**: Error handling in resolver interface not fully specified

### Simplification Applied
- Static transclusion only (no embedded editing) - 80/20 decision
- No heading anchor support in V1
- No tag syntax (separate feature)

## Files Referenced

- `/home/nickolaykondratyev/git_repos/thorg_thorg-wysiwyg-editor-ts/.ai_out/wiki-link/RESEARCH__PUBLIC.md`
- `/home/nickolaykondratyev/git_repos/thorg_thorg-wysiwyg-editor-ts/.ai_out/wiki-link/RESEARCH_REVIEW__PUBLIC.md`
- `/home/nickolaykondratyev/git_repos/thorg_thorg-wysiwyg-editor-ts/src/components/ThorgMarkdownEditor.tsx`
- `/home/nickolaykondratyev/git_repos/thorg_thorg-wysiwyg-editor-ts/src/dev/DevBootstrapApp.tsx`
- `/home/nickolaykondratyev/git_repos/thorg_thorg-wysiwyg-editor-ts/ai_input/memory/auto_load/7_milkdown_doc.md`

## Questions for Human (if any arise)

None at this time. Architecture follows established patterns and research recommendations.

## Next Steps for Planner Agent

1. Create implementation plan based on architecture
2. Define work packages for each plugin component
3. Establish testing strategy (unit tests for remark plugins, integration tests for NodeViews)
4. Prioritize autocomplete spike as blocking work item
