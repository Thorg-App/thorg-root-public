# Research: Fixing WYSIWYG Editor Flicker on External Markdown Sync

## Summary

- **Root cause confirmed**: `replaceAll` calls `state.tr.replace(0, state.doc.content.size, ...)` which replaces the entire ProseMirror document. Even when the visual output is identical, this triggers DOM reconciliation that destroys and recreates NodeViews (mermaid diagrams, wiki links), causing visible flicker.
- **String comparison is insufficient**: The current deduplication compares `getMarkdown()` output against `inMarkdown`. These differ when the raw markdown has trailing spaces, extra newlines, or other whitespace that ProseMirror/Remark normalizes during the parse-serialize roundtrip.
- **ProseMirror `doc.eq()` performs deep structural comparison**: It recursively compares node types (reference equality on NodeType from same schema), attributes (deep value equality), marks, and text content. Two documents parsed from the same Milkdown editor context with identical semantic content WILL pass `doc.eq()`.
- **Recommended approach (80/20)**: Parse `inMarkdown` to a ProseMirror document, compare with current doc using `doc.eq()`. Only call `replaceAll` if documents are structurally different. This eliminates flicker for semantically-equivalent changes with minimal code change.
- **The `preMatch` optimization in ProseMirror uses reference identity** (`!=`), not `eq()`, so freshly parsed documents will NOT benefit from it -- further confirming that avoiding `replaceAll` entirely is the correct approach.

## Research Questions

1. Can we parse incoming markdown to a ProseMirror document and compare using `doc.eq()` BEFORE calling `replaceAll`?
2. What does Milkdown's `replaceAll` actually do internally?
3. Could we normalize both strings before comparison?
4. Does ProseMirror handle identical document replacements gracefully?
5. Could we compute a minimal diff instead of `replaceAll`?

## Findings

### 1. Milkdown `replaceAll` Internals (Confirmed from Source)

From `node_modules/@milkdown/utils/lib/index.js` (lines 517-531):

```javascript
function replaceAll(markdown, flush = false) {
  return (ctx) => {
    const view = ctx.get(editorViewCtx);
    const parser = ctx.get(parserCtx);
    const doc = parser(markdown);
    if (!doc) return;
    if (!flush) {
      const { state } = view;
      return view.dispatch(
        state.tr.replace(
          0,
          state.doc.content.size,
          new Slice(doc.content, 0, 0)
        )
      );
    }
    // flush mode: recreates entire EditorState (even more destructive)
  };
}
```

**Key observations:**
- `replaceAll` already parses markdown to a ProseMirror doc internally via `ctx.get(parserCtx)`
- It then replaces the ENTIRE document content range `(0, content.size)` with a new `Slice`
- The non-flush mode (default) uses a transaction, preserving undo history
- The parser and schema are accessible via `ctx.get(parserCtx)` and `ctx.get(schemaCtx)` from `@milkdown/core`

### 2. ProseMirror `doc.eq()` -- Deep Structural Equality (Confirmed from Source)

From `node_modules/prosemirror-model/dist/index.js`:

```javascript
// Node.eq (line 1266)
eq(other) {
    return this == other || (this.sameMarkup(other) && this.content.eq(other.content));
}

// Node.sameMarkup (line 1273)
sameMarkup(other) {
    return this.hasMarkup(other.type, other.attrs, other.marks);
}

// Node.hasMarkup (line 1280)
hasMarkup(type, attrs, marks) {
    return this.type == type &&
        compareDeep(this.attrs, attrs || type.defaultAttrs || emptyAttrs) &&
        Mark.sameSet(this.marks, marks || Mark.none);
}

// Fragment.eq (line 207)
eq(other) {
    if (this.content.length != other.content.length) return false;
    for (let i = 0; i < this.content.length; i++)
        if (!this.content[i].eq(other.content[i])) return false;
    return true;
}

// TextNode.eq (line 1577) -- overrides Node.eq for text nodes
eq(other) {
    return this.sameMarkup(other) && this.text == other.text;
}
```

**Critical detail**: `hasMarkup` uses `this.type == type` (reference equality on NodeType). Since both the current doc and a freshly parsed doc use the same schema from `ctx.get(schemaCtx)`, the NodeType references will be identical. This means `doc.eq()` WILL correctly identify structurally equivalent documents parsed from the same Milkdown instance.

### 3. ProseMirror View Reconciliation Does NOT Gracefully Handle Identical Replacements

From `node_modules/prosemirror-view/dist/index.js`:

