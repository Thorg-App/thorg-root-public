# Plan Review: Task 02 - ProseMirror Node Schema

## Executive Summary

The implementation plan is well-structured and closely follows the established `standardTransclusionNode.ts` pattern. The plan demonstrates good understanding of the Milkdown/ProseMirror architecture and correctly scopes the task. However, there is one potential issue with the serialization approach that should be clarified, and the test strategy could be slightly more comprehensive for edge cases.

## Critical Issues (BLOCKERS)

None. The plan is implementable as written.

## Major Concerns

### 1. toMarkdown Serialization - Trailing Newline Handling

**Concern**: The serialization format uses:
```typescript
const value = '```mermaid\n' + code + '\n```';
```

**Why**: If the `code` attribute already has a trailing newline (which it might if the source markdown did), this could produce:
```
```mermaid
graph TD
A-->B

```
```
(Extra blank line before closing fence)

**Suggestion**: Consider trimming the code before serialization, or explicitly document that `code` should not include trailing newlines. The `remarkMermaid.ts` parser uses `node.value` directly from the Code MDAST node - need to verify if remark strips trailing newlines or not.

**Recommendation**: Add a test case to verify round-trip behavior with trailing whitespace in the source code block. If there is an issue, apply `.trimEnd()` to the code before serialization.

### 2. Missing Edge Case Test - Empty Code Blocks

**Concern**: The plan mentions testing "WHEN code is empty THEN returns empty code block" but the `remarkMermaid.ts` would still transform an empty mermaid block. Need to verify this doesn't cause issues in parsing/serialization.

**Suggestion**: Ensure the test verifies both directions:
- Empty `code` attribute serializes correctly
- Empty mermaid block parses correctly

## Simplification Opportunities (PARETO)

### 1. Test Structure - Consider Reusing Helper Functions

**Current**: Plan defines helper functions inline in each test describe block (e.g., `serializeMermaid`, `matchMermaidDiagram`).

**Alternative**: Could extract these to a shared test utilities file OR simply accept the slight duplication since it makes each test block self-contained and readable.

**Value**: This is fine as-is. The duplication is minimal and aids test readability. No change needed.

### 2. toDOM Placeholder Style

**Current**: Creates nested span with pre element for code display.

**Note**: This is appropriate - matches the transclusion pattern. The pre element provides semantic meaning for code content and preserves whitespace naturally.

## Minor Suggestions

### 1. Consider Adding `data-lang` Attribute

The `toDOM` creates `data-code` but could also add `data-lang="mermaid"` for potential future use (e.g., generic code block handling). However, this may be over-engineering for the current scope - **skip unless there's a clear need**.

### 2. Test File Environment Comment

The plan correctly specifies `@vitest-environment node` but should confirm this is sufficient. The `toDOM` function uses `document.createElement` - this works in test because we're testing the logic extraction, not the actual DOM creation. This is correctly understood in the plan.

### 3. Type Import from remarkMermaid

The plan shows:
```typescript
import type { MermaidDiagramMdastNode } from './remarkMermaid';
```

This is correct and follows TypeScript best practices for type-only imports.

## Strengths

1. **Excellent Pattern Following**: The plan correctly mirrors `standardTransclusionNode.ts` structure while adapting for mermaid-specific needs (single `code` attribute vs `target`/`alias`).

2. **Clear Data Flow Diagram**: The ASCII diagram showing MDAST -> ProseMirror -> Markdown transformation is helpful for understanding the bidirectional conversion.

3. **Appropriate Test Strategy**: Testing the logic functions in isolation rather than spinning up full Milkdown integration is pragmatic and keeps tests fast.

4. **Type Safety**: Using type guards in `parseMarkdown.match` with proper narrowing follows the established pattern.

5. **Proper Scoping**: Plan correctly excludes React NodeView (Task 04) and focuses solely on the data model layer.

6. **Explicit Verification Commands**: Including the exact npm commands to run tests is helpful for implementers.

## Questions for PLANNER

1. **Trailing Whitespace**: Has the behavior of `node.value` from remark's Code MDAST nodes been verified regarding trailing newlines? Should we add `.trimEnd()` defensively?

2. **Config Pattern**: The transclusion node uses `createStandardTransclusionNode(config)` with a factory pattern for configuration. Is there any anticipated configuration for mermaid nodes (e.g., different rendering options)? If not, the simpler direct export is appropriate.

## Verdict

- [ ] APPROVED
- [x] APPROVED WITH MINOR REVISIONS
- [ ] NEEDS REVISION
- [ ] REJECTED

**Minor Revisions Needed**:
1. Add a test case for trailing whitespace handling in round-trip
2. Consider adding `.trimEnd()` to code before serialization if testing reveals inconsistency

The plan is solid and ready for implementation with these minor additions.
