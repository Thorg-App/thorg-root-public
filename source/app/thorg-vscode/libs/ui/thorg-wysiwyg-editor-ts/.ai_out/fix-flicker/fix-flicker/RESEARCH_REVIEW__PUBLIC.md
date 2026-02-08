# Research Review: Fixing WYSIWYG Editor Flicker on External Markdown Sync

## Overall Assessment: APPROVE

The research is thorough, technically accurate, and the recommended approach is well-justified. Source code citations were verified against the actual `node_modules` and align correctly.

---

## Strengths

1. **Source-verified claims**: The research cites specific lines from `@milkdown/utils`, `prosemirror-model`, and `prosemirror-view` source code. All claims were verified against the installed packages and are accurate.

2. **Root cause analysis is correct and complete**: The chain of reasoning -- `replaceAll` creates new node objects, `preMatch` uses reference identity (`!=`), fallback only scans 5 nodes, therefore NodeViews get destroyed -- is verified and sound.

3. **80/20 approach is well-chosen**: The comparison table covers the realistic solution space, and the recommendation correctly applies Pareto. The `doc.eq()` guard eliminates flicker for the most common case (semantically-equivalent markdown arriving via sync) with minimal code and zero new dependencies.

---

## Critical Issues

None.

---

## Suggestions (Non-Blocking)

**[SUGGESTION] Clarify the "dirty flag" reasoning in Finding #3**
- Issue: The research states that `tr.replace(0, content.size, ...)` "likely marks the entire document as changed in the transaction's step map, forcing `matchesNode` to return `false` because the docView is marked dirty." The word "likely" understates the certainty here. The `matchesNode` check at line 5478 of `prosemirror-view` compares the *new* `state.doc` against the docView's *current* `this.node`. After a `replace` step, `state.doc` is a new Node instance (not reference-equal to the old one). The issue is not the dirty flag per se -- it's that `matchesNode` at the root docView level *would* pass via `eq()`, but the internal reconciliation still walks all children, hitting the `preMatch` reference-identity issue. The conclusion is the same, but the mechanism described could be more precise.
- Impact: Low -- the conclusion ("preventing replaceAll is correct") is unaffected.
- Recommendation: Minor wording fix during implementation, not blocking.

**[SUGGESTION] Note that the implementation IS Approach D, not A**
- Issue: The research correctly notes at the end that the proposed code "IS Approach D" (combined parse + eq + dispatch in one `editor.action`). The comparison table lists A and D as separate approaches, which could confuse an implementor who reads the table but not the prose.
- Impact: Low -- the proposed code snippet is clear.
- Recommendation: When implementing, be explicit that the chosen approach is the "combined A+D" variant from the start.

**[SUGGESTION] Consider adding a fast-path for reference equality on the `doc` itself**
- Issue: `doc.eq()` starts with `this == other` (reference equality), so it already handles the trivial case. However, the parser always creates a new doc object. There is no further optimization opportunity here -- `doc.eq()` is already the fastest structural check available.
- Impact: None -- this is informational, confirming no further optimization is needed.
- Recommendation: No action needed.

**[SUGGESTION] Explicitly confirm `Slice` import path**
- Issue: The proposed implementation uses `new Slice(doc.content, 0, 0)` but does not state the import path. From the Milkdown source, `Slice` is imported from `@milkdown/prose/model`, which is already used in this project (for `ResolvedPos` in `mermaidNavigationPlugin.ts`).
- Impact: Low -- any implementor would find this quickly.
- Recommendation: Add the import to the proposed implementation snippet.

---

## Missing Perspectives

**Edge case: Parser returning different structure for semantically identical content**

The research identifies this as Open Question #5 (remark plugin ordering). I validated that the parser pipeline is deterministic -- the same editor instance uses the same remark pipeline and ProseMirror schema. Two calls to `ctx.get(parserCtx)(markdown)` with the same markdown WILL produce `eq()`-equivalent documents. This is not a risk.

**Edge case: Custom node attrs with non-primitive values**

The `compareDeep` function used by `Node.hasMarkup` performs deep value equality on attrs. Wiki-link attrs are `{ target: string, alias: string }`, transclusion attrs are `{ target: string, alias: string }`, and mermaid attrs are string-typed. All use primitive values, so `compareDeep` will work correctly. If a future custom node stores a complex object (e.g., an array or nested object) in attrs, `compareDeep` still handles this -- it recursively compares. No risk here.

**Edge case: `parser()` returning `null`**

The proposed implementation already guards against this: `if (!newDoc) return;`. This matches `replaceAll`'s behavior. Correct.

**Edge case: Empty document**

`Fragment.eq` checks `content.length` first, then iterates. An empty doc (single empty paragraph) will compare correctly. No issue.

---

## Verdict

**APPROVE**

The research is technically accurate, well-sourced, and the recommended approach is the correct Pareto-optimal solution. The `doc.eq()` guard eliminates flicker for semantically-equivalent content updates with ~10 lines of code, no new dependencies, and minimal performance overhead. The open questions identified are valid but do not block implementation -- they are testable during the implementation phase.

Proceed to implementation.