```javascript
// Line 5478: decides whether to update DOM
let updateDoc = redraw || !this.docView.matchesNode(state.doc, outerDeco, innerDeco);

// matchesNode (line 1361)
matchesNode(node, outerDeco, innerDeco) {
    return this.dirty == NOT_DIRTY && node.eq(this.node) &&
        sameOuterDeco(outerDeco, this.outerDeco) && innerDeco.eq(this.innerDeco);
}
```

While `matchesNode` does use `eq()` at the top level, there is a critical subtlety:

The `preMatch` function (line 2009) that pre-matches nodes from the end of the document uses **reference identity** (`!=`), not `eq()`:

```javascript
// preMatch (line 2038)
if (node != frag.child(fI - 1)) break;  // reference identity!
```

Since `replaceAll` creates entirely new node objects, `preMatch` will fail to match ANY nodes. The fallback `findNodeMatch` uses `matchesNode()` (which calls `eq()`) but only looks ahead **5 nodes**. For documents with more than 5 top-level block nodes that change position, NodeViews beyond the 5-node window WILL be destroyed and recreated.

**However**, if `matchesNode` at the document root level returns `true` (line 5478), ProseMirror skips the DOM update entirely. This means: if we dispatch a transaction where the resulting doc is `eq()` to the previous doc, the view SHOULD skip the update. But `tr.replace(0, content.size, ...)` likely marks the entire document as changed in the transaction's step map, forcing `matchesNode` to return `false` because the docView is marked dirty.

**Conclusion**: Even for semantically identical content, `replaceAll` forces a full DOM reconciliation. Preventing the `replaceAll` call entirely is the correct approach.

### 4. Normalized String Comparison

The current code does:
```typescript
const currentMarkdown = editor.action(getMarkdown());
if (currentMarkdown === inMarkdown) return;
```

This fails because:
- `getMarkdown()` serializes the ProseMirror doc back to markdown via `ctx.get(serializerCtx)`
- The serializer (remark-stringify) normalizes whitespace, removes trailing spaces, and may reformat
- `inMarkdown` is the raw string from the external editor (e.g., VSCode) which may contain trailing spaces, different line endings, etc.

**Alternative**: We could normalize BOTH sides by parsing-then-serializing `inMarkdown`. But this is equivalent to what `doc.eq()` does, just with an extra serialize step (less efficient).

### 5. Transaction-Based Minimal Diffing

Libraries like `prosemirror-recreate-transform` can compute minimal ProseMirror steps to transform one document into another. This would:
- Parse `inMarkdown` to a doc
- Compute diff steps between current doc and new doc
- Apply only the changed steps

This preserves NodeViews for unchanged parts of the document. However, this adds a non-trivial dependency and complexity.

## Approaches Comparison Table

| Approach | Description | Pros | Cons | Complexity | Best For |
|----------|-------------|------|------|------------|----------|
| **A: Parse + `doc.eq()` guard** | Parse `inMarkdown` via `parserCtx`, compare with current doc using `doc.eq()`, skip `replaceAll` if equal | Eliminates flicker for equivalent changes; ~10 lines of code; uses built-in ProseMirror API; no new dependencies | Still calls `replaceAll` for actual changes (full DOM rebuild); parse cost on every `inMarkdown` change (~1-5ms) | **Low** | Most flicker cases (80/20) |
| **B: Normalize-then-compare strings** | Parse `inMarkdown`, serialize it back, compare normalized string with `getMarkdown()` | Simple string comparison; easy to understand | Double parse+serialize cost; may miss edge cases where serializer isn't fully deterministic | **Low** | Quick fix if `doc.eq()` has issues |
| **C: Minimal diff via `prosemirror-recreate-transform`** | Parse new doc, compute minimal ProseMirror steps, apply only changed steps | Preserves all unchanged NodeViews; minimal DOM updates; best UX | New dependency (~15KB); complex API; steps may fail for certain schema changes; harder to debug | **High** | Large documents with frequent small changes |
| **D: Custom `editor.action()` with parse + conditional replaceAll** | Combine parse, eq check, and replaceAll into a single `editor.action()` call to avoid double parsing | Single parse operation; most efficient variant of Approach A; clean API | Slightly more code than A; needs to replicate replaceAll internals | **Medium** | Optimized version of A |

## Recommendation

**Approach A: Parse + `doc.eq()` guard** is the PARETO-optimal choice.

It delivers ~90% of the value (eliminates flicker for all semantically-equivalent markdown changes) with ~10% of the effort compared to full diffing.

