# Phase 2: Basic Wiki Link Node - Implementation Plan

**Reference**: `plan/wiki-link/tasks/todo/2_basic-wiki-link-node.md`
**Status**: PLANNING

---

## 1. Problem Understanding

### Goal
Implement wiki-link parsing and rendering as a proof-of-concept **without async resolution**. This phase validates the Milkdown plugin architecture before adding complexity in Phase 3.

### Key Requirements
1. Parse `[[target]]` and `[[target|alias]]` syntax from Markdown to MDAST
2. Transform MDAST to ProseMirror nodes and back to Markdown (round-trip)
3. Provide live typing support (input rule creates node on `]]`)
4. Render with `.wikiLink` CSS class using Phase 1 CSS variables
5. Display alias if present, otherwise display target
6. Click handler logs to console (no navigation)

### Constraints
- **No async resolution** - Static rendering only
- **No WikiLinkContext / React NodeView yet** - That's Phase 3
- **Plugin must be conditionally loadable** - Architecture must support optional loading when resolver is provided (Phase 3)
- Follow existing CLAUDE.md TypeScript patterns
- Use CSS variables from `src/styling/editor-variables.css`

### Assumptions
- `unist-util-visit` dependency will need to be added (`npm install unist-util-visit`)
- The pipe character `|` is the alias divider (will be formalized as constant in Phase 5)
- Alias position is `afterTarget` by default: `[[target|alias]]` (configurable in Phase 5)

---

## 2. High-Level Architecture

### Data Flow
```
Markdown: [[welcome]] or [[welcome|Welcome Page]]
         |
         v
   [remarkWikiLink plugin]
         |
         v
   MDAST: { type: 'wikiLink', target: 'welcome', alias?: 'Welcome Page' }
         |
         v
   [wikiLinkNode.parseMarkdown]
         |
         v
   ProseMirror Node: { type: 'wikiLink', attrs: { target, alias } }
         |
         v
   [wikiLinkNode.toDOM]
         |
         v
   DOM: <span class="wikiLink" data-wiki-link data-target="welcome">...</span>
         |
         v
   [wikiLinkNode.toMarkdown]
         |
         v
   Markdown: [[welcome]] or [[welcome|Welcome Page]]
```

### File Structure
```
src/
  plugins/
    wiki-link/
      index.ts                      # Plugin entry (exports combined plugin array)
      remarkWikiLink.ts             # Remark plugin for MDAST parsing
      wikiLinkNode.ts               # ProseMirror node schema
      wikiLinkInputRule.ts          # Input rule for live typing
      wikiLinkNode.module.css       # CSS module for styling
      __tests__/
        remarkWikiLink.test.ts      # Unit tests for remark plugin
        wikiLinkNode.test.ts        # Round-trip serialization tests
        wikiLinkInputRule.test.ts   # Input rule tests
  constants/
    index.ts                        # Constants barrel
    ThorgMarkdownEditorConstants.ts # WIKI_LINK_ALIAS_DIVIDER constant
```

### Component Interactions
```
ThorgMarkdownEditor
    |
    +-- .use(wikiLinkPlugin) ← conditionally loaded
            |
            +-- remarkWikiLink   (Markdown → MDAST)
            +-- wikiLinkNode     (MDAST ↔ ProseMirror ↔ DOM)
            +-- wikiLinkInputRule (live typing)
```

---

## 3. Implementation Phases

### Phase 2.1: Setup and Constants

**Goal**: Establish file structure and constants

**Components Affected**:
- `src/constants/` (new directory)

**Key Steps**:
1. Create `src/constants/` directory
2. Create `ThorgMarkdownEditorConstants.ts` with `WIKI_LINK_ALIAS_DIVIDER = '|'`
3. Create `src/constants/index.ts` barrel export
4. Add `unist-util-visit` dependency: `npm install unist-util-visit`

**Dependencies**: None

**Verification**:
- Import constant in a test file to confirm TypeScript compiles

---

### Phase 2.2: Remark Plugin (`remarkWikiLink`)

**Goal**: Parse `[[target]]` and `[[target|alias]]` in Markdown text nodes to MDAST `wikiLink` nodes

**Components Affected**:
- `src/plugins/wiki-link/remarkWikiLink.ts` (new)
- `src/plugins/wiki-link/__tests__/remarkWikiLink.test.ts` (new)

