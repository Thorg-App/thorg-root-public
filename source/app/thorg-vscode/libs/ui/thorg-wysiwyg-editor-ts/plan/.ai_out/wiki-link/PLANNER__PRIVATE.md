# PLANNER Private Context - Phase 5: Alias Configuration

## Codebase Understanding

### Current State (Post-Phase 4)

The wiki-link implementation is complete through Phase 4:
- `wikiLinkNode.ts`: ProseMirror node with hardcoded `afterTarget` serialization
- `remarkWikiLink.ts`: Remark plugin parsing `[[target|alias]]` syntax
- `WikiLinkContext.tsx`: Context providing resolver, callbacks, ancestorPath
- `standardTransclusionNode.ts`: Similar structure for `![[...]]` syntax
- `ThorgMarkdownEditor.tsx`: Main component with optional resolver prop

### Key Files to Modify

```
src/
├── types/
│   └── wiki-link.ts           # Add WikiLinkConfig, AliasPosition
├── context/
│   └── WikiLinkContext.tsx    # Add config to context value
├── plugins/
│   ├── wiki-link/
│   │   ├── wikiLinkUtils.ts   # NEW: Pure utility functions
│   │   ├── wikiLinkNode.ts    # Factory for toMarkdown with config
│   │   ├── remarkWikiLink.ts  # Factory for remark plugin with config
│   │   └── index.ts           # createWikiLinkPlugin factory
│   └── standard-transclusion/
│       ├── standardTransclusionNode.ts  # Factory for toMarkdown
│       ├── remarkStandardTransclusion.ts
│       └── index.ts           # createStandardTransclusionPlugin factory
└── components/
    └── ThorgMarkdownEditor.tsx  # Add wikiLinkConfig prop
```

### Current Regex Behavior

`WIKI_LINK_PATTERN_CORE = /\[\[([^\]|]+)(?:\|([^\]]+))?\]\]/`

- Group 1: `[^\]|]+` - characters NOT `]` or `|` (stops at FIRST pipe)
- Group 2: `[^\]]+` - characters NOT `]` (CAN include pipes)

So for `[[a|b|c]]`:
- Group 1 = "a" (stops at first pipe)
- Group 2 = "b|c" (includes second pipe)

This means first `|` is ALWAYS the divider. The utility function just needs to interpret which group is target vs alias based on config.

### Technical Notes

1. **Milkdown's $node limitation**: `toMarkdown.runner(state, pmNode)` has no ctx parameter, so config must be captured via closure.

2. **Milkdown's $remark limitation**: Similar - the plugin function `() => (tree) => ...` has no way to receive config except via closure.

3. **Input rule is config-agnostic**: When user types `[[note|alias]]`, the input rule captures literally:
   - match[1] = "note" (from regex group 1)
   - match[2] = "alias" (from regex group 2)

   The node is created with `target: match[1], alias: match[2]`. This is CORRECT for `afterTarget` mode. For `beforeTarget` mode, we need to interpret these differently during parsing AND serialization, but the input rule creates nodes with "raw" captures that get normalized.

   Wait - this is a consideration. Let me think about this more carefully.

   **Input Rule Consideration**:
   If user is in `beforeTarget` mode and types `[[display|note]]`:
   - User EXPECTS: target="note", alias="display"
   - Regex captures: match[1]="display", match[2]="note"
   - Input rule creates: `{ target: "display", alias: "note" }` (WRONG!)

   So the input rule ALSO needs to respect config! The input rule should call `extractTargetAndAlias(match[1], match[2], config.aliasPosition)` before creating the node.

   This means the input rule needs the config too. We'll need a factory: `createWikiLinkInputRule(config)`.

4. **Remark parsing**: Same logic - `parseWikiLinksFromText` needs config to interpret captures correctly.

## Reviewer Feedback Addressed

### Required Changes

1. **Multiple pipes edge case test** - ADDED to Phase 5.2:
   - Explicit test case for `[[a|b|c]]`
   - Documents that first pipe is the divider
   - Tests both `afterTarget` (target="a", alias="b|c") and `beforeTarget` (target="b|c", alias="a")

### Nice-to-Have Addressed

1. **DRY for serialization** - IMPLEMENTED:
   - Created `serializeBracketSyntax(target, alias, position, prefix)` as internal helper
   - `serializeWikiLinkSyntax` and `serializeTransclusionSyntax` are thin wrappers
   - Only difference is `!` prefix, no code duplication

2. **JSDoc on wikiLinkConfig prop** - NOTED in Phase 5.7:
   - Plan explicitly mentions adding JSDoc comment noting config changes require editor recreation

## Implementation Order Rationale

1. **Types first (5.1)**: Everything depends on `WikiLinkConfig` type
2. **Utilities (5.2)**: Pure functions, easy to test, no dependencies on other code
3. **Context (5.3)**: Straightforward extension, enables downstream phases
4. **Remark plugins (5.4)**: Depends on utilities
5. **Node schemas (5.5)**: Depends on utilities
6. **Plugin factories (5.6)**: Combines 5.4 + 5.5 + input rule
7. **Editor integration (5.7)**: Wires everything together
8. **Integration tests (5.8)**: Verifies full flow

## Risk Assessment

- **Low risk**: This is a straightforward config threading exercise
- **Key insight caught during planning**: Input rule also needs config (not just serialization)
- **Backward compatibility**: Maintained via default exports

## Questions Resolved

- Q: Nested transclusion config propagation?
  A: Config flows through WikiLinkContext. Nested Milkdown instances get config via props passed to their WikiLinkContextProvider.

- Q: Editor recreation on config change?
  A: Acceptable per task doc. Will add JSDoc noting this.
