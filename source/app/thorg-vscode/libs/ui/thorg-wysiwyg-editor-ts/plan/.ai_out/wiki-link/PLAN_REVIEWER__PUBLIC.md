# Plan Review: Phase 5 - Alias Configuration

## Executive Summary

The plan is solid and well-structured. It correctly identifies the core technical challenge (toMarkdown has no React context access) and proposes a clean factory pattern solution. The implementation is backward compatible, follows DRY principles with shared parsing utilities, and maintains KISS by keeping the existing behavior as default. Minor revision recommended: consolidate the two utility files into one and add one missing test case.

## Verdict

- [ ] APPROVED
- [x] APPROVED WITH MINOR REVISIONS
- [ ] NEEDS REVISION
- [ ] REJECTED

---

## Strengths

1. **Factory pattern is correct**: The closure-based factory (`createWikiLinkNode(config)`) is the right approach for passing config to `toMarkdown` without global state or hacks.

2. **Pure utility functions**: `extractTargetAndAlias()` and `serializeWikiLinkSyntax()` are pure, testable, and reusable. This follows SRP and enables comprehensive unit testing.

3. **Backward compatibility**: Exporting both `createWikiLinkPlugin(config)` and `wikiLinkPlugin` (default instance) means existing code continues to work.

4. **Consistent treatment**: Both wiki-link and transclusion get the same factory treatment, maintaining consistency.

5. **Input rule unchanged**: Correctly identified that the input rule does not need config - it creates nodes with semantic `target`/`alias` attributes, which are the same regardless of format.

6. **Default behavior preserved**: `afterTarget` as default matches Obsidian and maintains backward compatibility.

7. **Clear implementation phases**: 5.1-5.8 are logical, incremental steps.

---

## Major Concerns

None. The plan addresses all requirements.

---

## Minor Concerns

### 1. Transclusion Serialization Utility Duplication

**Issue**: The plan creates two very similar serialization functions:
- `serializeWikiLinkSyntax(target, alias, aliasPosition)` -> `[[...]]`
- `serializeTransclusionSyntax(target, alias, aliasPosition)` -> `![[...]]`

**Concern**: This is mild DRY violation - the only difference is the `!` prefix.

**Recommendation**: Consider a single internal function with a `prefix` parameter:
```typescript
function serializeBracketSyntax(
  target: string,
  alias: string,
  aliasPosition: AliasPosition,
  prefix: '' | '!'
): string;

export const serializeWikiLinkSyntax = (t, a, pos) => serializeBracketSyntax(t, a, pos, '');
export const serializeTransclusionSyntax = (t, a, pos) => serializeBracketSyntax(t, a, pos, '!');
```

**Severity**: Minor - the current approach works fine. This is a nice-to-have.

### 2. Missing Edge Case Test

**Issue**: Test cases mention `[[a|b|c]]` (multiple pipes) but the handling is not explicitly documented.

**Question**: With multiple pipes, which is the divider?
- `afterTarget`: `[[target|alias]]` where target could be `a|b` and alias `c`?
- Or: `[[target|alias]]` where target is `a` and alias is `b|c`?

The regex `\[\[([^\]|]+)(?:\|([^\]]+))?\]\]` captures:
- Group 1: `[^\]|]+` = characters that are NOT `]` or `|` (stops at first pipe)
- Group 2: `[^\]]+` = characters that are NOT `]` (includes pipes)

So `[[a|b|c]]` parses as target=`a`, alias=`b|c` (first pipe is divider).

**Recommendation**: Add explicit test case for this behavior:
```typescript
it('WHEN parsing [[a|b|c]] THEN first pipe is divider', () => {
  const result = extractTargetAndAlias('a', 'b|c', 'afterTarget');
  expect(result).toEqual({ target: 'a', alias: 'b|c' });
});
```

**Severity**: Minor - current regex behavior is correct, just needs explicit test coverage.

---

## Simplification Opportunities (PARETO)

### Consider: Is `beforeTarget` Actually Needed Now?

The task document says `beforeTarget` "matches some other wikis" but doesn't specify which.

**Research**:
- Obsidian: `afterTarget` (`[[note|display]]`)
- Dendron: `afterTarget`
- Roam: `afterTarget`
- Wikipedia: `afterTarget` (`[[Page|display]]`)
- MediaWiki: `afterTarget` by default (some instances may differ)

**Recommendation**: The architecture should support both modes (as planned), but consider if implementing `beforeTarget` now is necessary. If no concrete user need exists, the plan could be simplified to:
1. Add the `WikiLinkConfig` type and infrastructure
2. Default to `afterTarget`
3. Defer `beforeTarget` implementation until demand

**Verdict**: This is a product decision, not a technical issue. The plan is correct to implement both - the additional complexity is minimal (one `if/else` in two functions).

---

## Questions for PLANNER

1. **Nested transclusion config propagation**: The plan shows config in `WikiLinkContext`. For nested Milkdown (StandardTransclusionView), the nested editor creates its own plugins. How does config reach the nested editor's plugins?

   **Expected answer**: The nested editor's plugins are created with the same config passed down via context props to the nested `WikiLinkContextProvider`. The plan implicitly handles this since `ThorgMarkdownEditor` would accept `wikiLinkConfig` and pass it to context.

2. **Editor recreation on config change**: The plan states this is acceptable. Is there any need to document this behavior for consumers?

   **Expected answer**: Yes, add a JSDoc comment on `wikiLinkConfig` prop noting that changes require editor recreation.

---

## Recommendations

### Required for Approval

1. **Add explicit test for multiple pipes**: Document and test that first pipe is the divider.

### Nice-to-Have

1. Consider DRY consolidation of serialization functions.
2. Add JSDoc on `wikiLinkConfig` prop about editor recreation.

---

## Implementation Notes

The plan correctly identifies that:
- `useEditor` dependency array needs `effectiveConfig`
- `WikiLinkContextProvider` needs `config` prop
- Factory functions capture config via closure

The implementation order (5.1-5.8) is logical: types -> utilities -> context -> plugins -> exports -> editor -> tests.

---

## Acceptance Criteria Verification

| Criterion | Plan Addresses |
|-----------|---------------|
| `afterTarget` config: `[[note\|display]]` -> target="note", alias="display" | Yes - Phase 5.2 utility |
| `beforeTarget` config: `[[display\|note]]` -> target="note", alias="display" | Yes - Phase 5.2 utility |
| Config passed via `wikiLinkConfig` prop | Yes - Phase 5.7 |
| Default config is `afterTarget` | Yes - `DEFAULT_WIKI_LINK_CONFIG` |
| Serialization respects configured format | Yes - Phase 5.5 |
| Unit tests: both parsing modes | Yes - Phase 5.2, 5.4 |
| Unit tests: round-trip preserves content | Yes - Phase 5.8 |
| `WIKI_LINK_ALIAS_DIVIDER` exported | Already exists |
| Transclusion also respects config | Yes - Phase 5.4, 5.5 |

All acceptance criteria are covered.
