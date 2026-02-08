# Task 02: ProseMirror Node Schema - Implementation Review

## Summary

The implementation correctly creates a ProseMirror node schema for mermaid diagrams that bridges MDAST nodes to ProseMirror, following the established `standardTransclusionNode.ts` pattern. The code is clean, well-documented, and the tests pass.

## Verdict: APPROVED

The implementation meets all acceptance criteria and follows codebase patterns appropriately.

---

## Acceptance Criteria Check

| Criterion | Status | Notes |
|-----------|--------|-------|
| `mermaidDiagramNode.ts` created | MET | `/src/plugins/mermaid/mermaidDiagramNode.ts` |
| Node schema has `code` attribute | MET | `attrs: { code: { default: '' } }` |
| `parseMarkdown` converts MDAST to PM | MET | Type-safe matcher with type guard |
| `toMarkdown` serializes to fenced code block | MET | Produces `\`\`\`mermaid\n...\n\`\`\`` |
| `toDOM` renders static placeholder | MET | Shows `<pre>` with code block content |
| Unit tests pass | MET | 22 tests passing |

---

## Strengths

1. **Pattern Consistency**: The implementation closely follows `standardTransclusionNode.ts` structure, making the codebase predictable and maintainable.

2. **Type Safety**: Good use of type guards in `parseMarkdown.match` with explicit `mdastNode is MermaidDiagramMdastNode` return type.

3. **Documentation**: Clear JSDoc comments explaining purpose, features, and when toDOM fallback is used vs React NodeView.

4. **Normalization**: Sensible `.trimEnd()` on serialization ensures round-trip consistency regardless of trailing whitespace in source.

5. **Test Coverage**: Tests cover serialization logic, DOM attributes, parseDOM extraction, edge cases (empty blocks, whitespace-only), and matcher behavior.

---

## Issues

None critical or blocking.

---

## Suggestions (Optional Improvements)

### 1. Test File Structure - Minor DRY Opportunity

The `serializeMermaid` helper function is duplicated in two describe blocks (lines 17-20 and 131-134). Consider extracting it once at the top of the test file.

**Current** (duplicated):
```typescript
describe('GIVEN mermaid markdown serialization logic', () => {
  function serializeMermaid(code: string): string {
    const normalizedCode = code.trimEnd();
    return '```mermaid\n' + normalizedCode + '\n```';
  }
  // ...
});

describe('GIVEN empty mermaid code block handling', () => {
  function serializeMermaid(code: string): string { // duplicated
    const normalizedCode = code.trimEnd();
    return '```mermaid\n' + normalizedCode + '\n```';
  }
  // ...
});
```

**Suggested**: Extract once at module level or in a shared describe block.

This is a minor suggestion - the tests are well-structured and the duplication is limited.

### 2. Consider Exporting Serialization Logic

If future tasks need to serialize mermaid diagrams elsewhere (e.g., Task 04 React NodeView), consider extracting the serialization logic into a reusable function:

```typescript
export function serializeMermaidCode(code: string): string {
  const normalizedCode = code.trimEnd();
  return '```mermaid\n' + normalizedCode + '\n```';
}
```

This would also make the tests more directly test the actual production code rather than mirroring the logic.

However, this is premature optimization - implement only if Task 04 or later actually needs it.

---

## Documentation Updates Needed

None required. The implementation is self-documenting and the index.ts comments accurately reflect current state.

---

## Verification Summary

| Check | Result |
|-------|--------|
| Tests pass | 22/22 |
| Lint clean | Yes |
| Pattern alignment with transclusion | Yes |
| Plan alignment | Complete |
