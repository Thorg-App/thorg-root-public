# DRY Reviewer Private Notes

## Review Session State

- **Date**: 2026-01-22
- **Branch**: wiki-link
- **Diversion commit**: 9003da21991b9079920e34e610558c7e61588ef8
- **Status**: COMPLETE

## Files Reviewed

### Core Plugin Files
- `src/plugins/wiki-link/remarkWikiLink.ts` - Remark plugin for [[target|alias]]
- `src/plugins/wiki-link/wikiLinkNode.ts` - ProseMirror node schema
- `src/plugins/wiki-link/wikiLinkInputRule.ts` - Live typing input rule
- `src/plugins/wiki-link/wikiLinkUtils.ts` - Shared utility functions
- `src/plugins/wiki-link/wikiLinkView.ts` - $view registration
- `src/plugins/wiki-link/WikiLinkView.tsx` - React component
- `src/plugins/wiki-link/wikiLink.css` - Styling
- `src/plugins/wiki-link/index.ts` - Barrel exports

### Transclusion Files
- `src/plugins/standard-transclusion/remarkStandardTransclusion.ts` - Remark plugin for ![[target]]
- `src/plugins/standard-transclusion/standardTransclusionNode.ts` - ProseMirror node
- `src/plugins/standard-transclusion/standardTransclusionView.ts` - $view registration
- `src/plugins/standard-transclusion/StandardTransclusionView.tsx` - React component
- `src/plugins/standard-transclusion/standardTransclusion.css` - Styling
- `src/plugins/standard-transclusion/index.ts` - Barrel exports

### Shared Files
- `src/constants.ts` - WIKI_LINK_ALIAS_DIVIDER, WIKI_LINK_PATTERN_CORE
- `src/types/wiki-link.ts` - Type definitions
- `src/context/WikiLinkContext.tsx` - React context for resolver
- `src/styling/editor-variables.css` - CSS variables

### Test Files
- `src/plugins/wiki-link/remarkWikiLink.test.ts`
- `src/plugins/wiki-link/wikiLinkNode.test.ts`
- `src/plugins/wiki-link/wikiLinkInputRule.test.ts`
- `src/plugins/wiki-link/wikiLinkUtils.test.ts`
- `src/plugins/wiki-link/WikiLinkView.test.tsx`
- `src/plugins/standard-transclusion/remarkStandardTransclusion.test.ts`
- `src/plugins/standard-transclusion/standardTransclusionNode.test.ts`

## DRY Analysis Details

### Identified Patterns

1. **isTextNode type guard** - Duplicated in remarkWikiLink.ts and remarkStandardTransclusion.ts
   - Decision: Acceptable code duplication, not knowledge duplication
   - Rationale: Type guards are simple, TypeScript benefits from local definitions

2. **parseXXXFromText functions** - Similar structure in both plugins
   - Decision: Acceptable knowledge separation
   - Rationale: Different MDAST types, may evolve independently

3. **parseMarkdown match functions** - Similar boilerplate
   - Decision: Acceptable, this is Milkdown's plugin pattern
   - Rationale: Each plugin identifies its own MDAST type

4. **serializeBracketSyntax** - Correctly abstracted in wikiLinkUtils.ts
   - Uses prefix parameter for '' vs '!' distinction
   - Single source of truth for serialization logic

### Knowledge That IS Properly Centralized

1. Alias position interpretation: `extractTargetAndAlias()`
2. Bracket serialization: `serializeBracketSyntax()` internal, exposed via `serializeWikiLinkSyntax()` and `serializeTransclusionSyntax()`
3. Pattern definition: `WIKI_LINK_PATTERN_CORE` in constants.ts
4. Alias divider: `WIKI_LINK_ALIAS_DIVIDER` in constants.ts
5. Configuration: `WikiLinkConfig` and `DEFAULT_WIKI_LINK_CONFIG`

### Design Decision Notes

The transclusion uses the same alias parsing utilities as wiki-links because they share the same syntax for the `|alias` portion. This is correct - if the alias syntax changed, it would change for both features.

The transclusion has a separate regex `STANDARD_TRANSCLUSION_PATTERN` because it includes the `!` prefix and represents a different feature. The core `WIKI_LINK_PATTERN_CORE` is shared for the bracket+alias portion.

## Reviewer Notes

This is a well-designed feature implementation. The author clearly understood the distinction between code duplication and knowledge duplication. The similar structures between wiki-link and transclusion plugins are intentional - they follow the same Milkdown plugin pattern but encode different domain knowledge.

No follow-up actions required unless future changes reveal that these features evolve together more tightly than expected.
