# Architecture Reviewer - Internal State

## Review Session

**Date**: 2026-01-22
**Branch**: wiki-link
**Diff Size**: ~6500 lines across ~35 new files

## Files Reviewed

### Primary Implementation Files
- `src/types/wiki-link.ts` - Core type definitions
- `src/types/index.ts` - Barrel exports
- `src/constants/ThorgMarkdownEditorConstants.ts` - WIKI_LINK_PATTERN_CORE, WIKI_LINK_ALIAS_DIVIDER
- `src/context/WikiLinkContext.tsx` - Context provider and hook
- `src/plugins/wiki-link/remarkWikiLink.ts` - Remark MDAST parser
- `src/plugins/wiki-link/wikiLinkNode.ts` - ProseMirror node schema
- `src/plugins/wiki-link/wikiLinkInputRule.ts` - Input rule for live typing
- `src/plugins/wiki-link/wikiLinkUtils.ts` - Pure utility functions
- `src/plugins/wiki-link/WikiLinkView.tsx` - React NodeView component
- `src/plugins/wiki-link/wikiLinkView.ts` - $view registration
- `src/plugins/wiki-link/index.ts` - Plugin barrel and factories
- `src/plugins/standard-transclusion/remarkStandardTransclusion.ts` - Transclusion parser
- `src/plugins/standard-transclusion/standardTransclusionNode.ts` - Transclusion schema
- `src/plugins/standard-transclusion/standardTransclusionView.ts` - Transclusion $view
- `src/plugins/standard-transclusion/StandardTransclusionView.tsx` - React component
- `src/components/ThorgMarkdownEditor.tsx` - Main component integration
- `src/styling/editor-variables.css` - CSS custom properties

### Test Files
- `src/plugins/wiki-link/remarkWikiLink.test.ts`
- `src/plugins/wiki-link/wikiLinkNode.test.ts`
- `src/plugins/wiki-link/wikiLinkInputRule.test.ts`
- `src/plugins/wiki-link/wikiLinkUtils.test.ts`
- `src/plugins/wiki-link/WikiLinkView.test.tsx`
- `src/plugins/standard-transclusion/remarkStandardTransclusion.test.ts`
- `src/plugins/standard-transclusion/standardTransclusionNode.test.ts`
- `src/context/WikiLinkContext.test.tsx`

## Architecture Assessment Summary

### What I Verified

1. **No VSCode Dependencies**: Confirmed all imports are from React, Milkdown, ProseMirror, and unist-util-visit (standard remark utility). No `vscode` imports.

2. **No Node.js Dependencies in Core**: The library uses only browser-compatible APIs. No `fs`, `path`, `child_process`, etc.

3. **Type Flow**: Verified the dependency graph flows correctly:
   ```
   types/ <- constants/
     ^         ^
     |         |
   context/ <- plugins/
               ^
               |
           components/
   ```

4. **Factory Pattern Correctness**: Checked that factory functions capture config via closure correctly for Milkdown's plugin system.

5. **Context Usage**: Verified `useWikiLinkContext()` is only used in appropriate React components (NodeViews), not in plugin registration code.

### Non-Obvious Implementation Details I Found

1. **Transclusion as Inline**: The `standardTransclusionNode` uses `group: 'inline'` even though it renders as block. This is documented as "V1 simplicity" to allow parsing within paragraphs. CSS handles block display.

2. **$view Object Identity**: Milkdown's `$view` matches node schemas by object identity, not by type name. This is why the factory pattern returns both `plugins` and `nodeSchema` - the same instance must be used for registration and view creation.

3. **Plugin Load Order**: Transclusion (`![[...]]`) must be parsed before wiki-link (`[[...]]`) because the transclusion pattern is a superset. The regex for wiki-link would match transclusions if processed first (the `!` would be left as text).

4. **Input Rule Anchoring**: The input rule regex uses `$` anchor to only match at cursor position. This is standard for Milkdown/ProseMirror input rules.

### Things I Did NOT Verify (Out of Scope)

- Full Milkdown integration (would require running the editor)
- CSS rendering (would require visual testing)
- Round-trip markdown preservation (covered by unit tests)

## Concerns Not Raised in Public Review

### Minor Code Style Notes

1. Some JSDoc comments use `/` instead of `*` for continuation lines - this is acceptable but inconsistent with standard JSDoc formatting.

2. The `WIKI_LINK_PATTERN_CORE` regex could benefit from inline comments explaining each capture group.

### Technical Debt Identified

1. The `@vitest-environment node` workaround is used across multiple test files. This should be tracked and resolved when the jsdom ESM issue is fixed.

2. The `as unknown as CustomType` pattern is used in multiple places. Consider creating type-safe utility functions if this pattern grows.

## Follow-up Items for Future Reviews

1. Watch for changes to plugin loading order in `MilkdownEditorCore`
2. Monitor for additional custom MDAST types requiring similar patterns
3. Track the transclusion inline-vs-block decision for V2

## Approval Rationale

- No architecture violations found
- All dependencies flow in correct directions
- No VSCode/Node.js leakage
- Factory patterns are idiomatic for Milkdown
- Test coverage appears comprehensive
- Code is well-documented with appropriate comments for non-obvious decisions