**Key Steps**:
1. Create `src/plugins/wiki-link/` directory
2. Implement `remarkWikiLink` using `$remark` from `@milkdown/utils`
3. Use `visit` from `unist-util-visit` to find text nodes
4. Regex: `/\[\[([^\]|]+)(?:\|([^\]]+))?\]\]/g` - captures target and optional alias
5. Split text nodes to insert `{ type: 'wikiLink', target, alias? }` MDAST nodes
6. Handle edge cases: empty brackets `[[]]`, multiple links in one text node

**Algorithm** (pseudocode):
```
For each text node in MDAST tree:
  Find all [[...]] matches using regex
  For each match:
    - Extract target (before | or entire content if no |)
    - Extract alias (after | if present)
    - Create wikiLink MDAST node: { type: 'wikiLink', target, alias }
  Replace text node with array of: [text, wikiLink, text, wikiLink, text, ...]
```

**Dependencies**: Phase 2.1 (constants)

**Verification**:
- Unit tests for parsing various wiki-link patterns
- Test: `[[welcome]]` produces `{ type: 'wikiLink', target: 'welcome' }`
- Test: `[[welcome|Welcome Page]]` produces `{ type: 'wikiLink', target: 'welcome', alias: 'Welcome Page' }`
- Test: `Hello [[a]] and [[b]]` splits correctly into text + wikiLink + text + wikiLink

---

### Phase 2.3: ProseMirror Node Schema (`wikiLinkNode`)

**Goal**: Define ProseMirror node with MDAST parsing and Markdown serialization

**Components Affected**:
- `src/plugins/wiki-link/wikiLinkNode.ts` (new)
- `src/plugins/wiki-link/__tests__/wikiLinkNode.test.ts` (new)

**Key Steps**:
1. Create `wikiLinkNode` using `$node` from `@milkdown/utils`
2. Define node spec:
   - `group: 'inline'`
   - `inline: true`
   - `atom: true` (cursor cannot enter)
   - `attrs: { target: { default: '' }, alias: { default: '' } }`
3. Implement `parseDOM`: Match `span[data-wiki-link]`, extract attrs from data attributes
4. Implement `toDOM`:
   - Create `<span>` with `class="wikiLink"`, `data-wiki-link`, `data-target`, `data-alias`
   - Display text: alias if present, otherwise target
   - Add `onclick` handler that logs to console
5. Implement `parseMarkdown`:
   - `match: (node) => node.type === 'wikiLink'`
   - `runner: (state, node, type) => state.addNode(type, { target: node.target, alias: node.alias })`
6. Implement `toMarkdown`:
   - `match: (node) => node.type.name === 'wikiLink'`
   - Serialize to `[[target]]` or `[[target|alias]]` if alias present

**Schema Spec**:
```typescript
{
  group: 'inline',
  inline: true,
  atom: true,
  attrs: {
    target: { default: '' },
    alias: { default: '' },
  },
  parseDOM: [{
    tag: 'span[data-wiki-link]',
    getAttrs: (dom: HTMLElement) => ({
      target: dom.getAttribute('data-target') ?? '',
      alias: dom.getAttribute('data-alias') ?? '',
    }),
  }],
  toDOM: (node) => {
    const displayText = node.attrs.alias || node.attrs.target;
    return [
      'span',
      {
        class: 'wikiLink',
        'data-wiki-link': '',
        'data-target': node.attrs.target,
        'data-alias': node.attrs.alias,
      },
      displayText,
    ];
  },
  parseMarkdown: { ... },
  toMarkdown: { ... },
}
```

**Dependencies**: Phase 2.2 (remarkWikiLink)

**Verification**:
- Round-trip test: `[[welcome]]` -> parse -> serialize = `[[welcome]]`
- Round-trip test: `[[welcome|Hello]]` -> parse -> serialize = `[[welcome|Hello]]`
- DOM inspection: node has correct class and data attributes

---

### Phase 2.4: Input Rule (`wikiLinkInputRule`)

**Goal**: Create wiki-link node when user types `[[target]]` and completes with `]]`

**Components Affected**:
- `src/plugins/wiki-link/wikiLinkInputRule.ts` (new)
- `src/plugins/wiki-link/__tests__/wikiLinkInputRule.test.ts` (new)

