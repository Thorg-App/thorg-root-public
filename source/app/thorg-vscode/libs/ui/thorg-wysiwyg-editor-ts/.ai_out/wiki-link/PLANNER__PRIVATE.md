# PLANNER Private Context - Wiki Link Feature

## Session: Phase 5 Planning - Alias Configuration

**Date**: 2026-01-22
**Task**: Create detailed implementation plan for Phase 5: Alias Configuration

---

## Context Read

Files analyzed:
- `plan/wiki-link/tasks/todo/5_alias-configuration.md` - Task requirements
- `plan/wiki-link/wiki-link-high-level-plan.md` - Main feature design
- `src/types/wiki-link.ts` - Type definitions (WikiLinkTarget, WikiLinkResolver, etc.)
- `src/context/WikiLinkContext.tsx` - Context with ancestorPath, resolver
- `src/constants/ThorgMarkdownEditorConstants.ts` - WIKI_LINK_ALIAS_DIVIDER exists
- `src/plugins/wiki-link/remarkWikiLink.ts` - Remark parsing (parseWikiLinksFromText)
- `src/plugins/wiki-link/wikiLinkNode.ts` - PM node schema with toMarkdown
- `src/plugins/wiki-link/wikiLinkInputRule.ts` - Input rule
- `src/plugins/standard-transclusion/remarkStandardTransclusion.ts` - Transclusion parsing
- `src/plugins/standard-transclusion/standardTransclusionNode.ts` - Transclusion PM node
- `src/components/ThorgMarkdownEditor.tsx` - Main editor component
- `src/plugins/wiki-link/remarkWikiLink.test.ts` - Existing tests (good patterns)
- `src/plugins/wiki-link/wikiLinkNode.test.ts` - Serialization tests

---

## Key Observations

1. **WIKI_LINK_ALIAS_DIVIDER already exists**: `'|'` in ThorgMarkdownEditorConstants.ts
2. **WikiLinkConfig does NOT exist**: Must create in types
3. **WikiLinkContext does NOT have config**: Must add
4. **Parsing hardcodes afterTarget**: match[1]=target, match[2]=alias
5. **Serialization hardcodes afterTarget**: `[[${target}|${alias}]]`
6. **Both wiki-link and transclusion need updating**: Same pattern

---

## Critical Decision: Config in toMarkdown

**Challenge**: The `toMarkdown` runner in Milkdown nodes does NOT have access to React context. It's called during ProseMirror's markdown export, outside React's render tree.

**Options Considered**:
1. Module-level variable (rejected - global state)
2. Node factory with closure capture (selected)
3. Store config in document attrs (too complex)

**Selected: Factory Pattern**
```typescript
export function createWikiLinkNode(config: WikiLinkConfig) {
  return $node('wikiLink', () => ({
    // ... schema
    toMarkdown: {
      runner: (state, pmNode) => {
        // Config captured in closure
        const value = serializeWikiLinkSyntax(target, alias, config.aliasPosition);
      },
    },
  }));
}
```

This keeps the code pure (no global state) while providing config access during serialization.

---

## Implementation Simplifications

### Input Rule Does NOT Need Config
The input rule creates a ProseMirror node with `target` and `alias` attributes. The attribute names are always the same - only the serialization output format changes based on config. So `wikiLinkInputRule` remains unchanged.

### Regex Pattern Unchanged
The pattern `\[\[([^\]|]+)(?:\|([^\]]+))?\]\]` works for both modes:
- Group 1: First part (before divider)
- Group 2: Second part (after divider)

The interpretation differs:
- afterTarget: group1=target, group2=alias
- beforeTarget: group1=alias, group2=target

---

## Test Strategy Notes

### Unit Tests (Pure Functions)
These are easy and reliable:
- `extractTargetAndAlias` - both modes
- `serializeWikiLinkSyntax` - both modes
- `serializeTransclusionSyntax` - both modes

### Integration Tests (Full Editor)
More complex but needed for round-trip verification:
- Would require setting up a full Milkdown editor with config
- Can defer to existing test patterns in the codebase

### Decision: Focus on Unit Tests
The pure utility functions provide high coverage with low complexity. Integration tests can be added incrementally.

---

## Backward Compatibility Strategy

Export both:
1. Factory function: `createWikiLinkPlugin(config)`
2. Default instance: `wikiLinkPlugin = createWikiLinkPlugin()`

Existing code using `wikiLinkPlugin` continues to work without changes.

---

## Potential Issues to Watch

1. **Editor recreation on config change**: Acceptable per requirements, but should document
2. **Config in nested transclusion**: Must pass config through context to nested editors
3. **Test file patterns**: Follow GIVEN/WHEN/THEN pattern established in codebase

---

## For Future Sessions

### Phase 6+ Considerations
- If alias autocompletion is added, it should also respect aliasPosition
- Heading anchors `[[note#heading]]` would need similar config handling

---

## Related Artifacts

- Plan output: `.ai_out/wiki-link/PLANNER__PUBLIC.md`
- Task requirements: `plan/wiki-link/tasks/todo/5_alias-configuration.md`
- High-level plan: `plan/wiki-link/wiki-link-high-level-plan.md`