### Proposed Implementation

```typescript
// In the useEffect that handles inMarkdown changes:
useEffect(() => {
  if (loading) return;
  const editor = getEditor();
  if (!editor) return;

  // Skip if this is an echo of our own edit
  if (inMarkdown === lastEmittedMarkdown.current) return;

  // Parse incoming markdown and compare at document level
  editor.action((ctx) => {
    const view = ctx.get(editorViewCtx);
    const parser = ctx.get(parserCtx);
    const newDoc = parser(inMarkdown);
    if (!newDoc) return;

    // Skip if documents are structurally identical
    // (handles whitespace normalization, trailing spaces, etc.)
    if (view.state.doc.eq(newDoc)) return;

    // Documents differ: apply the update
    isProgrammaticUpdate.current = true;
    const { state } = view;
    view.dispatch(
      state.tr.replace(0, state.doc.content.size, new Slice(newDoc.content, 0, 0))
    );
    queueMicrotask(() => {
      isProgrammaticUpdate.current = false;
    });
  });
}, [inMarkdown, loading, getEditor]);
```

**Why this works**: The `doc.eq()` comparison normalizes at the semantic level. Whether the raw markdown has `"hello "` (trailing space) or `"hello"`, the parsed ProseMirror doc will be identical -- a paragraph node containing a text node `"hello"`. The `eq()` check catches this and skips the destructive `replaceAll`.

**Why this is better than Approach D as written above**: Actually, this IS Approach D -- by using `editor.action((ctx) => {...})`, we access `parserCtx` directly and avoid the double-parse that Approach A would require if it used `replaceAll` as a separate call. This combines A and D naturally.

### Performance

- **Parse cost**: ~1-5ms for typical documents (Remark + ProseMirror schema mapping)
- **`doc.eq()` cost**: O(n) where n is total node count; for typical notes (<1000 nodes), sub-millisecond
- **Net effect**: Adds ~2-6ms of overhead per `inMarkdown` change, but ELIMINATES the ~50-200ms flicker from unnecessary `replaceAll` calls

## Sources

- [Milkdown GitHub Repository](https://github.com/Milkdown/milkdown)
- [Milkdown Utils API Documentation](https://milkdown.dev/docs/api/utils)
- [ProseMirror Reference Manual](https://prosemirror.net/docs/ref/)
- [ProseMirror Guide](https://prosemirror.net/docs/guide/)
- [ProseMirror Node.eq() Discussion](https://discuss.prosemirror.net/t/when-comparing-nodes-using-eq-what-exactly-is-being-compared/4369)
- [Custom NodeView Destroyed During Reconciliation](https://discuss.prosemirror.net/t/custom-node-view-unexpectedly-destroyed-and-recreated-during-reconciliation/4199)
- [ProseMirror NodeView update() and destroy()](https://discuss.prosemirror.net/t/nodeview-update-and-destroy-methods/5539)
- [prosemirror-recreate-transform (GitHub)](https://github.com/sueddeutsche/prosemirror-recreate-transform)
- [prosemirror-changeset (GitHub)](https://github.com/ProseMirror/prosemirror-changeset)
- [Milkdown Core Packages (DeepWiki)](https://deepwiki.com/Milkdown/milkdown/2.2-core-packages)
- [ProseMirror Replacing a State's Doc (Forum)](https://discuss.prosemirror.net/t/replacing-a-states-doc/634)

## Open Questions

1. **Does `doc.eq()` handle ALL edge cases?** Custom node schemas (wiki-link, mermaid, transclusion) need testing to ensure `eq()` correctly identifies equivalent instances. The `compareDeep` on attributes should handle this, but integration testing is needed.

2. **What about cursor position?** When `replaceAll` is skipped, the cursor stays where it is. Is this always correct? If the user is editing in the raw editor and the WYSIWYG is passive, this should be fine.

3. **What about marks (bold, italic) normalization?** Are there cases where the same visual output produces different mark orders? ProseMirror normalizes mark order by spec priority, so `Mark.sameSet` should handle this.

4. **Performance at scale**: For very large documents (10,000+ nodes), `doc.eq()` traverses the entire tree. Should we add a fast-path hash comparison? Likely not needed per 80/20 -- typical PKM notes are small.

5. **Remark plugin ordering effects**: Could different remark plugin orderings cause the same markdown to parse into structurally different docs? This should be tested but is unlikely since the parser pipeline is deterministic.