**Key Steps**:
1. Create `wikiLinkInputRule` using `$inputRule` from `@milkdown/utils`
2. Import `InputRule` from `@milkdown/prose/inputrules`
3. Regex: `/\[\[([^\]|]+)(?:\|([^\]]+))?\]\]$/` (must end with `$`)
4. On match:
   - Extract target from `match[1]`
   - Extract alias from `match[2]` (may be undefined)
   - Create wiki-link node with extracted attrs
   - Replace matched text with node

**Input Rule Logic**:
```typescript
$inputRule((ctx) =>
  new InputRule(
    /\[\[([^\]|]+)(?:\|([^\]]+))?\]\]$/,
    (state, match, start, end) => {
      const target = match[1];
      const alias = match[2] ?? '';
      const node = wikiLinkNode.type(ctx).create({ target, alias });
      return state.tr.replaceWith(start, end, node);
    }
  )
);
```

**Dependencies**: Phase 2.3 (wikiLinkNode)

**Verification**:
- Type `[[hello]]` in editor -> transforms to wiki-link node
- Type `[[hello|world]]` in editor -> transforms to wiki-link node with alias
- Incomplete `[[hello` does not transform (no input rule trigger)

---

### Phase 2.5: CSS Module (`WikiLinkNode.module.css`)

**Goal**: Style wiki-link nodes using CSS variables from Phase 1

**Components Affected**:
- `src/plugins/wiki-link/wikiLinkNode.module.css` (new)

**Key Steps**:
1. Create CSS module with `.wikiLink` class
2. Use CSS variables from `src/styling/editor-variables.css`
3. Define styles for:
   - Default state: Link color, cursor pointer
   - Hover state: Hover color, underline
4. Import CSS module in `wikiLinkNode.ts` and apply class

**CSS Module Content**:
```css
.wikiLink {
  color: var(--thorg-editor-link-color);
  cursor: pointer;
  text-decoration: none;
  border-radius: var(--thorg-editor-border-radius);
  padding: 0 var(--thorg-editor-spacing-xs);
  transition: color var(--thorg-editor-transition-duration),
              background-color var(--thorg-editor-transition-duration);
}

.wikiLink:hover {
  color: var(--thorg-editor-link-hover-color);
  text-decoration: underline;
}
```

**Note on CSS Modules with toDOM**:
CSS Modules generate unique class names at build time. Since `toDOM` returns a static class string, we have two options:
1. **Option A (simpler)**: Use global CSS class `.wikiLink` imported from a regular CSS file (not module)
2. **Option B (modular)**: Use the $view pattern to attach CSS module classes via JavaScript

For Phase 2, **Option A is recommended** for simplicity. The CSS module pattern will be fully utilized in Phase 3 when we introduce React NodeViews.

**Alternative Approach (Phase 2)**:
Create `src/plugins/wiki-link/wikiLink.css` (not a module) and import it in the plugin entry point. The global `.wikiLink` class will be applied via `toDOM`.

**Dependencies**: Phase 1 CSS variables

**Verification**:
- Wiki-link renders with correct link color
- Hover shows different color and underline
- DevTools confirms CSS variables are applied

---

### Phase 2.6: Plugin Integration and Export

**Goal**: Export combined plugin and integrate conditionally into ThorgMarkdownEditor

**Components Affected**:
- `src/plugins/wiki-link/index.ts` (new)
- `src/components/ThorgMarkdownEditor.tsx` (modify)

**Key Steps**:
1. Create `src/plugins/wiki-link/index.ts` that exports:
   - `wikiLinkPlugin` - array of all plugin components
   - Individual exports for testing/debugging
2. Import plugin in ThorgMarkdownEditor
3. Add conditional loading: only load plugin if wiki-link props provided (prep for Phase 3)

**Plugin Export Pattern**:
```typescript
// src/plugins/wiki-link/index.ts
export { remarkWikiLink } from './remarkWikiLink';
export { wikiLinkNode } from './wikiLinkNode';
export { wikiLinkInputRule } from './wikiLinkInputRule';

import { remarkWikiLink } from './remarkWikiLink';
import { wikiLinkNode } from './wikiLinkNode';
import { wikiLinkInputRule } from './wikiLinkInputRule';

/**
 * Combined wiki-link plugin for Milkdown.
 * Includes parsing, node schema, and input rule.
 */
export const wikiLinkPlugin = [
  remarkWikiLink,
  wikiLinkNode,
  wikiLinkInputRule,
].flat();
```

