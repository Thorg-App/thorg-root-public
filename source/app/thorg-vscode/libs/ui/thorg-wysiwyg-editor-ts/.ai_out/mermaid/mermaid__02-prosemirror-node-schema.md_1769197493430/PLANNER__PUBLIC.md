# Task 02: ProseMirror Node Schema - Implementation Plan

## Problem Understanding

### Goal
Create the ProseMirror node schema for mermaid diagrams that bridges the MDAST nodes (from Task 01's `remarkMermaid.ts`) to ProseMirror's document model, enabling markdown round-trip fidelity.

### Key Requirements
1. Define `mermaidDiagramNode` with `code` attribute (no identity - ephemeral in component)
2. Implement bidirectional conversion: MDAST <-> ProseMirror
3. Serialize back to proper fenced code block syntax
4. Provide static fallback rendering (toDOM)
5. Maintain consistency with `standardTransclusionNode.ts` pattern

### Constraints
- Must follow existing codebase patterns (inline group with CSS block display)
- Must integrate with `MermaidDiagramMdastNode` from Task 01
- No React NodeView in this task (that's Task 04)

### Assumptions
- Task 01 is complete (`remarkMermaid.ts` with `MermaidDiagramMdastNode` type exists)
- Following the transclusion node pattern for consistency

---

## High-Level Architecture

### Data Flow
```
MDAST (from remarkMermaid)     ProseMirror Node         Markdown Output
--------------------------     ----------------         ---------------
{                              Node {                   ```mermaid
  type: 'mermaidDiagram',  ->    type: 'mermaidDiagram', ->  graph TD
  value: 'graph TD\nA-->B'       attrs: {                    A-->B
}                                  code: 'graph TD\nA-->B'  ```
                                 }
                               }
```

### Key Interfaces

```typescript
// Input: MDAST node type (from remarkMermaid.ts)
interface MermaidDiagramMdastNode {
  type: 'mermaidDiagram';
  value: string;  // The mermaid source code
}

// Output: ProseMirror node attributes
interface MermaidDiagramNodeAttrs {
  code: string;  // The mermaid source code
}
```

---

## Implementation Phases

### Phase 1: Create Node Schema File

**Goal**: Create `mermaidDiagramNode.ts` with the complete node schema definition.

**File**: `/home/nickolaykondratyev/git_repos/thorg_thorg-wysiwyg-editor-ts-mirror-1/src/plugins/mermaid/mermaidDiagramNode.ts`

**Key Steps**:

1. **Create the attrs interface** - Simple, just `code: string`

2. **Define node schema structure** following transclusion pattern:
   ```typescript
   group: 'inline',  // Inline group with CSS block display
   inline: true,     // Required for inline nodes
   atom: true,       // Cursor cannot enter
   ```

3. **Implement parseDOM** - For HTML round-trip and pasting:
   - Match `span[data-mermaid-diagram]`
   - Extract `data-code` attribute

4. **Implement toDOM** - Static fallback when NodeView not loaded:
   - Create span with `mermaidDiagram` class
   - Add `data-mermaid-diagram` marker attribute
   - Add `data-code` attribute with the code
   - Set `contentEditable: 'false'`
   - Show code block placeholder inside (pre element)

5. **Implement parseMarkdown** - MDAST to ProseMirror:
   - Match nodes where `type === 'mermaidDiagram'`
   - Add node with `code` attr from MDAST's `value`

6. **Implement toMarkdown** - ProseMirror to markdown:
   - Match nodes where `node.type.name === 'mermaidDiagram'`
   - Serialize as text node with fenced code block syntax

**Critical Serialization Format**:
```typescript
// MUST produce exactly this format (trimEnd ensures no double newlines):
const normalizedCode = code.trimEnd();
const value = '```mermaid\n' + normalizedCode + '\n```';
```

---

### Phase 2: Create Test File

**Goal**: Comprehensive unit tests for all node behaviors.

**File**: `/home/nickolaykondratyev/git_repos/thorg_thorg-wysiwyg-editor-ts-mirror-1/src/plugins/mermaid/mermaidDiagramNode.test.ts`

**Test Scenarios** (BDD style):

#### A. Markdown Serialization Logic
```
GIVEN mermaid serialization logic
  WHEN serializing basic mermaid code THEN returns fenced code block format
  WHEN code has multiple lines THEN preserves line breaks
  WHEN code has special characters THEN preserves them exactly
  WHEN code is empty THEN returns empty code block
  WHEN code has trailing whitespace THEN trims it before serialization
```

**Note on Trailing Whitespace**: The serialization function applies `.trimEnd()` to the code before wrapping in fences. This ensures consistent round-trip behavior regardless of whether the source markdown had trailing whitespace.

#### B. DOM Attributes
```
GIVEN mermaid DOM attributes
  WHEN creating DOM THEN includes mermaidDiagram class
  WHEN creating DOM THEN includes data-mermaid-diagram marker
  WHEN creating DOM THEN includes data-code attribute with code
```

#### C. parseDOM Attribute Extraction
```
GIVEN parseDOM attribute extraction
  WHEN DOM has data-code THEN extracts it correctly
  WHEN DOM missing data-code THEN defaults to empty string
```

#### D. Empty Code Block Handling
```
GIVEN empty mermaid code block handling
  WHEN parsing empty mermaid block THEN creates node with empty code attribute
  WHEN serializing node with empty code THEN produces valid empty code block
```

#### E. parseMarkdown Matcher
```
GIVEN parseMarkdown matcher
  WHEN MDAST node has type mermaidDiagram THEN matches
  WHEN MDAST node has different type THEN does not match
  WHEN node is null THEN does not match
  WHEN node is not object THEN does not match
```

#### F. Node Schema Definition
```
GIVEN node schema definition
  WHEN schema defined THEN group is inline
  WHEN schema defined THEN inline is true
  WHEN schema defined THEN atom is true
```

---

### Phase 3: Update Plugin Index

**Goal**: Export the new node from the mermaid plugin index.

**File**: `/home/nickolaykondratyev/git_repos/thorg_thorg-wysiwyg-editor-ts-mirror-1/src/plugins/mermaid/index.ts`

**Changes**:
- Add export for `mermaidDiagramNode`
- Add export for `MermaidDiagramNodeAttrs` type

---

## Technical Considerations

### toMarkdown Serialization

The serialization MUST produce valid markdown that can be round-tripped:

```typescript
toMarkdown: {
  match: (pmNode) => pmNode.type.name === 'mermaidDiagram',
  runner: (state, pmNode) => {
    const attrs = pmNode.attrs as MermaidDiagramNodeAttrs;
    const { code } = attrs;

    // Normalize: trimEnd ensures consistent round-trip (no double newlines)
    const normalizedCode = code.trimEnd();
    // Serialize as fenced code block with mermaid language
    const value = '```mermaid\n' + normalizedCode + '\n```';
    state.addNode('text', undefined, undefined, { value });
  },
},
```

**Note**: Unlike transclusion which uses `serializeTransclusionSyntax()` helper, mermaid serialization is simple enough to inline.

### toDOM Static Fallback

Shows placeholder when React NodeView is not loaded:

```typescript
toDOM: (node): { dom: HTMLSpanElement } => {
  const attrs = node.attrs as MermaidDiagramNodeAttrs;

  const span = document.createElement('span');
  span.className = 'mermaidDiagram';
  span.setAttribute('data-mermaid-diagram', '');
  span.setAttribute('data-code', attrs.code);
  span.contentEditable = 'false';

  // Static rendering: show code block placeholder
  const placeholder = document.createElement('pre');
  placeholder.className = 'mermaidDiagramPlaceholder';
  placeholder.textContent = '```mermaid\n' + attrs.code + '\n```';
  span.appendChild(placeholder);

  return { dom: span };
},
```

### parseMarkdown Type Safety

Use type guard pattern for MDAST matching:

```typescript
parseMarkdown: {
  match: (mdastNode: unknown): mdastNode is MermaidDiagramMdastNode => {
    return (
      typeof mdastNode === 'object' &&
      mdastNode !== null &&
      'type' in mdastNode &&
      (mdastNode as { type: unknown }).type === 'mermaidDiagram'
    );
  },
  runner: (state, mdastNode, type) => {
    const mermaid = mdastNode as unknown as MermaidDiagramMdastNode;
    state.addNode(type, {
      code: mermaid.value,
    });
  },
},
```

---

## Testing Strategy

### Test Pattern (Following Transclusion)

Tests verify the logic used in the schema without requiring full Milkdown integration:

1. **Mock the logic** - Test functions that mirror the actual schema behavior
2. **Unit test each concern** - Serialization, DOM structure, parsing, matching
3. **Keep tests fast** - No need to spin up full editor for unit tests

### Test Environment

```typescript
/**
 * @vitest-environment node
 */
```

Node environment is sufficient since we're testing logic, not DOM rendering.

---

## Verification

### Acceptance Criteria Checklist

- [ ] `mermaidDiagramNode.ts` created at `/home/nickolaykondratyev/git_repos/thorg_thorg-wysiwyg-editor-ts-mirror-1/src/plugins/mermaid/mermaidDiagramNode.ts`
- [ ] Node schema has `code` attribute
- [ ] `parseMarkdown` converts `mermaidDiagram` MDAST node to ProseMirror node
- [ ] `toMarkdown` serializes back to ```mermaid fenced code block
- [ ] `toDOM` renders a static placeholder
- [ ] Unit tests pass:
  - [ ] MDAST to ProseMirror conversion
  - [ ] ProseMirror to markdown serialization
  - [ ] Round-trip fidelity (markdown -> PM -> markdown preserves content)

### Verification Commands

```bash
# Run just the mermaid node tests
npm run test:run src/plugins/mermaid/mermaidDiagramNode.test.ts

# Run all mermaid plugin tests
npm run test:run src/plugins/mermaid/

# Lint check
npm run lint
```

---

## Files Summary

### Create

| File | Purpose |
|------|---------|
| `src/plugins/mermaid/mermaidDiagramNode.ts` | ProseMirror node schema |
| `src/plugins/mermaid/mermaidDiagramNode.test.ts` | Unit tests |

### Modify

| File | Change |
|------|--------|
| `src/plugins/mermaid/index.ts` | Add exports for node and type |

---

## Code Snippets

### Complete Node Schema Structure

```typescript
import { $node } from '@milkdown/utils';
import type { MermaidDiagramMdastNode } from './remarkMermaid';

/** Attributes stored on mermaidDiagram ProseMirror nodes */
export interface MermaidDiagramNodeAttrs {
  /** The mermaid source code (diagram definition) */
  code: string;
}

/**
 * ProseMirror node schema for mermaid diagrams.
 */
export const mermaidDiagramNode = $node('mermaidDiagram', () => ({
  group: 'inline',
  inline: true,
  atom: true,
  attrs: {
    code: { default: '' },
  },

  parseDOM: [/* ... */],
  toDOM: (node) => {/* ... */},
  parseMarkdown: {/* ... */},
  toMarkdown: {/* ... */},
}));
```

### Test File Structure

```typescript
/**
 * Tests for mermaidDiagramNode ProseMirror schema.
 *
 * @vitest-environment node
 */

import { describe, it, expect } from 'vitest';

describe('mermaidDiagramNode', () => {
  describe('GIVEN mermaid markdown serialization logic', () => {
    // Serialization tests
  });

  describe('GIVEN mermaid DOM attributes', () => {
    // DOM structure tests
  });

  describe('GIVEN parseDOM attribute extraction', () => {
    // Attribute extraction tests
  });

  describe('GIVEN parseMarkdown matcher', () => {
    // MDAST matching tests
  });

  describe('GIVEN node schema definition', () => {
    // Schema configuration tests
  });
});
```

---

## Reviewer Feedback Integration

### Incorporated

1. **Trailing Whitespace Handling**: Added `.trimEnd()` to code before serialization. This ensures consistent round-trip behavior regardless of whether the source markdown had trailing whitespace in the code block.

2. **Empty Code Block Tests**: Added explicit test scenarios for both parsing and serializing empty mermaid code blocks (Section D in Test Scenarios).

### Rejected

None - all feedback was valid and incorporated.

---

## Open Questions / Decisions Needed

**None** - All decisions are clear from the high-level plan and reference implementation.

---

## Notes

- This task can be parallelized with Task 03 (Mermaid Renderer Service)
- Do NOT implement the React NodeView component yet - that's Task 04
- Focus on the data model and serialization layer only
- The `toDOM` fallback will be replaced by React NodeView in Task 04
