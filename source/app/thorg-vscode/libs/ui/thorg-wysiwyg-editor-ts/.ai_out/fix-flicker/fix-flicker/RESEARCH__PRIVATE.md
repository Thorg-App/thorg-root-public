# Private Research Notes: Fix-Flicker

## Source Code Locations (Verified)

### Milkdown replaceAll
- **File**: `node_modules/@milkdown/utils/lib/index.js`, lines 517-531
- **Key**: Uses `ctx.get(parserCtx)` to parse, then `state.tr.replace(0, state.doc.content.size, new Slice(doc.content, 0, 0))`
- **parserCtx export**: `@milkdown/core` (line 825 in index.js, line 349 for definition)

### ProseMirror eq() chain
- **Node.eq**: `prosemirror-model/dist/index.js` line 1266: `this == other || (this.sameMarkup(other) && this.content.eq(other.content))`
- **Fragment.eq**: line 207: iterates children, calls eq on each
- **TextNode.eq**: line 1577: `this.sameMarkup(other) && this.text == other.text`
- **Node.hasMarkup**: line 1280: `this.type == type` (REFERENCE equality on NodeType) + `compareDeep(attrs)` + `Mark.sameSet(marks)`
- **Mark.eq**: line 482: `this == other || (this.type == other.type && compareDeep(this.attrs, other.attrs))`

### ProseMirror View Reconciliation
- **updateState** decides: `let updateDoc = redraw || !this.docView.matchesNode(state.doc, outerDeco, innerDeco)` (line 5478)
- **matchesNode**: uses `node.eq(this.node)` (line 1361-1363)
- **preMatch** (line 2009): uses `node != frag.child(fI - 1)` -- REFERENCE IDENTITY, not eq()
- **findNodeMatch** (line 1838-1851): falls back to `.matchesNode()` (eq-based) but only 5-node lookahead

### getMarkdown
- **File**: `node_modules/@milkdown/utils/lib/index.js`, line 457
- Uses `ctx.get(serializerCtx)` which goes through remark-stringify

## Key Technical Details

### Why string comparison fails
The roundtrip: markdown -> remark-parse -> MDAST -> ProseMirror -> MDAST -> remark-stringify -> markdown
introduces normalization: trailing spaces stripped, whitespace normalized, newlines standardized.
So `getMarkdown()` != `inMarkdown` even when the semantic content is identical.

### Why doc.eq() works across freshly parsed documents
Both the current doc and the parsed doc use the SAME schema instance from `ctx.get(schemaCtx)`.
Therefore, `this.type == type` in `hasMarkup` will be TRUE (same NodeType references).
`compareDeep` handles attribute comparison.
`Mark.sameSet` handles mark comparison.
Text comparison is just `this.text == other.text`.

### Why even identical replaceAll causes flicker
1. `tr.replace(0, content.size, slice)` creates a step that marks the entire doc range as changed
2. When the view processes this transaction, `this.docView` gets marked as dirty
3. Even though `matchesNode` uses `eq()` at the root, the dirty flag likely short-circuits
4. The `preMatch` function cannot match ANY nodes (uses reference identity)
5. `findNodeMatch` only looks 5 nodes ahead
6. NodeViews beyond the window get destroyed and recreated

### Import for implementation
```typescript
import { parserCtx, editorViewCtx } from '@milkdown/core';
```

`Slice` is already used in the replaceAll source; it comes from `@milkdown/prose`:
```typescript
import { Slice } from '@milkdown/prose/model';
```

### Milkdown version
Using `^7.18.0` for all @milkdown packages.

## Implementation Notes

### The proposed implementation combines parsing and eq-check in a single editor.action()
This is important because:
1. We need `ctx` to access `parserCtx` -- only available inside `editor.action()`
2. We need `ctx` to access `editorViewCtx` -- also only inside `editor.action()`
3. By doing parse + eq + dispatch in one action, we avoid redundant parsing

### Edge case: What if parser returns null?
The parser can return null/undefined for empty or invalid markdown. The implementation should handle this gracefully -- if parser returns null, skip the update (same as replaceAll does).

### Edge case: What about empty documents?
`doc.eq(newDoc)` should handle empty documents correctly since `Fragment.eq` checks `content.length` first.

## Rejected Approaches

### prosemirror-recreate-transform
- Adds dependency (~15KB)
- Overkill for this use case -- we don't need minimal diffs, we just need to avoid unnecessary full replacements
- More complex to integrate and debug
- The 80/20 rule strongly favors the simpler doc.eq() guard

### Debouncing/throttling inMarkdown updates
- Doesn't solve the fundamental problem (flicker still occurs, just less frequently)
- Adds latency to the sync loop
- The caller should handle debouncing if needed

### String normalization (trim/regex)
- Fragile -- can't reliably normalize all differences between raw markdown and serialized markdown
- Would need to account for: trailing spaces, trailing newlines, list marker style, heading ATX vs setext, etc.
- doc.eq() handles ALL of these at the structural level