**ThorgMarkdownEditor Integration**:
For Phase 2, we'll add the plugin unconditionally to validate it works. Phase 3 will add the conditional loading logic based on resolver prop.

```typescript
// In MilkdownEditorCore, update useEditor:
import { wikiLinkPlugin } from '../plugins/wiki-link';

useEditor((root) =>
  Editor.make()
    .config(/* ... */)
    .config(nord)
    .use(commonmark)
    .use(gfm)
    .use(listener)
    .use(wikiLinkPlugin)  // Add wiki-link support
);
```

**Dependencies**: All previous phases (2.1-2.5)

**Verification**:
- Build succeeds: `npm run build`
- Dev server works: `npm run dev`
- Wiki links in DevBootstrapApp render as styled inline elements
- Typing `[[test]]` creates a wiki-link node
- Editing document with wiki links round-trips correctly

---

## 4. Technical Considerations

### Regex Patterns

**For remarkWikiLink (text parsing)**:
```javascript
/\[\[([^\]|]+)(?:\|([^\]]+))?\]\]/g
```
- `\[\[` - literal `[[`
- `([^\]|]+)` - capture target (any char except `]` or `|`)
- `(?:\|([^\]]+))?` - optionally capture `|` followed by alias
- `\]\]` - literal `]]`
- `g` - global flag for multiple matches

**For wikiLinkInputRule (live typing)**:
```javascript
/\[\[([^\]|]+)(?:\|([^\]]+))?\]\]$/
```
Same as above, but:
- `$` - must match at end of input (input rule requirement)
- No `g` flag (input rules match once)

### Click Handler (Phase 2: Console Log Only)

In `toDOM`, attach a simple click handler:
```typescript
toDOM: (node) => {
  const displayText = node.attrs.alias || node.attrs.target;
  const span = document.createElement('span');
  span.className = 'wikiLink';
  span.setAttribute('data-wiki-link', '');
  span.setAttribute('data-target', node.attrs.target);
  span.setAttribute('data-alias', node.attrs.alias);
  span.textContent = displayText;
  span.onclick = (e) => {
    e.preventDefault();
    console.log(`Wiki link clicked: [[${node.attrs.target}]]`);
  };
  return { dom: span };
}
```

**Note**: The array syntax for `toDOM` (`['span', {...}, text]`) doesn't support event handlers. We need to return an object with `dom` property containing an actual DOM element. This is a valid ProseMirror pattern.

### Error Handling Strategy

- **Invalid regex matches**: Skip silently (don't create node)
- **Empty target**: Don't create node (empty `[[]]` remains as text)
- **Parsing failures**: Log warning, continue with remaining content

### Performance Considerations

- Regex parsing is O(n) where n is text length - acceptable for typical note sizes
- Input rule triggers on every keystroke but regex is fast
- No async operations in Phase 2 - synchronous rendering

---

## 5. Testing Strategy

### Unit Tests

**remarkWikiLink.test.ts**:
| Test Case | Input | Expected MDAST |
|-----------|-------|----------------|
| Basic link | `[[welcome]]` | `{ type: 'wikiLink', target: 'welcome' }` |
| Aliased link | `[[welcome\|Hello]]` | `{ type: 'wikiLink', target: 'welcome', alias: 'Hello' }` |
| Multiple links | `See [[a]] and [[b]]` | Two wikiLink nodes with surrounding text |
| Empty brackets | `[[]]` | No transformation (remains text) |
| Nested brackets | `[[a[[b]]c]]` | Handles gracefully (outermost match) |
| Pipe in target | `[[a\|b\|c]]` | `{ target: 'a', alias: 'b|c' }` |

**wikiLinkNode.test.ts**:
| Test Case | Description |
|-----------|-------------|
| Round-trip basic | `[[welcome]]` -> parse -> serialize = `[[welcome]]` |
| Round-trip alias | `[[welcome\|Hello]]` -> parse -> serialize = `[[welcome\|Hello]]` |
| parseDOM | `<span data-wiki-link data-target="x" data-alias="y">` extracts attrs |
| toDOM structure | Node renders with correct class and attributes |

**wikiLinkInputRule.test.ts**:
| Test Case | Input Typed | Expected |
|-----------|-------------|----------|
| Basic trigger | `[[test]]` | Wiki-link node created |
| Aliased trigger | `[[test\|alias]]` | Wiki-link node with alias |
| Incomplete | `[[test` | No transformation |
| Mid-text | `hello[[test]]world` | Node created, text preserved |

### Integration Tests

**Wiki-link in editor flow**:
1. Load markdown with wiki-links
2. Verify DOM structure (class, data attributes)
3. Modify content
4. Verify markdown output preserves wiki-links

### Manual Testing Checklist

- [ ] DevBootstrapApp renders wiki-links from DEFAULT_MARKDOWN
- [ ] Wiki-links display with correct styling (color, hover)
- [ ] Typing `[[test]]` creates wiki-link node
- [ ] Typing `[[test|alias]]` shows "alias" as display text
- [ ] Click logs to console
- [ ] Round-trip: edit document, changes preserve wiki-links

---

## 6. Open Questions / Decisions Needed

### Already Decided (per high-level plan)
1. **Alias divider**: `|` character (constant: `WIKI_LINK_ALIAS_DIVIDER`)
2. **Alias position**: `afterTarget` by default (`[[target|alias]]`)
3. **Click behavior in Phase 2**: Console log only

### Implementation Decisions for This Phase

1. **CSS Module vs Global CSS for Phase 2**:
   - **Recommendation**: Use global CSS (`.wikiLink` class) for Phase 2 simplicity
   - Reason: `toDOM` returns static markup; CSS modules require JavaScript to apply
   - Phase 3 will use CSS modules with React NodeViews

2. **Empty bracket handling**:
   - **Recommendation**: Don't create node for `[[]]` (treat as text)
   - Reason: No meaningful target to navigate to

3. **Whitespace in target**:
   - **Recommendation**: Preserve as-is (e.g., `[[my note]]` has target `my note`)
   - Reason: Matches common wiki-link conventions; trimming is caller's responsibility

---

## 7. Files to Create/Modify Summary

| Action | Path | Description |
|--------|------|-------------|
| CREATE | `src/constants/ThorgMarkdownEditorConstants.ts` | Alias divider constant |
| CREATE | `src/constants/index.ts` | Constants barrel export |
| CREATE | `src/plugins/wiki-link/remarkWikiLink.ts` | Remark plugin for parsing |
| CREATE | `src/plugins/wiki-link/wikiLinkNode.ts` | ProseMirror node schema |
| CREATE | `src/plugins/wiki-link/wikiLinkInputRule.ts` | Input rule for typing |
| CREATE | `src/plugins/wiki-link/wikiLink.css` | Global CSS styles |
| CREATE | `src/plugins/wiki-link/index.ts` | Plugin barrel export |
| CREATE | `src/plugins/wiki-link/__tests__/remarkWikiLink.test.ts` | Remark plugin tests |
| CREATE | `src/plugins/wiki-link/__tests__/wikiLinkNode.test.ts` | Node schema tests |
| CREATE | `src/plugins/wiki-link/__tests__/wikiLinkInputRule.test.ts` | Input rule tests |
| MODIFY | `src/components/ThorgMarkdownEditor.tsx` | Add wiki-link plugin |
| MODIFY | `package.json` | Add `unist-util-visit` dependency |

---

## 8. Dependency Installation

Before implementation:
```bash
npm install unist-util-visit
```

This package is required for traversing the MDAST tree in the remark plugin.

---

## 9. Success Criteria

Phase 2 is complete when:

1. **Parsing works**: Markdown with `[[wiki-links]]` renders as styled inline nodes
2. **Round-trip preserves content**: Edit and save maintains wiki-link syntax
3. **Input rule works**: Typing `[[test]]` creates a node
4. **CSS applied**: Wiki-links use theme colors from CSS variables
5. **Click logs**: Clicking a wiki-link logs to console
6. **Tests pass**: All unit tests for parsing, serialization, and input rules pass
7. **Build succeeds**: `npm run build` completes without errors
8. **Plugin is loaded**: (unconditionally for Phase 2; conditional loading in Phase 3)
